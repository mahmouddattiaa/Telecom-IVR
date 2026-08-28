package com.ist.telecom.ivr.controller;

import com.ist.telecom.ivr.dto.VipStatusResponse;
import com.ist.telecom.ivr.service.VipStatusService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Public customer lookup. URL uses /customer/ to match the contract; the underlying
 * table is named `subscribers` per the data-model decision documented in db.md.
 */
@RestController
@RequestMapping("/api/v1/customer")
public class CustomerController {

    private final VipStatusService vipStatusService;

    public CustomerController(VipStatusService vipStatusService) {
        this.vipStatusService = vipStatusService;
    }

    @GetMapping("/{phoneNumber}/vip-status")
    public VipStatusResponse vipStatus(@PathVariable String phoneNumber) {
        return vipStatusService.evaluate(phoneNumber);
    }
}
