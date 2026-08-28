package com.ist.telecom.ivr.controller;

import com.ist.telecom.ivr.dto.RechargeRequest;
import com.ist.telecom.ivr.dto.RechargeResponse;
import com.ist.telecom.ivr.service.RechargeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/recharges")
public class RechargeController {

    private final RechargeService rechargeService;

    public RechargeController(RechargeService rechargeService) {
        this.rechargeService = rechargeService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public RechargeResponse recharge(@Valid @RequestBody RechargeRequest request) {
        return rechargeService.recharge(request);
    }
}
