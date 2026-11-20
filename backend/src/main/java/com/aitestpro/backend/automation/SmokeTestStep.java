package com.aitestpro.backend.automation;

/**
 * One allowlisted smoke-test step with report metadata.
 */
public record SmokeTestStep(
        String testId,
        String scenario,
        String expectedResult,
        AllowlistedActionType type,
        String value,
        boolean mandatory
) {
}
