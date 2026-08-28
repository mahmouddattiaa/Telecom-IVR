package com.ist.telecom.ivr.exception;

import org.springframework.http.HttpStatus;

/** Base class for all expected business exceptions. All subclasses are RuntimeException so Spring rolls back. */
public abstract class ApiException extends RuntimeException {

    private final String errorCode;
    private final HttpStatus status;

    protected ApiException(String errorCode, HttpStatus status, String message) {
        super(message);
        this.errorCode = errorCode;
        this.status = status;
    }

    public String getErrorCode() {
        return errorCode;
    }

    public HttpStatus getStatus() {
        return status;
    }
}
