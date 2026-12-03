
package com.task.storage.security;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import com.task.storage.exception.S3Exception;

import jakarta.servlet.http.HttpServletRequest;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;

@Service
public class SigV4Service {

    private static final String ALGORITHM = "AWS4-HMAC-SHA256";
    private static final String SERVICE = "s3";
    private static final String TERMINATOR = "aws4_request";

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd");

    private static final DateTimeFormatter AMZ_DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyyMMdd'T'HHmmss'Z'")
                    .withZone(ZoneOffset.UTC);

    private final String accessKey;
    private final String secretKey;
    private final String region;
    private final long clockSkewSeconds;

    public SigV4Service(
            @Value("${s3.auth.access-key}") String accessKey,
            @Value("${s3.auth.secret-key}") String secretKey,
            @Value("${s3.auth.region}") String region,
            @Value("${s3.auth.clock-skew-seconds:900}") long clockSkewSeconds
    ) {
        this.accessKey = accessKey;
        this.secretKey = secretKey;
        this.region = region;
        this.clockSkewSeconds = clockSkewSeconds;
    }

    public void verify(
            HttpServletRequest request,
            byte[] body
    ) {
        String authorization = request.getHeader("Authorization");

        if (authorization == null ||
                !authorization.startsWith(ALGORITHM + " ")) {
            throw accessDenied("Missing or unsupported Authorization header.");
        }

        Map<String, String> authFields = parseAuthorization(authorization);

        String credential = authFields.get("Credential");
        String signedHeaders = authFields.get("SignedHeaders");
        String providedSignature = authFields.get("Signature");

        if (credential == null || signedHeaders == null ||
                providedSignature == null) {
            throw accessDenied("Invalid Authorization header.");
        }

        String[] credentialParts = credential.split("/");

        if (credentialParts.length != 5) {
            throw accessDenied("Invalid credential scope.");
        }

        String requestAccessKey = credentialParts[0];
        String scopeDate = credentialParts[1];
        String scopeRegion = credentialParts[2];
        String scopeService = credentialParts[3];
        String scopeTerminator = credentialParts[4];

        if (!accessKey.equals(requestAccessKey)) {
            throw new S3Exception(
                    "InvalidAccessKeyId",
                    "The AWS access key ID you provided does not exist.",
                    HttpStatus.FORBIDDEN,
                    request.getRequestURI()
            );
        }

        if (!region.equals(scopeRegion) ||
                !SERVICE.equals(scopeService) ||
                !TERMINATOR.equals(scopeTerminator)) {
            throw new S3Exception(
                    "AuthorizationHeaderMalformed",
                    "The authorization scope is invalid.",
                    HttpStatus.BAD_REQUEST,
                    request.getRequestURI()
            );
        }

        String amzDate = request.getHeader("x-amz-date");
        String payloadHash = request.getHeader("x-amz-content-sha256");

        if (amzDate == null || payloadHash == null) {
            throw accessDenied(
                    "x-amz-date and x-amz-content-sha256 headers are required."
            );
        }

        Instant requestTime;

        try {
            requestTime = Instant.from(AMZ_DATE_FORMAT.parse(amzDate));
        } catch (Exception exception) {
            throw accessDenied("Invalid x-amz-date header.");
        }

        String actualDate = DATE_FORMAT.format(
                requestTime.atZone(ZoneOffset.UTC).toLocalDate()
        );

        if (!actualDate.equals(scopeDate)) {
            throw accessDenied("Credential date does not match request date.");
        }

        long difference = Math.abs(
                Duration.between(requestTime, Instant.now()).getSeconds()
        );

        if (difference > clockSkewSeconds) {
            throw new S3Exception(
                    "RequestTimeTooSkewed",
                    "The difference between the request time and server time is too large.",
                    HttpStatus.FORBIDDEN,
                    request.getRequestURI()
            );
        }

        String actualPayloadHash = sha256Hex(body);

        if (!"UNSIGNED-PAYLOAD".equals(payloadHash) &&
                !actualPayloadHash.equalsIgnoreCase(payloadHash)) {
            throw new S3Exception(
                    "XAmzContentSHA256Mismatch",
                    "The provided x-amz-content-sha256 does not match the request body.",
                    HttpStatus.BAD_REQUEST,
                    request.getRequestURI()
            );
        }

        List<String> signedHeaderNames =
                List.of(signedHeaders.split(";"));

        if (!signedHeaderNames.contains("host") ||
                !signedHeaderNames.contains("x-amz-date") ||
                !signedHeaderNames.contains("x-amz-content-sha256")) {
            throw accessDenied("Required headers are not signed.");
        }

        String canonicalRequest = buildCanonicalRequest(
                request,
                body,
                signedHeaderNames,
                payloadHash
        );

        String credentialScope = scopeDate + "/" +
                scopeRegion + "/" +
                scopeService + "/" +
                scopeTerminator;

        String stringToSign = ALGORITHM + "\n" +
                amzDate + "\n" +
                credentialScope + "\n" +
                sha256Hex(canonicalRequest.getBytes(StandardCharsets.UTF_8));

        byte[] signingKey = deriveSigningKey(scopeDate);

        String expectedSignature = HexFormat.of().formatHex(
                hmacSha256(
                        signingKey,
                        stringToSign.getBytes(StandardCharsets.UTF_8)
                )
        );

        boolean valid;

        try {
            valid = MessageDigest.isEqual(
                    HexFormat.of().parseHex(expectedSignature),
                    HexFormat.of().parseHex(providedSignature)
            );
        } catch (IllegalArgumentException exception) {
            valid = false;
        }

        if (!valid) {
            throw new S3Exception(
                    "SignatureDoesNotMatch",
                    "The request signature we calculated does not match the signature you provided.",
                    HttpStatus.FORBIDDEN,
                    request.getRequestURI()
            );
        }
    }

    private Map<String, String> parseAuthorization(String authorization) {
        Map<String, String> result = new TreeMap<>();

        String value = authorization.substring(ALGORITHM.length()).trim();

        for (String part : value.split(",")) {
            int separator = part.indexOf('=');

            if (separator <= 0) {
                continue;
            }

            String name = part.substring(0, separator).trim();
            String fieldValue = part.substring(separator + 1).trim();

            result.put(name, fieldValue);
        }

        return result;
    }

    private String buildCanonicalRequest(
            HttpServletRequest request,
            byte[] body,
            List<String> signedHeaders,
            String payloadHash
    ) {
        String canonicalUri = canonicalizePath(request.getRequestURI());
        String canonicalQuery = canonicalizeQuery(request.getQueryString());

        StringBuilder canonicalHeaders = new StringBuilder();

        for (String headerName : signedHeaders) {
            String value;

            if ("host".equals(headerName)) {
                value = request.getHeader("Host");

                if (value == null) {
                    value = request.getServerName() +
                            ":" + request.getServerPort();
                }
            } else {
                value = request.getHeader(headerName);
            }

            if (value == null) {
                throw accessDenied(
                        "Signed header is missing: " + headerName
                );
            }

            canonicalHeaders
                    .append(headerName)
                    .append(":")
                    .append(normalizeHeaderValue(value))
                    .append("\n");
        }

        return request.getMethod() + "\n" +
                canonicalUri + "\n" +
                canonicalQuery + "\n" +
                canonicalHeaders + "\n" +
                String.join(";", signedHeaders) + "\n" +
                payloadHash;
    }

    private String canonicalizePath(String rawPath) {
        if (rawPath == null || rawPath.isEmpty()) {
            return "/";
        }

        String[] segments = rawPath.split("/", -1);
        StringBuilder result = new StringBuilder();

        for (int i = 0; i < segments.length; i++) {
            if (i > 0) {
                result.append("/");
            }

            String decoded = URLDecoder.decode(
                    segments[i].replace("+", "%2B"),
                    StandardCharsets.UTF_8
            );

            result.append(encode(decoded));
        }

        return result.isEmpty() ? "/" : result.toString();
    }

    private String canonicalizeQuery(String rawQuery) {
        if (rawQuery == null || rawQuery.isEmpty()) {
            return "";
        }

        List<String[]> parameters = new ArrayList<>();

        for (String part : rawQuery.split("&", -1)) {
            int separator = part.indexOf("=");

            String rawName = separator >= 0
                    ? part.substring(0, separator)
                    : part;

            String rawValue = separator >= 0
                    ? part.substring(separator + 1)
                    : "";

            String name = URLDecoder.decode(
                    rawName.replace("+", "%2B"),
                    StandardCharsets.UTF_8
            );

            String value = URLDecoder.decode(
                    rawValue.replace("+", "%2B"),
                    StandardCharsets.UTF_8
            );

            parameters.add(new String[]{encode(name), encode(value)});
        }

        parameters.sort(
                Comparator.<String[], String>comparing(item -> item[0])
                        .thenComparing(item -> item[1])
        );

        List<String> result = new ArrayList<>();

        for (String[] parameter : parameters) {
            result.add(parameter[0] + "=" + parameter[1]);
        }

        return String.join("&", result);
    }

    private String encode(String value) {
        StringBuilder result = new StringBuilder();

        for (byte b : value.getBytes(StandardCharsets.UTF_8)) {
            int c = b & 0xff;

            if ((c >= 'A' && c <= 'Z') ||
                    (c >= 'a' && c <= 'z') ||
                    (c >= '0' && c <= '9') ||
                    c == '-' || c == '_' || c == '.' || c == '~') {
                result.append((char) c);
            } else {
                result.append('%');
                result.append(String.format("%02X", c));
            }
        }

        return result.toString();
    }

    private String normalizeHeaderValue(String value) {
        return value.trim().replaceAll("\\s+", " ");
    }

    private byte[] deriveSigningKey(String date) {
        byte[] dateKey = hmacSha256(
                ("AWS4" + secretKey).getBytes(StandardCharsets.UTF_8),
                date.getBytes(StandardCharsets.UTF_8)
        );

        byte[] regionKey = hmacSha256(
                dateKey,
                region.getBytes(StandardCharsets.UTF_8)
        );

        byte[] serviceKey = hmacSha256(
                regionKey,
                SERVICE.getBytes(StandardCharsets.UTF_8)
        );

        return hmacSha256(
                serviceKey,
                TERMINATOR.getBytes(StandardCharsets.UTF_8)
        );
    }

    private byte[] hmacSha256(byte[] key, byte[] data) {
        try {
            Mac mac = Mac.getInstance("HmacSHA256");
            mac.init(new SecretKeySpec(key, "HmacSHA256"));
            return mac.doFinal(data);
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to calculate AWS signature.",
                    exception
            );
        }
    }

    private String sha256Hex(byte[] data) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(data));
        } catch (Exception exception) {
            throw new IllegalStateException(
                    "Unable to calculate SHA-256 hash.",
                    exception
            );
        }
    }

    private S3Exception accessDenied(String message) {
        return new S3Exception(
                "AccessDenied",
                message,
                HttpStatus.FORBIDDEN,
                null
        );
    }
}
