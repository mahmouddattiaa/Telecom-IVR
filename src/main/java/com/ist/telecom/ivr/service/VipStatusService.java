package com.ist.telecom.ivr.service;

import com.ist.telecom.ivr.dto.VipStatusResponse;
import org.springframework.stereotype.Service;

/**
 * Pure computation: VIP iff the sum of the digits of the (normalized E.164) phone number is prime.
 * Does not touch the database. Same logic powers the call flow's VIP fast path on the
 * Call Studio side and the standalone GET /api/v1/customer/{phoneNumber}/vip-status endpoint.
 */
@Service
public class VipStatusService {

    private final PhoneNumberNormalizer normalizer;

    public VipStatusService(PhoneNumberNormalizer normalizer) {
        this.normalizer = normalizer;
    }

    public VipStatusResponse evaluate(String rawPhone) {
        String normalized = normalizer.normalize(rawPhone);
        int digitSum = digitSum(normalized);
        boolean vip = Primes.isPrime(digitSum);
        // Echo back the raw form we received (not the normalized one) so Call Studio
        // can log exactly what it sent. Digits-only is what it sent, so we echo digits-only.
        return new VipStatusResponse(rawPhone, digitSum, vip);
    }

    static int digitSum(String e164) {
        int sum = 0;
        for (int i = 0; i < e164.length(); i++) {
            char c = e164.charAt(i);
            if (c >= '0' && c <= '9') {
                sum += c - '0';
            }
        }
        return sum;
    }
}
