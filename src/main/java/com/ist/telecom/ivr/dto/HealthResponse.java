package com.ist.telecom.ivr.dto;

/** Response body for GET /api/v1/health. */
public record HealthResponse(String status) {
    public static HealthResponse up() {
        return new HealthResponse("UP");
    }
}
