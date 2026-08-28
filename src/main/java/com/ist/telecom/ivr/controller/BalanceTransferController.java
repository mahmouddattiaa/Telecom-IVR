package com.ist.telecom.ivr.controller;

import com.ist.telecom.ivr.dto.BalanceTransferRequest;
import com.ist.telecom.ivr.dto.BalanceTransferResponse;
import com.ist.telecom.ivr.service.BalanceTransferService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/balance-transfers")
public class BalanceTransferController {

    private final BalanceTransferService transferService;

    public BalanceTransferController(BalanceTransferService transferService) {
        this.transferService = transferService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public BalanceTransferResponse transfer(@Valid @RequestBody BalanceTransferRequest request) {
        return transferService.transfer(request);
    }
}
