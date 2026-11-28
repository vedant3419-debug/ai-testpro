package com.aitestpro.backend.dto.auth;

import com.aitestpro.backend.domain.enums.OtpChannel;

/**
 * Returned after password check / account create — client must complete OTP before a session is issued.
 * Never includes the raw OTP.
 */
public class LoginChallengeResponse {

    private final boolean requiresOtp;
    private final String challengeId;
    private final String emailMasked;
    private final String phoneMasked;
    private final boolean phoneAvailable;
    private final String message;
    private final String step;
    private final OtpChannel channel;
    private final String destinationMasked;
    private final int expiresInSeconds;
    private final int resendAfterSeconds;
    private final boolean otpSent;

    public LoginChallengeResponse(
            String challengeId,
            String emailMasked,
            String phoneMasked,
            boolean phoneAvailable,
            String step,
            String message,
            OtpChannel channel,
            String destinationMasked,
            int expiresInSeconds,
            int resendAfterSeconds,
            boolean otpSent
    ) {
        this.requiresOtp = true;
        this.challengeId = challengeId;
        this.emailMasked = emailMasked;
        this.phoneMasked = phoneMasked;
        this.phoneAvailable = phoneAvailable;
        this.step = step;
        this.message = message;
        this.channel = channel;
        this.destinationMasked = destinationMasked;
        this.expiresInSeconds = expiresInSeconds;
        this.resendAfterSeconds = resendAfterSeconds;
        this.otpSent = otpSent;
    }

    public boolean isRequiresOtp() {
        return requiresOtp;
    }

    public String getChallengeId() {
        return challengeId;
    }

    public String getEmailMasked() {
        return emailMasked;
    }

    public String getPhoneMasked() {
        return phoneMasked;
    }

    public boolean isPhoneAvailable() {
        return phoneAvailable;
    }

    public String getMessage() {
        return message;
    }

    public String getStep() {
        return step;
    }

    public OtpChannel getChannel() {
        return channel;
    }

    public String getDestinationMasked() {
        return destinationMasked;
    }

    public int getExpiresInSeconds() {
        return expiresInSeconds;
    }

    public int getResendAfterSeconds() {
        return resendAfterSeconds;
    }

    public boolean isOtpSent() {
        return otpSent;
    }
}
