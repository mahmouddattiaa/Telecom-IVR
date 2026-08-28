package com.ist.telecom.ivr.model;

import java.time.OffsetDateTime;


public record SmsRequest(
        long id,
        String phoneNumber,
        SmsTopic topic,
        String status,
        OffsetDateTime createdAt
) {}
