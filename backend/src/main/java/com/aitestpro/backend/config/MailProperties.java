package com.aitestpro.backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "aitestpro.mail")
public class MailProperties {

    /**
     * local = write to mail_outbox + logs (no SMTP). smtp = use Spring Mail.
     */
    private String mode = "local";
    private String from = "noreply@aitestpro.local";
    private int resetTokenMinutes = 30;

    public String getMode() {
        return mode;
    }

    public void setMode(String mode) {
        this.mode = mode;
    }

    public String getFrom() {
        return from;
    }

    public void setFrom(String from) {
        this.from = from;
    }

    public int getResetTokenMinutes() {
        return resetTokenMinutes;
    }

    public void setResetTokenMinutes(int resetTokenMinutes) {
        this.resetTokenMinutes = resetTokenMinutes;
    }

    public boolean isLocalMode() {
        return mode == null || mode.isBlank() || "local".equalsIgnoreCase(mode.trim());
    }
}
