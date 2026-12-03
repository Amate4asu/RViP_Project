
package com.task.storage.exception;

import org.springframework.http.HttpStatus;

public class S3Exception extends RuntimeException {

    private final String errorCode;
    private final HttpStatus status;
    private final String resource;

    public S3Exception(
            String errorCode,
            String message,
            HttpStatus status,
            String resource
    ) {
        super(message);
        this.errorCode = errorCode;
        this.status = status;
        this.resource = resource;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public HttpStatus getStatus() {
        return status;
    }

    public String getResource() {
        return resource;
    }
}
