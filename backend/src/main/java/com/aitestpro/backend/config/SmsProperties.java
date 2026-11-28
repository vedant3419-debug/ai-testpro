package com.aitestpro.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * Kept for config compatibility. SMS delivery is Twilio-only (real phone messages).
 */
@Component
@ConfigurationProperties(prefix = "aitestpro.sms")
public class SmsProperties {

    /** Always twilio for real SMS. */
    private String mode = "twilio";

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }
}
