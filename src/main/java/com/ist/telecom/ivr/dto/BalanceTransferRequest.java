package com.ist.telecom.ivr.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Request body for POST /api/v1/balance-transfers. */
public record BalanceTransferRequest(
        @NotBlank
        @Size(min = 8, max = 20)
        String fromPhoneNumber,

        @NotBlank
        @Size(min = 8, max = 20)
        String toPhoneNumber,

        @NotNull
        @DecimalMin(value = "0.01", message = "amount must be greater than zero")
        @Digits(integer = 8, fraction = 2)
        BigDecimal amount
) {}
