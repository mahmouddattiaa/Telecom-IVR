package com.ist.telecom.ivr.dto;

import java.math.BigDecimal;

public record BalanceTransferResponse(
        long transactionId,
        String fromPhoneNumber,
        String toPhoneNumber,
        BigDecimal amount,
        BigDecimal sourceNewBalance,
        String status
) {}
