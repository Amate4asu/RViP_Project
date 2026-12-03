
package com.task.storage.exception;

import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.UUID;

@RestControllerAdvice
public class S3ExceptionHandler {

    @ExceptionHandler(S3Exception.class)
    public ResponseEntity<String> handleS3Exception(S3Exception exception) {

        String requestId = UUID.randomUUID()
                .toString()
                .replace("-", "");

        String xml = """
                <?xml version="1.0" encoding="UTF-8"?>
                <Error>
                    <Code>%s</Code>
                    <Message>%s</Message>
                    <Resource>%s</Resource>
                    <RequestId>%s</RequestId>
                </Error>
                """.formatted(
                escapeXml(exception.getErrorCode()),
                escapeXml(exception.getMessage()),
                escapeXml(exception.getResource()),
                requestId
        );

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_XML);
        headers.set("x-amz-request-id", requestId);

        return new ResponseEntity<>(
                xml,
                headers,
                exception.getStatus()
        );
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
