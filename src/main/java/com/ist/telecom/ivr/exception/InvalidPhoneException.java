package com.ist.telecom.ivr.exception;

import org.springframework.http.HttpStatus;

public class InvalidPhoneException extends ApiException {
    public InvalidPhoneException(String message) {
        super("VALIDATION_FAILED", HttpStatus.BAD_REQUEST, message);
    }
}
