
package com.task.storage.controller;

import com.task.storage.entity.ObjectMetadataEntity;
import com.task.storage.exception.S3Exception;
import com.task.storage.service.ObjectService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.util.UriUtils;
import org.springframework.web.bind.annotation.*;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping("/{bucket}/**")
public class S3ObjectController {

    private static final String S3_NAMESPACE =
            "http://s3.amazonaws.com/doc/2006-03-01/";

    private final ObjectService objectService;

    public S3ObjectController(ObjectService objectService) {
        this.objectService = objectService;
    }

    @PutMapping
    public ResponseEntity<Void> uploadObject(
            @PathVariable String bucket,
            HttpServletRequest request
    ) throws IOException {

        String key = extractObjectKey(bucket, request);

        if (key.isEmpty()) {
            throw new S3Exception(
                    "InvalidArgument",
                    "Необходим ключ объекта.",
                    HttpStatus.BAD_REQUEST,
                    "/" + bucket
            );
        }

        ObjectMetadataEntity metadata = objectService.upload(
                bucket,
                key,
                request.getInputStream(),
                request.getContentType()
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setETag("\"" + metadata.getEtag() + "\"");

        return new ResponseEntity<>(headers, HttpStatus.OK);
    }

    @GetMapping
    public ResponseEntity<?> getObjectOrList(
            @PathVariable String bucket,
            @RequestParam(name = "list-type", required = false)
            String listType,
            @RequestParam(name = "prefix", required = false)
            String prefix,
            @RequestParam(name = "max-keys", defaultValue = "1000")
            int maxKeys,
            @RequestParam(name = "continuation-token", required = false)
            String continuationToken,
            HttpServletRequest request
    ) throws IOException {

        String key = extractObjectKey(bucket, request);

        if (key.isEmpty()) {
            if (listType != null && !listType.equals("2")) {
                throw new S3Exception(
                        "InvalidArgument",
                        "Поддерживается только list-type=2.",
                        HttpStatus.BAD_REQUEST,
                        "/" + bucket
                );
            }

            return ResponseEntity.ok()
                    .contentType(MediaType.APPLICATION_XML)
                    .body(buildListObjectsXml(
                            bucket,
                            prefix,
                            maxKeys,
                            continuationToken
                    ));
        }

        ObjectMetadataEntity metadata = objectService.get(bucket, key);

        Resource resource = new FileSystemResource(
                objectService.getFilePath(bucket, key)
        );

        HttpHeaders headers = new HttpHeaders();

        headers.setContentLength(metadata.getObjectSize());
        headers.setETag("\"" + metadata.getEtag() + "\"");
        headers.setLastModified(
                metadata.getLastModified().toInstant().toEpochMilli()
        );
        headers.setContentType(
                MediaType.parseMediaType(metadata.getContentType())
        );

        return new ResponseEntity<>(
                resource,
                headers,
                HttpStatus.OK
        );
    }

    @RequestMapping(method = RequestMethod.HEAD)
    public ResponseEntity<Void> headObject(
            @PathVariable String bucket,
            HttpServletRequest request
    ) {

        String key = extractObjectKey(bucket, request);

        ObjectMetadataEntity metadata = objectService.get(bucket, key);

        HttpHeaders headers = new HttpHeaders();

        headers.setContentLength(metadata.getObjectSize());
        headers.setETag("\"" + metadata.getEtag() + "\"");
        headers.setLastModified(
                metadata.getLastModified().toInstant().toEpochMilli()
        );
        headers.setContentType(
                MediaType.parseMediaType(metadata.getContentType())
        );

        return new ResponseEntity<>(headers, HttpStatus.OK);
    }

    @DeleteMapping
    public ResponseEntity<Void> deleteObject(
            @PathVariable String bucket,
            HttpServletRequest request
    ) throws IOException {

        String key = extractObjectKey(bucket, request);

        if (key.isEmpty()) {
            throw new S3Exception(
                    "InvalidArgument",
                    "Необходим ключ объекта.",
                    HttpStatus.BAD_REQUEST,
                    "/" + bucket
            );
        }

        objectService.delete(bucket, key);

        return ResponseEntity.noContent().build();
    }

    private String buildListObjectsXml(
            String bucket,
            String prefix,
            int maxKeys,
            String continuationToken
    ) {

        ObjectService.ObjectPage page = objectService.list(
                bucket,
                prefix,
                maxKeys,
                continuationToken
        );

        List<ObjectMetadataEntity> objects = page.objects();

        StringBuilder xml = new StringBuilder();

        xml.append("""
                <?xml version="1.0" encoding="UTF-8"?>
                <ListBucketResult xmlns="%s">
                    <Name>%s</Name>
                    <Prefix>%s</Prefix>
                    <KeyCount>%d</KeyCount>
                    <MaxKeys>%d</MaxKeys>
                    <IsTruncated>%s</IsTruncated>
                """.formatted(
                S3_NAMESPACE,
                escapeXml(bucket),
                escapeXml(prefix == null ? "" : prefix),
                objects.size(),
                maxKeys,
                page.truncated()
        ));

        if (continuationToken != null) {
            xml.append("<ContinuationToken>")
                    .append(escapeXml(continuationToken))
                    .append("</ContinuationToken>");
        }

        if (page.nextToken() != null) {
            xml.append("<NextContinuationToken>")
                    .append(escapeXml(page.nextToken()))
                    .append("</NextContinuationToken>");
        }

        for (ObjectMetadataEntity object : objects) {
            xml.append("<Contents>")
                    .append("<Key>")
                    .append(escapeXml(object.getObjectKey()))
                    .append("</Key>")
                    .append("<LastModified>")
                    .append(DateTimeFormatter.ISO_INSTANT.format(
                            object.getLastModified().toInstant()
                    ))
                    .append("</LastModified>")
                    .append("<ETag>&quot;")
                    .append(escapeXml(object.getEtag()))
                    .append("&quot;</ETag>")
                    .append("<Size>")
                    .append(object.getObjectSize())
                    .append("</Size>")
                    .append("<StorageClass>STANDARD</StorageClass>")
                    .append("</Contents>");
        }

        xml.append("</ListBucketResult>");

        return xml.toString();
    }

    private String extractObjectKey(
            String bucket,
            HttpServletRequest request
    ) {
        String requestUri = request.getRequestURI();
        String contextPath = request.getContextPath();

        String path = requestUri.substring(contextPath.length());

        String prefix = "/" + bucket + "/";

        if (!path.startsWith(prefix)) {
            return "";
        }

        String rawKey = path.substring(prefix.length());

        return UriUtils.decode(rawKey, StandardCharsets.UTF_8);
    }

    private String escapeXml(String value) {
        if (value == null) {
            return "";
        }

        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
