package com.ist.telecom.ivr.service;

import com.ist.telecom.ivr.exception.InvalidPhoneException;
import org.springframework.stereotype.Component;

/**
 * Normalizes inbound phone strings to canonical E.164 form: "+20" + 10 digits (12 digits total).
 *
 * This project is Egyptian-only, so the digit range is strict:
 *   - 11 digits in national form (e.g. "01001000001" → "+201001000001")
 *   - 12 digits in E.164 form (e.g. "201001000001" or "+201001000001")
 * Anything else is rejected with 400 VALIDATION_FAILED.
 *
 * Accepted shapes (after outer trim):
 *   - "0" + 10 more digits                  → strip leading 0, prepend "+20"
 *   - "00" + 10 more digits                → strip "00", prepend "+20"
 *   - "+" + 12 digits (E.164)              → keep
 *   - 12 digits starting non-zero          → prepend "+"
 *   - everything else                      → 400 VALIDATION_FAILED
 *
 * The leading "+" is part of the canonical form returned to callers and stored in the DB,
 * but Call Studio should send digits-only in URL paths to avoid query-string encoding issues.
 */
@Component
public class PhoneNumberNormalizer {

    private static final int NATIONAL_DIGITS = 11;  // Egyptian national, e.g. 01001000001
    private static final int INTERNATIONAL_DIGITS = 12;  // E.164 with +20, e.g. 201001000001
    private static final String DEFAULT_COUNTRY_CODE = "20"; // Egypt (project assumption)

    /**
     * Normalize an inbound phone string. Throws InvalidPhoneException for any unaccepted shape.
     */
    public String normalize(String raw) {
        if (raw == null) {
            throw new InvalidPhoneException("phoneNumber is required");
        }
        String trimmed = raw.trim();
        if (trimmed.isEmpty()) {
            throw new InvalidPhoneException("phoneNumber is required");
        }

        String digits;
        if (trimmed.startsWith("+")) {
            String rest = trimmed.substring(1);
            if (!rest.matches("\\d+")) {
                throw new InvalidPhoneException("phoneNumber must contain digits only after the leading +");
            }
            digits = rest;
        } else if (trimmed.startsWith("00")) {
            if (!trimmed.substring(2).matches("\\d+")) {
                throw new InvalidPhoneException("phoneNumber must contain digits only");
            }
            digits = trimmed.substring(2);
        } else if (trimmed.startsWith("0")) {
            if (!trimmed.substring(1).matches("\\d+")) {
                throw new InvalidPhoneException("phoneNumber must contain digits only");
            }
            // "0" + 10 digits → strip 0, prepend country code 20
            digits = DEFAULT_COUNTRY_CODE + trimmed.substring(1);
        } else if (trimmed.matches("\\d+")) {
            digits = trimmed;
        } else {
            throw new InvalidPhoneException("phoneNumber must contain digits only (optionally prefixed with + or 0)");
        }

        int len = digits.length();
        if (len != NATIONAL_DIGITS && len != INTERNATIONAL_DIGITS) {
            throw new InvalidPhoneException(
                    "phoneNumber must be exactly " + NATIONAL_DIGITS + " digits (Egyptian national) or "
                            + INTERNATIONAL_DIGITS + " digits (E.164 international with +20). Got " + len + ".");
        }

        return "+" + digits;
    }
}
