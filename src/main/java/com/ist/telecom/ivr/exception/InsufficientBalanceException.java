package com.ist.telecom.ivr.exception;

import org.springframework.http.HttpStatus;

public class InsufficientBalanceException extends ApiException {
    public InsufficientBalanceException(String phoneNumber) {
        super("INSUFFICIENT_BALANCE", HttpStatus.CONFLICT,
                "Insufficient balance for subscriber: " + phoneNumber);
    }
}
