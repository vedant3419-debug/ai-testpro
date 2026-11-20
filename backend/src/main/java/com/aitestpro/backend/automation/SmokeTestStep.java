package com.aitestpro.backend.automation;

/**
 * One allowlisted smoke-test step.
 */
public record SmokeTestStep(
        AllowlistedActionType type,
        String description,
        String value
) {
}
