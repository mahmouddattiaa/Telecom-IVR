package com.ist.telecom.ivr.dto;

import java.math.BigDecimal;

public record RechargeResponse(
        long transactionId,
        String phoneNumber,
        BigDecimal amount,
        BigDecimal newBalance,
        String status
) {}
