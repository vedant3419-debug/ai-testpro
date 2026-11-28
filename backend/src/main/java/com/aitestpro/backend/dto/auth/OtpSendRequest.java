package com.aitestpro.backend.dto.auth;

import com.aitestpro.backend.domain.enums.OtpChannel;
import jakarta.validation.constraints.NotBlank;

public class OtpSendRequest {

    @NotBlank
    private String challengeId;

    /** EMAIL or SMS. Required for /otp/send; optional on /otp/resend (uses last channel). */
    private OtpChannel channel;

    /** Optional: attach/update phone on first SMS (E.164 or dial code + national). */
    private String phoneE164;

    private String countryDialCode;
    private String nationalNumber;

    public String getChallengeId() {
        return challengeId;
    }

    public void setChallengeId(String challengeId) {
        this.challengeId = challengeId;
    }

    public OtpChannel getChannel() {
        return channel;
    }

    public void setChannel(OtpChannel channel) {
        this.channel = channel;
    }

    public String getPhoneE164() {
        return phoneE164;
    }

    public void setPhoneE164(String phoneE164) {
        this.phoneE164 = phoneE164;
    }

    public String getCountryDialCode() {
        return countryDialCode;
    }

    public void setCountryDialCode(String countryDialCode) {
        this.countryDialCode = countryDialCode;
    }

    public String getNationalNumber() {
        return nationalNumber;
    }

    public void setNationalNumber(String nationalNumber) {
        this.nationalNumber = nationalNumber;
    }
}
