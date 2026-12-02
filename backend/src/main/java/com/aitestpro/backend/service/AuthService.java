package com.aitestpro.backend.service;

import com.aitestpro.backend.common.BusinessException;
import com.aitestpro.backend.config.MailProperties;
import com.aitestpro.backend.domain.AuthSession;
import com.aitestpro.backend.domain.OtpChallenge;
import com.aitestpro.backend.domain.PasswordResetToken;
import com.aitestpro.backend.domain.User;
import com.aitestpro.backend.domain.enums.OtpChannel;
import com.aitestpro.backend.domain.enums.OtpPurpose;
import com.aitestpro.backend.domain.enums.UserRole;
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
import com.aitestpro.backend.repository.AuthSessionRepository;
import com.aitestpro.backend.repository.OtpChallengeRepository;
import com.aitestpro.backend.repository.PasswordResetTokenRepository;
import com.aitestpro.backend.repository.UserRepository;
import com.aitestpro.backend.security.AuthSupport;
import com.aitestpro.backend.security.UserPrincipal;
import com.aitestpro.backend.util.PhoneNormalizer;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class AuthService {

    private static final int SESSION_DAYS = 7;
    private static final int OTP_TTL_MINUTES = 5;
    private static final int OTP_RESEND_SECONDS = 60;
    private static final SecureRandom SECURE_RANDOM = new SecureRandom();

    private final UserRepository userRepository;
    private final AuthSessionRepository authSessionRepository;
    private final PasswordResetTokenRepository passwordResetTokenRepository;
    private final OtpChallengeRepository otpChallengeRepository;
    private final PasswordEncoder passwordEncoder;
    private final AppMailService appMailService;
    private final MailProperties mailProperties;
    private final AppSmsService appSmsService;

    public AuthService(
            UserRepository userRepository,
            AuthSessionRepository authSessionRepository,
            PasswordResetTokenRepository passwordResetTokenRepository,
            OtpChallengeRepository otpChallengeRepository,
            PasswordEncoder passwordEncoder,
            AppMailService appMailService,
            MailProperties mailProperties,
            AppSmsService appSmsService
    ) {
        this.userRepository = userRepository;
        this.authSessionRepository = authSessionRepository;
        this.passwordResetTokenRepository = passwordResetTokenRepository;
        this.otpChallengeRepository = otpChallengeRepository;
        this.passwordEncoder = passwordEncoder;
        this.appMailService = appMailService;
        this.mailProperties = mailProperties;
        this.appSmsService = appSmsService;
    }

    public LoginChallengeResponse signup(SignupRequest request) {
        if (userRepository.existsByUsernameIgnoreCase(request.getUsername())) {
            throw new BusinessException("Username already taken. Choose another.");
        }
        if (userRepository.existsByEmailIgnoreCase(request.getEmail())) {
            throw new BusinessException("An account with this email already exists. Try Sign In or Forgot Password.");
        }
        UserRole role = requirePortalRole(request.getRole());
        OtpChannel channel = request.getChannel() == null ? OtpChannel.EMAIL : request.getChannel();
        User user = new User(
                request.getUsername().trim(),
                request.getEmail().trim().toLowerCase(Locale.ROOT),
                passwordEncoder.encode(request.getPassword()),
                request.getFullName().trim(),
                role
        );
        String phone = resolveSignupPhone(request);
        if (channel == OtpChannel.SMS && phone == null) {
            throw new BusinessException("Mobile number is required for SMS verification.");
        }
        if (phone != null) {
            if (userRepository.existsByPhoneE164(phone)) {
                throw new BusinessException("That mobile number is already registered.");
            }
            user.setPhoneE164(phone);
        }
        User saved = userRepository.save(user);
        return createChallengeAndSendOtp(saved, true, channel, null);
    }

    public LoginChallengeResponse login(LoginRequest request) {
        UserRole portalRole = requirePortalRole(request.getRole());
        OtpChannel channel = request.getChannel();
        if (channel == null) {
            throw new BusinessException("Choose Continue with Email or Continue with Mobile.");
        }
        User user = findLoginUser(request.getUsernameOrEmail().trim(), portalRole)
                .orElseThrow(() -> new BusinessException("Invalid username, email, mobile, or password."));
        if (!user.isActive()) {
            throw new BusinessException("This account is inactive. Ask your teacher or admin for help.");
        }
        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new BusinessException("Invalid username, email, mobile, or password.");
        }
        if (user.getRole() != portalRole) {
            String accountLabel = roleLabel(user.getRole());
            String portalLabel = roleLabel(portalRole);
            throw new BusinessException(
                    "This account is a " + accountLabel + ". Use the " + accountLabel
                            + " sign-in portal (not " + portalLabel + "). "
                            + "You cannot change your assigned role at login.");
        }
        OtpSendRequest phoneAttach = null;
        if (channel == OtpChannel.SMS
                && (user.getPhoneE164() == null || user.getPhoneE164().isBlank())) {
            throw new BusinessException(
                    "No mobile number on this account. Sign up again with a mobile number, or use Continue with Email.");
        }
        return createChallengeAndSendOtp(user, false, channel, phoneAttach);
    }

    private LoginChallengeResponse createChallengeAndSendOtp(
            User user,
            boolean signup,
            OtpChannel channel,
            OtpSendRequest phoneAttach
    ) {
        String publicId = UUID.randomUUID().toString().replace("-", "");
        Instant expiresAt = Instant.now().plus(OTP_TTL_MINUTES, ChronoUnit.MINUTES);
        OtpChallenge challenge = new OtpChallenge(publicId, user, OtpPurpose.LOGIN, expiresAt);
        otpChallengeRepository.save(challenge);

        OtpSendRequest sendReq = phoneAttach == null ? new OtpSendRequest() : phoneAttach;
        sendReq.setChallengeId(publicId);
        sendReq.setChannel(channel);
        OtpSendResponse sent = dispatchOtp(challenge, user, sendReq);

        boolean phoneAvailable = user.getPhoneE164() != null && !user.getPhoneE164().isBlank();
        String step = signup ? "SIGNUP" : "LOGIN";
        String message = signup
                ? "Account created. OTP sent — verify to open your dashboard."
                : "OTP sent — verify to continue. Email and mobile are optional alternatives; only one is required.";
        return new LoginChallengeResponse(
                publicId,
                PhoneNormalizer.maskEmail(user.getEmail()),
                phoneAvailable ? PhoneNormalizer.mask(user.getPhoneE164()) : null,
                phoneAvailable,
                step,
                message,
                channel,
                sent.getDestinationMasked(),
                OTP_TTL_MINUTES * 60,
                OTP_RESEND_SECONDS,
                true
        );
    }

    private Optional<User> findLoginUser(String key, UserRole portalRole) {
        if (key == null || key.isBlank()) {
            return Optional.empty();
        }
        String trimmed = key.trim();
        if (trimmed.contains("@")) {
            List<User> byEmail = userRepository.findAllByEmailIgnoreCase(trimmed);
            Optional<User> matchingPortal = byEmail.stream()
                    .filter(u -> u.getRole() == portalRole)
                    .findFirst();
            if (matchingPortal.isPresent()) {
                return matchingPortal;
            }
            if (!byEmail.isEmpty()) {
                return Optional.of(byEmail.get(0));
            }
            return userRepository.findByUsernameIgnoreCase(trimmed);
        }
        Optional<User> byPhone = findByPhoneKey(trimmed);
        if (byPhone.isPresent()) {
            User phoneUser = byPhone.get();
            if (phoneUser.getRole() == portalRole) {
                return byPhone;
            }
            return Optional.of(phoneUser); // role mismatch reported by caller
        }
        return userRepository.findByUsernameIgnoreCase(trimmed);
    }

    private Optional<User> findByPhoneKey(String key) {
        String compact = key.replace(" ", "").replace("-", "");
        if (compact.startsWith("+")) {
            try {
                return userRepository.findByPhoneE164(PhoneNormalizer.normalizeOrValidate(compact));
            } catch (BusinessException ignored) {
                return Optional.empty();
            }
        }
        if (compact.chars().allMatch(Character::isDigit) && compact.length() >= 10 && compact.length() <= 15) {
            Optional<User> withPlus = userRepository.findByPhoneE164("+" + compact);
            if (withPlus.isPresent()) {
                return withPlus;
            }
        }
        return Optional.empty();
    }

    public OtpSendResponse sendOtp(OtpSendRequest request) {
        OtpChallenge challenge = requireOpenChallenge(request.getChallengeId());
        User user = challenge.getUser();
        OtpChannel channel = request.getChannel();
        if (channel == null) {
            throw new BusinessException("Choose Email or Mobile to receive your code.");
        }
        return dispatchOtp(challenge, user, request);
    }

    public OtpSendResponse resendOtp(OtpSendRequest request) {
        OtpChallenge challenge = requireOpenChallenge(request.getChallengeId());
        if (request.getChannel() == null && challenge.getChannel() != null) {
            request.setChannel(challenge.getChannel());
        }
        if (request.getChannel() == null) {
            throw new BusinessException("Choose Email or Mobile first.");
        }
        return dispatchOtp(challenge, challenge.getUser(), request);
    }

    private OtpSendResponse dispatchOtp(OtpChallenge challenge, User user, OtpSendRequest request) {
        OtpChannel channel = request.getChannel();
        if (challenge.getLastSentAt() != null
                && challenge.getLastSentAt().plusSeconds(OTP_RESEND_SECONDS).isAfter(Instant.now())) {
            long wait = OTP_RESEND_SECONDS
                    - ChronoUnit.SECONDS.between(challenge.getLastSentAt(), Instant.now());
            throw new BusinessException(
                    "Please wait " + Math.max(wait, 1) + " second(s) before resending the OTP.");
        }

        if (channel == OtpChannel.SMS) {
            ensurePhoneForSms(user, request);
        }

        String code = generateOtpCode();
        challenge.setChannel(channel);
        challenge.setExpiresAt(Instant.now().plus(OTP_TTL_MINUTES, ChronoUnit.MINUTES));
        challenge.setLastSentAt(Instant.now());

        String destinationMasked;
        if (channel == OtpChannel.EMAIL) {
            challenge.setCodeHash(sha256(code));
            sendEmailOtp(user, code);
            destinationMasked = PhoneNormalizer.maskEmail(user.getEmail());
        } else {
            // Trial Twilio may replace the body with sms_2fa and its own code — hash what was delivered.
            String deliveredCode = appSmsService.sendOtp(user.getPhoneE164(), code, OTP_TTL_MINUTES);
            challenge.setCodeHash(sha256(deliveredCode));
            destinationMasked = PhoneNormalizer.mask(user.getPhoneE164());
        }

        return new OtpSendResponse(
                challenge.getPublicId(),
                channel,
                destinationMasked,
                "Verification code sent to " + destinationMasked + ".",
                OTP_TTL_MINUTES * 60,
                OTP_RESEND_SECONDS
        );
    }

    public AuthResponse verifyOtp(OtpVerifyRequest request) {
        OtpChallenge challenge = requireOpenChallenge(request.getChallengeId());
        if (challenge.getCodeHash() == null) {
            throw new BusinessException("Request a verification code first.");
        }
        if (challenge.isExpired()) {
            throw new BusinessException("OTP expired. Request a new code.");
        }
        if (!challenge.canAttempt()) {
            throw new BusinessException("Too many incorrect attempts. Sign in again.");
        }

        String provided = request.getCode() == null ? "" : request.getCode().trim().replace(" ", "");
        if (!challenge.getCodeHash().equals(sha256(provided))) {
            challenge.incrementAttempts();
            int left = challenge.getMaxAttempts() - challenge.getAttempts();
            if (left <= 0) {
                challenge.markConsumed();
                throw new BusinessException("Too many incorrect codes (max 3). Sign in again.");
            }
            throw new BusinessException("Incorrect or invalid OTP. " + left + " attempt(s) left.");
        }

        challenge.markConsumed();
        User user = challenge.getUser();
        if (challenge.getChannel() == OtpChannel.EMAIL) {
            user.setEmailVerified(true);
        } else if (challenge.getChannel() == OtpChannel.SMS && user.getPhoneE164() != null) {
            user.setPhoneVerified(true);
        }
        user.setLastLoginAt(Instant.now());
        return issueSession(user);
    }

    private void ensurePhoneForSms(User user, OtpSendRequest request) {
        if (user.getPhoneE164() != null && !user.getPhoneE164().isBlank()) {
            return;
        }
        String phone;
        if (request.getPhoneE164() != null && !request.getPhoneE164().isBlank()) {
            phone = PhoneNormalizer.normalizeOrValidate(request.getPhoneE164());
        } else if (request.getCountryDialCode() != null && request.getNationalNumber() != null) {
            phone = PhoneNormalizer.toE164(request.getCountryDialCode(), request.getNationalNumber());
        } else {
            throw new BusinessException(
                    "No mobile number on this account. Enter country code and number to receive SMS OTP.");
        }
        if (userRepository.existsByPhoneE164(phone)) {
            throw new BusinessException("That mobile number is already registered to another account.");
        }
        user.setPhoneE164(phone);
    }

    private String resolveSignupPhone(SignupRequest request) {
        if (request.getPhoneE164() != null && !request.getPhoneE164().isBlank()) {
            return PhoneNormalizer.normalizeOrValidate(request.getPhoneE164());
        }
        if (request.getNationalNumber() != null && !request.getNationalNumber().isBlank()) {
            return PhoneNormalizer.toE164(request.getCountryDialCode(), request.getNationalNumber());
        }
        return null;
    }

    private void sendEmailOtp(User user, String code) {
        String body = """
                Hello %s,

                Your AI TestPro login verification code is:

                %s

                It expires in %d minutes. If you did not try to sign in, ignore this email.
                """.formatted(user.getFullName(), code, OTP_TTL_MINUTES);
        appMailService.sendOtpMail(user.getEmail(), "AI TestPro login code", body);
    }

    private OtpChallenge requireOpenChallenge(String challengeId) {
        if (challengeId == null || challengeId.isBlank()) {
            throw new BusinessException("Missing verification challenge. Sign in again.");
        }
        OtpChallenge challenge = otpChallengeRepository.findByPublicId(challengeId.trim())
                .orElseThrow(() -> new BusinessException("Verification challenge not found. Sign in again."));
        if (challenge.isConsumed()) {
            throw new BusinessException("This verification was already used. Sign in again.");
        }
        if (challenge.isExpired()) {
            throw new BusinessException("Verification expired. Sign in again.");
        }
        return challenge;
    }

    private static String generateOtpCode() {
        int value = SECURE_RANDOM.nextInt(1_000_000);
        return String.format("%06d", value);
    }

    private static UserRole requirePortalRole(UserRole role) {
        if (role == UserRole.QA_TESTER || role == UserRole.DEVELOPER || role == UserRole.ADMIN) {
            return role;
        }
        throw new BusinessException("Choose Tester, Developer, or Administrator to continue.");
    }

    private static String roleLabel(UserRole role) {
        if (role == UserRole.DEVELOPER) {
            return "Developer";
        }
        if (role == UserRole.QA_TESTER) {
            return "Tester";
        }
        if (role == UserRole.ADMIN) {
            return "Administrator";
        }
        return role == null ? "unknown role" : role.name();
    }

    public void logout(String bearerToken) {
        AuthSupport.requirePrincipal();
        if (bearerToken == null || bearerToken.isBlank()) {
            return;
        }
        String token = bearerToken.regionMatches(true, 0, "Bearer ", 0, 7)
                ? bearerToken.substring(7).trim()
                : bearerToken.trim();
        authSessionRepository.findByTokenAndRevokedAtIsNull(token).ifPresent(AuthSession::revoke);
    }

    @Transactional(readOnly = true)
    public UserResponse me() {
        UserPrincipal principal = AuthSupport.requirePrincipal();
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new BusinessException("Please sign in to continue."));
        return UserResponse.from(user);
    }

    public void changePassword(ChangePasswordRequest request) {
        UserPrincipal principal = AuthSupport.requirePrincipal();
        User user = userRepository.findById(principal.getId())
                .orElseThrow(() -> new BusinessException("Please sign in to continue."));
        if (!passwordEncoder.matches(request.getCurrentPassword(), user.getPasswordHash())) {
            throw new BusinessException("Current password is incorrect.");
        }
        if (request.getCurrentPassword().equals(request.getNewPassword())) {
            throw new BusinessException("New password must be different from the current password.");
        }
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
    }

    public ForgotPasswordResponse forgotPassword(ForgotPasswordRequest request) {
        String email = request.getEmail().trim().toLowerCase(Locale.ROOT);
        Optional<User> userOpt = userRepository.findFirstByEmailIgnoreCaseOrderByIdAsc(email);
        String publicMessage = "If that email is registered, a reset link was sent. "
                + "In local demo mode, open Demo Inbox or use the token shown below.";

        if (userOpt.isEmpty()) {
            return new ForgotPasswordResponse(publicMessage, null, mailProperties.isLocalMode());
        }

        User user = userOpt.get();
        String rawToken = UUID.randomUUID().toString().replace("-", "");
        Instant expiresAt = Instant.now().plus(mailProperties.getResetTokenMinutes(), ChronoUnit.MINUTES);
        passwordResetTokenRepository.save(new PasswordResetToken(user, sha256(rawToken), expiresAt));

        String body = """
                Hello %s,

                Use this one-time password reset token within %d minutes:

                %s

                If you did not request a reset, ignore this message.
                """.formatted(user.getFullName(), mailProperties.getResetTokenMinutes(), rawToken);

        appMailService.send(user.getEmail(), "AI TestPro password reset", body);

        String demoToken = mailProperties.isLocalMode() ? rawToken : null;
        return new ForgotPasswordResponse(publicMessage, demoToken, mailProperties.isLocalMode());
    }

    public void resetPassword(ResetPasswordRequest request) {
        String hash = sha256(request.getToken().trim());
        PasswordResetToken token = passwordResetTokenRepository.findByTokenHash(hash)
                .orElseThrow(() -> new BusinessException("Reset token is invalid or already used."));
        if (!token.isUsable()) {
            throw new BusinessException("Reset token has expired or was already used. Request a new one.");
        }
        User user = token.getUser();
        user.setPasswordHash(passwordEncoder.encode(request.getNewPassword()));
        token.markUsed();
    }

    @Transactional(readOnly = true)
    public List<MailOutboxResponse> demoInbox(String recipient) {
        if (!mailProperties.isLocalMode()) {
            throw new BusinessException("Demo inbox is only available when aitestpro.mail.mode=local.");
        }
        return appMailService.recentInbox(recipient).stream().map(MailOutboxResponse::from).toList();
    }

    private AuthResponse issueSession(User user) {
        String token = UUID.randomUUID().toString().replace("-", "");
        Instant expiresAt = Instant.now().plus(SESSION_DAYS, ChronoUnit.DAYS);
        authSessionRepository.save(new AuthSession(user, token, expiresAt));
        return new AuthResponse(
                token,
                expiresAt,
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getFullName(),
                user.getRole()
        );
    }

    private static String sha256(String value) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hashed = digest.digest(value.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hashed);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException("SHA-256 not available", ex);
        }
    }
}
