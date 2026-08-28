package com.ist.telecom.ivr.controller;

import com.ist.telecom.ivr.dto.SmsRequestPayload;
import com.ist.telecom.ivr.dto.SmsRequestResponse;
import com.ist.telecom.ivr.service.SmsRequestService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/sms-requests")
public class SmsRequestController {

    private final SmsRequestService smsRequestService;

    public SmsRequestController(SmsRequestService smsRequestService) {
        this.smsRequestService = smsRequestService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.ACCEPTED)
    public SmsRequestResponse request(@Valid @RequestBody SmsRequestPayload payload) {
        return smsRequestService.request(payload);
    }
}
