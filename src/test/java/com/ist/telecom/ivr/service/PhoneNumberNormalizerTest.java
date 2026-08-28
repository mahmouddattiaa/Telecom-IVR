package com.ist.telecom.ivr.service;

import com.ist.telecom.ivr.exception.InvalidPhoneException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PhoneNumberNormalizerTest {

    private final PhoneNumberNormalizer normalizer = new PhoneNumberNormalizer();

    @Test
    void egyptianNationalElevenDigitsIsAccepted() {
        // "01001000002" is 11 digits (0 + 10), the format DTMF collection produces.
        assertEquals("+201001000002", normalizer.normalize("01001000002"));
    }

    @Test
    void e164InternationalTwelveDigitsIsAccepted() {
        // "201001000002" is 12 digits, the canonical E.164 form for Egypt (+20 + 10).
        assertEquals("+201001000002", normalizer.normalize("201001000002"));
    }

    @Test
    void e164WithLeadingPlusTwelveDigitsIsAccepted() {
        assertEquals("+201001000002", normalizer.normalize("+201001000002"));
    }

    @Test
    void internationalPrefix0064StrippedToE164() {
        // 0064 is sometimes used instead of +20 in some systems; same result.
        assertEquals("+201001000002", normalizer.normalize("00201001000002"));
    }

    @Test
    void outerWhitespaceIsTrimmed() {
        assertEquals("+201001000002", normalizer.normalize("  201001000002  "));
    }

    @Test
    void embeddedGarbageIsRejected() {
        assertThrows(InvalidPhoneException.class, () -> normalizer.normalize("abc201001000002xyz"));
        assertThrows(InvalidPhoneException.class, () -> normalizer.normalize("+201-001-000002"));
        assertThrows(InvalidPhoneException.class, () -> normalizer.normalize("20 1001 0000 2"));
    }

    @Test
    void emptyOrNullIsRejected() {
        assertThrows(InvalidPhoneException.class, () -> normalizer.normalize(""));
        assertThrows(InvalidPhoneException.class, () -> normalizer.normalize("   "));
        assertThrows(InvalidPhoneException.class, () -> normalizer.normalize(null));
    }

    @Test
    void tooShortIsRejected() {
        // 5 digits, no leading 0/+ — bare branch, length 5
        assertThrows(InvalidPhoneException.class, () -> normalizer.normalize("12345"));
        // 6 chars starting with 0 — strips to 5, prepends 20 → 7 digits, still too short
        assertThrows(InvalidPhoneException.class, () -> normalizer.normalize("012345"));
    }

    @Test
    void tooLongIsRejected() {
        // 13 digits — one past the E.164 maximum for Egypt
        assertThrows(InvalidPhoneException.class, () -> normalizer.normalize("2010010000023"));
        assertThrows(InvalidPhoneException.class, () -> normalizer.normalize("1234567890123456"));
    }

    @Test
    void rejectedLengthsIncludeHelpfulDetail() {
        InvalidPhoneException ex = assertThrows(InvalidPhoneException.class,
                () -> normalizer.normalize("12345"));
        // message should mention the allowed lengths
        assert ex.getMessage().contains("11") && ex.getMessage().contains("12");
    }
}
