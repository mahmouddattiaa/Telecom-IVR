package com.ist.telecom.ivr.model;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

public record BalanceTransfer(
        long id,
        String fromPhone,
        String toPhone,
        BigDecimal amount,
        String status,
        OffsetDateTime createdAt
) {}
