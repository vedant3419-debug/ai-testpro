package com.aitestpro.backend.dto.auth;

import com.aitestpro.backend.domain.enums.OtpChannel;
import com.aitestpro.backend.domain.enums.UserRole;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public class LoginRequest {

    @NotBlank
    private String usernameOrEmail;

    @NotBlank
    private String password;

    /** Portal role: QA_TESTER or DEVELOPER. Must match the account (cannot be changed). */
    @NotNull
    private UserRole role;

    /**
     * Chosen login method: EMAIL or SMS. Only one is required per login.
     * OTP is sent automatically on this channel after password check.
     */
    @NotNull
    private OtpChannel channel;

    public String getUsernameOrEmail() {
        return usernameOrEmail;
    }

    public void setUsernameOrEmail(String usernameOrEmail) {
        this.usernameOrEmail = usernameOrEmail;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }

    public OtpChannel getChannel() {
        return channel;
    }

    public void setChannel(OtpChannel channel) {
        this.channel = channel;
    }
}
