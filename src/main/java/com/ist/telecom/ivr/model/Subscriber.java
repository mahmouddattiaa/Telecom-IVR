package com.ist.telecom.ivr.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record Subscriber(
        String phoneNumber,
        BigDecimal balance,
        OffsetDateTime createdAt
) {}
