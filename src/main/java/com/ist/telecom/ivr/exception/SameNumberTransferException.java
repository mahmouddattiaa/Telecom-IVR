package com.ist.telecom.ivr.exception;

import org.springframework.http.HttpStatus;

public class SameNumberTransferException extends ApiException {
    public SameNumberTransferException() {
        super("VALIDATION_FAILED", HttpStatus.BAD_REQUEST,
                "fromPhoneNumber and toPhoneNumber must be different");
    }
}
