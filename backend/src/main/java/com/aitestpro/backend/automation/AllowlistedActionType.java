package com.aitestpro.backend.automation;

/** Allowlisted browser actions for smoke tests. */
public enum AllowlistedActionType {
    OPEN,
    CLICK,
    TYPE,
    WAIT_READY,
    ASSERT_TITLE_NOT_EMPTY,
    ASSERT_BODY_VISIBLE,
    ASSERT_NAV_PRESENT,
    ASSERT_FORM_PRESENT,
    ASSERT_INPUT_PRESENT,
    ASSERT_BUTTON_ENABLED,
    SAFE_SAME_HOST_NAV,
    SCREENSHOT,
    /** Not executed by Selenium — left for the tester to mark in the Results window. */
    MANUAL_REVIEW
}
