package com.aitestpro.backend.dto.auth;

public class ForgotPasswordResponse {

    private final String message;
    /** Present only in local mail mode so the demo UI can show the reset token. */
    private final String demoResetToken;
    private final boolean localMailMode;

    public ForgotPasswordResponse(String message, String demoResetToken, boolean localMailMode) {
        this.message = message;
        this.demoResetToken = demoResetToken;
        this.localMailMode = localMailMode;
    }

    public String getMessage() {
        return message;
    }

    public String getDemoResetToken() {
        return demoResetToken;
    }

    public boolean isLocalMailMode() {
        return localMailMode;
    }
}
