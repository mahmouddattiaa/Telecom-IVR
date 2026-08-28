package com.ist.telecom.ivr.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record RechargeRecord(
        long id,
        String phoneNumber,
        BigDecimal amount,
        String cardLast4,
        String status,
        OffsetDateTime createdAt
) {}
