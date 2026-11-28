package com.aitestpro.backend.util;

import com.aitestpro.backend.common.BusinessException;

/**
 * Builds and validates E.164 phone numbers for international SMS OTP.
 */
public final class PhoneNormalizer {

    private PhoneNormalizer() {
    }

    public static String toE164(String countryDialCode, String nationalNumber) {
        String dial = digitsOnly(countryDialCode);
        String national = digitsOnly(nationalNumber);
        if (dial.isEmpty() || national.isEmpty()) {
            throw new BusinessException("Enter a country code and mobile number.");
        }
        if (dial.length() > 4 || national.length() < 6 || national.length() > 15) {
            throw new BusinessException("Mobile number looks invalid. Use your national number without leading zeros if unsure.");
        }
        // Drop a single leading 0 from national numbers (common in many countries).
        if (national.startsWith("0")) {
            national = national.substring(1);
        }
        String e164 = "+" + dial + national;
        return validateE164(e164);
    }

    public static String normalizeOrValidate(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new BusinessException("Mobile number is required.");
        }
        String trimmed = raw.trim().replace(" ", "").replace("-", "");
        if (!trimmed.startsWith("+")) {
            throw new BusinessException("Phone must include country code, e.g. +919876543210.");
        }
        return validateE164("+" + digitsOnly(trimmed));
    }

    public static String validateE164(String e164) {
        if (e164 == null || !e164.matches("^\\+[1-9]\\d{7,14}$")) {
            throw new BusinessException("Phone must be international E.164 format, e.g. +14155552671.");
        }
        return e164;
    }

    public static String mask(String e164) {
        if (e164 == null || e164.length() < 6) {
            return "****";
        }
        int keep = Math.min(4, e164.length() - 2);
        return e164.substring(0, 2) + "******" + e164.substring(e164.length() - keep);
    }

    public static String maskEmail(String email) {
        if (email == null || !email.contains("@")) {
            return "****";
        }
        String[] parts = email.split("@", 2);
        String local = parts[0];
        String domain = parts[1];
        String shown = local.length() <= 2 ? local.charAt(0) + "*" : local.substring(0, 2) + "***";
        return shown + "@" + domain;
    }

    private static String digitsOnly(String value) {
        if (value == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c >= '0' && c <= '9') {
                sb.append(c);
            }
        }
        return sb.toString();
    }
}
