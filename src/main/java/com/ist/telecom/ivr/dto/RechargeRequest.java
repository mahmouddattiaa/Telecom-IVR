package com.ist.telecom.ivr.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

/** Request body for POST /api/v1/recharges. */
public record RechargeRequest(
        @NotBlank
        @Size(min = 8, max = 20, message = "phoneNumber length must be 8-20")
        String phoneNumber,

        @NotNull
        @DecimalMin(value = "0.01", message = "amount must be greater than zero")
        @Digits(integer = 8, fraction = 2, message = "amount must have at most 2 decimal places")
        BigDecimal amount,

        @NotBlank
        @Size(min = 16, max = 19, message = "cardNumber must be 16-19 digits")
        @Pattern(regexp = "\\d+", message = "cardNumber must be digits only")
        String cardNumber,

        @NotBlank
        @Pattern(regexp = "\\d{4}", message = "expiry must be exactly 4 digits (MMYY)")
        String expiry,

        @NotBlank
        @Pattern(regexp = "\\d{3,4}", message = "cvv must be 3 or 4 digits")
        String cvv
) {}
