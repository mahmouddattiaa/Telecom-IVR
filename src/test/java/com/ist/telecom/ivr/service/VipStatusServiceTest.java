package com.ist.telecom.ivr.service;

import com.ist.telecom.ivr.dto.VipStatusResponse;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VipStatusServiceTest {

    private final VipStatusService service = new VipStatusService(new PhoneNumberNormalizer());

    @Test
    void vipTrueForPrimeDigitSum() {
        VipStatusResponse r = service.evaluate("201001000001"); // sum = 5
        assertTrue(r.vip());
        assertEquals(5, r.digitSum());
        assertEquals("201001000001", r.phoneNumber());
    }

    @Test
    void vipFalseForCompositeDigitSum() {
        VipStatusResponse r = service.evaluate("201001000002"); // sum = 6
        assertFalse(r.vip());
        assertEquals(6, r.digitSum());
    }

    @Test
    void normalizationIsAppliedBeforeSumming() {
        // All three forms must yield the same digit sum.
        int s1 = service.evaluate("201001000001").digitSum();
        int s2 = service.evaluate("+201001000001").digitSum();
        int s3 = service.evaluate("01001000001").digitSum();
        assertEquals(s1, s2);
        assertEquals(s1, s3);
    }

    @Test
    void allSeedNumbersResolveCorrectly() {
        assertTrue(service.evaluate("201001000001").vip());   // sum 5  prime
        assertFalse(service.evaluate("201001000002").vip());  // sum 6
        assertTrue(service.evaluate("201001000003").vip());   // sum 7  prime
        assertFalse(service.evaluate("201001000004").vip());  // sum 8
    }
}
