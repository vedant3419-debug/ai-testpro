package com.aitestpro.backend.dto.auth;

import com.aitestpro.backend.domain.enums.OtpChannel;

/**
 * OTP send acknowledgement. Never includes the raw OTP code.
 */
public class OtpSendResponse {

    private final String challengeId;
    private final OtpChannel channel;
    private final String destinationMasked;
    private final String message;
    private final int expiresInSeconds;
    private final int resendAfterSeconds;

    public OtpSendResponse(
            String challengeId,
            OtpChannel channel,
            String destinationMasked,
            String message,
            int expiresInSeconds,
            int resendAfterSeconds
    ) {
        this.challengeId = challengeId;
        this.channel = channel;
        this.destinationMasked = destinationMasked;
        this.message = message;
        this.expiresInSeconds = expiresInSeconds;
        this.resendAfterSeconds = resendAfterSeconds;
    }

    public String getChallengeId() {
        return challengeId;
    }

    public OtpChannel getChannel() {
        return channel;
    }

    public String getDestinationMasked() {
        return destinationMasked;
    }

    public String getMessage() {
        return message;
    }

    public int getExpiresInSeconds() {
        return expiresInSeconds;
    }

    public int getResendAfterSeconds() {
        return resendAfterSeconds;
    }
}
