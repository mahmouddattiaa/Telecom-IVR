package com.ist.telecom.ivr.dto;

import com.ist.telecom.ivr.model.SmsTopic;


public record SmsRequestResponse(
        long smsRequestId,
        String phoneNumber,
        SmsTopic topic,
        String status
) {}
