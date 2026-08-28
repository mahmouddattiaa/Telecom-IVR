package com.ist.telecom.ivr.exception;

import org.springframework.http.HttpStatus;

public class SubscriberNotFoundException extends ApiException {
    public SubscriberNotFoundException(String phoneNumber) {
        super("SUBSCRIBER_NOT_FOUND", HttpStatus.NOT_FOUND,
                "Subscriber was not found: " + phoneNumber);
    }
}
