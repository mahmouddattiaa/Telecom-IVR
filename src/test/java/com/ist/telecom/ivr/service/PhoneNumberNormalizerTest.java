package com.ist.telecom.ivr.service;

import com.ist.telecom.ivr.exception.InvalidPhoneException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PhoneNumberNormalizerTest {

    private final PhoneNumberNormalizer normalizer = new PhoneNumberNormalizer();

    @Test
    void digitsOnlyIsAccepted() {
        assertEquals("+201001000002", normalizer.normalize("201001000002"));
    }

    @Test
    void leadingPlusIsKept() {
        assertEquals("+201001000002", normalizer.normalize("+201001000002"));
    }

    @Test
    void egyptianNationalFormatIsRewritten() {
        assertEquals("+201001000002", normalizer.normalize("01001000002"));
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
        assertThrows(InvalidPhoneException.class, () -> normalizer.normalize("1234567"));
    }

    @Test
    void tooLongIsRejected() {
        assertThrows(InvalidPhoneException.class, () -> normalizer.normalize("1234567890123456"));
    }
}
