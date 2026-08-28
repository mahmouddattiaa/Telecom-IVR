package com.ist.telecom.ivr.service;

import com.ist.telecom.ivr.exception.InvalidPhoneException;
import org.springframework.stereotype.Component;

/**
 * Normalizes inbound phone strings to canonical E.164 form: "+" + 8-15 digits.
 *
 * Accepted shapes (after outer trim):
 *   - "+" + 8-15 digits              → keep
 *   - 8-15 digits starting non-zero  → prepend "+"
 *   - "0" + 7-14 more digits (EG)    → strip leading 0, prepend "+20"
 *   - everything else                → 400 VALIDATION_FAILED
 *
 * The leading "+" is part of the canonical form returned to callers and stored in the DB,
 * but Call Studio should send digits-only in URL paths to avoid query-string encoding issues.
 */
@Component
public class PhoneNumberNormalizer {

    private static final int MIN_DIGITS = 8;
    private static final int MAX_DIGITS = 15;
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
            digits = DEFAULT_COUNTRY_CODE + trimmed.substring(1);
        } else if (trimmed.matches("\\d+")) {
            digits = trimmed;
        } else {
            throw new InvalidPhoneException("phoneNumber must contain digits only (optionally prefixed with + or 0)");
        }

        if (digits.length() < MIN_DIGITS || digits.length() > MAX_DIGITS) {
            throw new InvalidPhoneException(
                    "phoneNumber must have between " + MIN_DIGITS + " and " + MAX_DIGITS + " digits after normalization");
        }

        return "+" + digits;
    }
}
