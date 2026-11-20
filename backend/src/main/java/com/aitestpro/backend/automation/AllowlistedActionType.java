package com.aitestpro.backend.automation;

/**
 * Only these action types may be executed by the controlled automation engine.
 * Arbitrary AI-generated Java is never compiled or run.
 */
public enum AllowlistedActionType {
    OPEN,
    CLICK,
    TYPE,
    WAIT_READY,
    ASSERT_TITLE_NOT_EMPTY,
    ASSERT_BODY_VISIBLE,
    SCREENSHOT
}
