package com.ist.telecom.ivr.dto;

import java.time.OffsetDateTime;

/** Error envelope used by GlobalExceptionHandler for every non-2xx response. */
public record ErrorResponse(
        String errorCode,
        String message,
        String traceId,
        OffsetDateTime timestamp
) {}
