package com.ist.telecom.ivr.dto;

import com.ist.telecom.ivr.model.SmsTopic;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;


public record SmsRequestPayload(
        @NotBlank
        @Size(min = 8, max = 20)
        String phoneNumber,

        @NotNull
        SmsTopic topic
) {}
