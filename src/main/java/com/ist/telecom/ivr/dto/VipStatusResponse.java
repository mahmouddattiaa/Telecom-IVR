package com.ist.telecom.ivr.dto;


public record VipStatusResponse(
        String phoneNumber,
        int digitSum,
        boolean vip
) {}
