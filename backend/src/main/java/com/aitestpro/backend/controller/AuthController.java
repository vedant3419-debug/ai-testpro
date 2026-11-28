package com.aitestpro.backend.controller;

import com.aitestpro.backend.dto.auth.AuthResponse;
import com.aitestpro.backend.dto.auth.ChangePasswordRequest;
import com.aitestpro.backend.dto.auth.ForgotPasswordRequest;
import com.aitestpro.backend.dto.auth.ForgotPasswordResponse;
import com.aitestpro.backend.dto.auth.LoginChallengeResponse;
import com.aitestpro.backend.dto.auth.LoginRequest;
import com.aitestpro.backend.dto.auth.MailOutboxResponse;
import com.aitestpro.backend.dto.auth.OtpSendRequest;
import com.aitestpro.backend.dto.auth.OtpSendResponse;
import com.aitestpro.backend.dto.auth.OtpVerifyRequest;
import com.aitestpro.backend.dto.auth.ResetPasswordRequest;
import com.aitestpro.backend.dto.auth.SignupRequest;
import com.aitestpro.backend.dto.user.UserResponse;
import com.aitestpro.backend.service.AuthService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/signup")
    @ResponseStatus(HttpStatus.CREATED)
    public LoginChallengeResponse signup(@Valid @RequestBody SignupRequest request) {
        return authService.signup(request);
    }

    @PostMapping("/login")
    public LoginChallengeResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @PostMapping("/otp/send")
    public OtpSendResponse sendOtp(@Valid @RequestBody OtpSendRequest request) {
        return authService.sendOtp(request);
    }

    @PostMapping("/otp/resend")
    public OtpSendResponse resendOtp(@Valid @RequestBody OtpSendRequest request) {
        return authService.resendOtp(request);
    }

    @PostMapping("/otp/verify")
    public AuthResponse verifyOtp(@Valid @RequestBody OtpVerifyRequest request) {
        return authService.verifyOtp(request);
    }

    @PostMapping("/logout")
    public Map<String, String> logout(HttpServletRequest request) {
        authService.logout(request.getHeader(HttpHeaders.AUTHORIZATION));
        return Map.of("message", "Signed out.");
    }

    @GetMapping("/me")
    public UserResponse me() {
        return authService.me();
    }

    @PostMapping("/change-password")
    public Map<String, String> changePassword(@Valid @RequestBody ChangePasswordRequest request) {
        authService.changePassword(request);
        return Map.of("message", "Password updated.");
    }

    @PostMapping("/forgot-password")
    public ForgotPasswordResponse forgotPassword(@Valid @RequestBody ForgotPasswordRequest request) {
        return authService.forgotPassword(request);
    }

    @PostMapping("/reset-password")
    public Map<String, String> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        authService.resetPassword(request);
        return Map.of("message", "Password updated. You can sign in with your new password.");
    }

    @GetMapping("/demo-inbox")
    public List<MailOutboxResponse> demoInbox(@RequestParam(required = false) String recipient) {
        return authService.demoInbox(recipient);
    }
}
