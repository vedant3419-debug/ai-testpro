package com.aitestpro.backend.util;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PhoneNormalizerTest {

    @Test
    void toE164StripsLeadingZero() {
        assertEquals("+919876543210", PhoneNormalizer.toE164("91", "09876543210"));
    }

    @Test
    void maskEmailKeepsDomain() {
        String masked = PhoneNormalizer.maskEmail("vedant@gmail.com");
        assertTrue(masked.endsWith("@gmail.com"));
        assertTrue(masked.startsWith("ve"));
    }
}
