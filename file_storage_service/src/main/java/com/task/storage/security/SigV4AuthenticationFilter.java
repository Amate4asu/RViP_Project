
package com.task.storage.security;

import com.task.storage.exception.S3Exception;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

@Component
public class SigV4AuthenticationFilter extends OncePerRequestFilter {

    private static final int MAX_REQUEST_SIZE = 10 * 1024 * 1024;

    private final SigV4Service sigV4Service;

    public SigV4AuthenticationFilter(SigV4Service sigV4Service) {
        this.sigV4Service = sigV4Service;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        String path = request.getRequestURI();

        return path.startsWith("/actuator/")
                || path.equals("/api/v1/files")
                || path.startsWith("/api/v1/files/download/");
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {

        try {
            if (request.getContentLengthLong() > MAX_REQUEST_SIZE) {
                writeError(
                        response,
                        new S3Exception(
                                "EntityTooLarge",
                                "The request body exceeds the allowed size.",
                                HttpStatus.BAD_REQUEST,
                                request.getRequestURI()
                        )
                );
                return;
            }

            byte[] body = request.getInputStream().readNBytes(
                    MAX_REQUEST_SIZE + 1
            );

            if (body.length > MAX_REQUEST_SIZE) {
                writeError(
                        response,
                        new S3Exception(
                                "EntityTooLarge",
                                "The request body exceeds the allowed size.",
                                HttpStatus.BAD_REQUEST,
                                request.getRequestURI()
                        )
                );
                return;
            }

            CachedBodyHttpServletRequest wrappedRequest =
                    new CachedBodyHttpServletRequest(request, body);

            sigV4Service.verify(wrappedRequest, body);

            filterChain.doFilter(wrappedRequest, response);

        } catch (S3Exception exception) {
            writeError(response, exception);
        }
    }

    private void writeError(
            HttpServletResponse response,
            S3Exception exception
    ) throws IOException {

        response.setStatus(exception.getStatus().value());
        response.setContentType("application/xml");
        response.setCharacterEncoding("UTF-8");

        String resource = exception.getResource() == null
                ? ""
                : escapeXml(exception.getResource());

        String message = escapeXml(exception.getMessage());

        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <Error>
                    <Code>%s</Code>
                    <Message>%s</Message>
                    <Resource>%s</Resource>
                </Error>
                """.formatted(
                escapeXml(exception.getErrorCode()),
                message,
                resource
        );

        response.getWriter().write(xml);
    }

    private String escapeXml(String value) {
        return value
                .replace("&", "&amp;")
                .replace("<", "&lt;")
                .replace(">", "&gt;")
                .replace("\"", "&quot;")
                .replace("'", "&apos;");
    }
}
