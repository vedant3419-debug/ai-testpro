package com.aitestpro.desktop.ui.auth;

import com.aitestpro.desktop.api.ApiException;
import com.aitestpro.desktop.api.AuthSessionDto;
import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.HealthCheckResult;
import com.aitestpro.desktop.api.LoginChallengeDto;
import com.aitestpro.desktop.session.UserSession;
import com.aitestpro.desktop.ui.MainFrame;
import com.aitestpro.desktop.ui.components.UiKit;
import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.Timer;
import javax.swing.WindowConstants;
import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.util.function.Consumer;

/**
 * Tester / Developer portals with Continue with Email or Mobile OTP verification.
 */
public class LoginFrame extends JFrame {

    public static final String ROLE_TESTER = "QA_TESTER";
    public static final String ROLE_DEVELOPER = "DEVELOPER";
    public static final String ROLE_ADMIN = "ADMIN";

    private static final String CARD_PORTAL = "portal";
    private static final String CARD_METHOD = "method";
    private static final String CARD_LOGIN_EMAIL = "loginEmail";
    private static final String CARD_LOGIN_MOBILE = "loginMobile";
    private static final String CARD_SIGNUP = "signup";
    private static final String CARD_OTP = "otp";
    private static final String CARD_FORGOT = "forgot";
    private static final String CARD_RESET = "reset";

    private static final String[] COUNTRY_DIALS = {
            "India +91",
            "Germany +49",
            "United States +1",
            "United Kingdom +44",
            "United Arab Emirates +971",
            "Saudi Arabia +966",
            "Singapore +65",
            "Australia +61",
            "Canada +1",
            "France +33",
            "Japan +81",
            "South Korea +82",
            "Brazil +55",
            "South Africa +27",
            "Nigeria +234",
            "Pakistan +92",
            "Bangladesh +880",
            "Nepal +977",
            "Sri Lanka +94"
    };

    private final BackendApiClient apiClient;
    private final CardLayout cards = new CardLayout();
    private final JPanel cardHost = new JPanel(cards);
    private final JLabel statusLabel = new JLabel(" ");
    private final JLabel subtitle = new JLabel("Choose how you use AI TestPro");

    private final JTextField emailLoginField = new JTextField(22);
    private final JPasswordField emailPasswordField = new JPasswordField(22);

    private final JComboBox<String> mobileCountry = new JComboBox<>(COUNTRY_DIALS);
    private final JTextField mobileNumberField = new JTextField(22);
    private final JPasswordField mobilePasswordField = new JPasswordField(22);

    private final JTextField signupUsername = new JTextField(22);
    private final JTextField signupEmail = new JTextField(22);
    private final JTextField signupFullName = new JTextField(22);
    private final JPasswordField signupPassword = new JPasswordField(22);
    private final JComboBox<String> signupCountry = new JComboBox<>(COUNTRY_DIALS);
    private final JTextField signupPhone = new JTextField(22);
    private final JComboBox<String> signupVerifyVia = new JComboBox<>(new String[]{
            "Verify with Email OTP",
            "Verify with Mobile SMS OTP"
    });

    private final JLabel otpHintLabel = new JLabel(" ");
    private final JLabel otpDestinationLabel = new JLabel(" ");
    private final JLabel otpCountdownLabel = new JLabel(" ");
    private final JTextField otpCodeField = new JTextField(22);
    private final JButton otpResendBtn = linkButton("Resend OTP");
    private final JButton otpVerifyBtn = UiKit.primaryButton("Verify OTP");

    private final JTextField forgotEmail = new JTextField(22);
    private final JTextField resetToken = new JTextField(22);
    private final JPasswordField resetPassword = new JPasswordField(22);

    private final JLabel methodPortalLabel = new JLabel(" ");

    private String selectedRole = ROLE_TESTER;
    private String otpChallengeId;
    private String otpChannel;
    private int resendSecondsLeft;
    private Timer resendTimer;

    public LoginFrame(BackendApiClient apiClient) {
        super("AI TestPro — Sign In");
        this.apiClient = apiClient;
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
        setMinimumSize(new Dimension(1020, 680));
        setLocationRelativeTo(null);

        JPanel left = buildLeftPanel();
        JPanel right = new JPanel(new BorderLayout());
        right.setBackground(AppColors.CARD_BG);
        right.setBorder(BorderFactory.createEmptyBorder(48, 48, 40, 48));

        subtitle.setFont(subtitle.getFont().deriveFont(Font.PLAIN, 14f));
        subtitle.setForeground(AppColors.TEXT_SECONDARY);
        subtitle.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));

        cardHost.setOpaque(false);
        cardHost.add(buildPortalCard(), CARD_PORTAL);
        cardHost.add(buildMethodCard(), CARD_METHOD);
        cardHost.add(buildEmailLoginCard(), CARD_LOGIN_EMAIL);
        cardHost.add(buildMobileLoginCard(), CARD_LOGIN_MOBILE);
        cardHost.add(buildSignupCard(), CARD_SIGNUP);
        cardHost.add(buildOtpCard(), CARD_OTP);
        cardHost.add(buildForgotCard(), CARD_FORGOT);
        cardHost.add(buildResetCard(), CARD_RESET);

        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        statusLabel.setBorder(BorderFactory.createEmptyBorder(16, 0, 0, 0));

        JPanel rightInner = new JPanel(new BorderLayout());
        rightInner.setOpaque(false);
        rightInner.setMaximumSize(new Dimension(580, Integer.MAX_VALUE));
        rightInner.add(subtitle, BorderLayout.NORTH);
        rightInner.add(cardHost, BorderLayout.CENTER);
        rightInner.add(statusLabel, BorderLayout.SOUTH);

        JPanel rightWrap = new JPanel(new GridBagLayout());
        rightWrap.setOpaque(false);
        rightWrap.add(rightInner);
        right.add(rightWrap, BorderLayout.CENTER);

        JPanel root = new JPanel(new BorderLayout());
        root.add(left, BorderLayout.WEST);
        root.add(right, BorderLayout.CENTER);
        setContentPane(root);

        cards.show(cardHost, CARD_PORTAL);
        checkHealthQuietly();
    }

    private JPanel buildLeftPanel() {
        JPanel left = new JPanel(new BorderLayout());
        left.setBackground(AppColors.SIDEBAR_BG);
        left.setPreferredSize(new Dimension(380, 680));
        left.setBorder(BorderFactory.createEmptyBorder(48, 40, 40, 40));

        JLabel brand = new JLabel("AI TestPro");
        brand.setFont(brand.getFont().deriveFont(Font.BOLD, 34f));
        brand.setForeground(Color.WHITE);

        JLabel hero = new JLabel("<html><div style='width:280px;line-height:1.45'>"
                + "Secure sign-in with Email OTP or Mobile SMS OTP for Testers and Developers."
                + "</div></html>");
        hero.setFont(hero.getFont().deriveFont(Font.PLAIN, 15f));
        hero.setForeground(AppColors.SIDEBAR_TEXT);
        hero.setBorder(BorderFactory.createEmptyBorder(16, 0, 28, 0));

        JPanel bullets = new JPanel();
        bullets.setOpaque(false);
        bullets.setLayout(new BoxLayout(bullets, BoxLayout.Y_AXIS));
        bullets.add(bullet("Continue with Email or Mobile"));
        bullets.add(Box.createVerticalStrut(10));
        bullets.add(bullet("6-digit OTP · expires in 5 minutes"));
        bullets.add(Box.createVerticalStrut(10));
        bullets.add(bullet("Role locked from MySQL account"));

        JPanel leftTop = new JPanel();
        leftTop.setOpaque(false);
        leftTop.setLayout(new BoxLayout(leftTop, BoxLayout.Y_AXIS));
        brand.setAlignmentX(LEFT_ALIGNMENT);
        hero.setAlignmentX(LEFT_ALIGNMENT);
        bullets.setAlignmentX(LEFT_ALIGNMENT);
        leftTop.add(brand);
        leftTop.add(hero);
        leftTop.add(bullets);

        JLabel leftFoot = new JLabel("OTP Auth · Navy professional UI");
        leftFoot.setForeground(AppColors.SIDEBAR_MUTED);
        leftFoot.setFont(leftFoot.getFont().deriveFont(Font.PLAIN, 12f));

        left.add(leftTop, BorderLayout.NORTH);
        left.add(leftFoot, BorderLayout.SOUTH);
        return left;
    }

    private static JLabel bullet(String text) {
        JLabel label = new JLabel("▸  " + text);
        label.setForeground(AppColors.SIDEBAR_TEXT);
        label.setFont(label.getFont().deriveFont(Font.PLAIN, 13.5f));
        label.setAlignmentX(LEFT_ALIGNMENT);
        return label;
    }

    private JPanel buildPortalCard() {
        JPanel card = formCard("Sign in as");
        JPanel choices = new JPanel(new GridLayout(3, 1, 0, 10));
        choices.setOpaque(false);
        choices.add(portalButton("Tester", "Test the app, write cases, report and close bugs", ROLE_TESTER));
        choices.add(portalButton("Developer", "Build the app, edit requirements, view cases", ROLE_DEVELOPER));
        choices.add(portalButton("Administrator", "Remove user accounts and active logins", ROLE_ADMIN));
        card.add(choices, BorderLayout.CENTER);
        JLabel hint = new JLabel("<html>Your account role is fixed in MySQL and cannot be changed at login.</html>");
        hint.setForeground(AppColors.TEXT_SECONDARY);
        hint.setBorder(BorderFactory.createEmptyBorder(18, 0, 0, 0));
        card.add(hint, BorderLayout.SOUTH);
        return card;
    }

    private JPanel portalButton(String title, String description, String role) {
        JPanel wrap = new JPanel();
        wrap.setLayout(new BoxLayout(wrap, BoxLayout.Y_AXIS));
        wrap.setOpaque(true);
        wrap.setBackground(AppColors.CONTENT_BG);
        wrap.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createCompoundBorder(
                        BorderFactory.createMatteBorder(0, 4, 0, 0, AppColors.ACCENT),
                        BorderFactory.createLineBorder(AppColors.CARD_BORDER)
                ),
                BorderFactory.createEmptyBorder(20, 16, 18, 16)
        ));
        JLabel name = new JLabel(title);
        name.setFont(name.getFont().deriveFont(Font.BOLD, 18f));
        name.setForeground(AppColors.TEXT_PRIMARY);
        name.setAlignmentX(LEFT_ALIGNMENT);
        JLabel desc = new JLabel("<html><body style='width:160px'>" + description + "</body></html>");
        desc.setForeground(AppColors.TEXT_SECONDARY);
        desc.setAlignmentX(LEFT_ALIGNMENT);
        desc.setBorder(BorderFactory.createEmptyBorder(10, 0, 14, 0));
        JButton go = UiKit.primaryButton("Continue as " + title);
        go.setAlignmentX(LEFT_ALIGNMENT);
        go.addActionListener(e -> openMethod(role));
        wrap.add(name);
        wrap.add(desc);
        wrap.add(go);
        wrap.setMinimumSize(new Dimension(200, 180));
        return wrap;
    }

    private static String portalName(String role) {
        if (ROLE_DEVELOPER.equals(role)) {
            return "Developer";
        }
        if (ROLE_ADMIN.equals(role)) {
            return "Administrator";
        }
        return "Tester";
    }

    private void openMethod(String role) {
        selectedRole = role;
        String label = portalName(role);
        methodPortalLabel.setText("Portal: " + label + " (role locked)");
        subtitle.setText(label + " — choose verification method");
        cards.show(cardHost, CARD_METHOD);
    }

    private JPanel buildMethodCard() {
        JPanel card = formCard("How do you want to verify?");
        JPanel fields = fieldsPanel();
        int row = 0;
        methodPortalLabel.setForeground(AppColors.ACCENT);
        methodPortalLabel.setFont(methodPortalLabel.getFont().deriveFont(Font.BOLD, 13f));
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = row++;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.insets = new Insets(0, 0, 14, 0);
        fields.add(methodPortalLabel, gbc);

        JLabel hint = new JLabel("<html>Pick <b>one</b> method per login — Email OTP or Mobile SMS OTP.</html>");
        hint.setForeground(AppColors.TEXT_SECONDARY);
        gbc.gridy = row++;
        fields.add(hint, gbc);

        JButton emailBtn = UiKit.primaryButton("Continue with Email");
        emailBtn.addActionListener(e -> {
            subtitle.setText("Continue with Email");
            cards.show(cardHost, CARD_LOGIN_EMAIL);
        });
        JButton mobileBtn = UiKit.secondaryButton("Continue with Mobile Number");
        mobileBtn.addActionListener(e -> {
            subtitle.setText("Continue with Mobile Number");
            cards.show(cardHost, CARD_LOGIN_MOBILE);
        });
        JPanel btns = new JPanel(new GridLayout(2, 1, 0, 10));
        btns.setOpaque(false);
        btns.add(emailBtn);
        btns.add(mobileBtn);
        gbc.gridy = row++;
        gbc.insets = new Insets(12, 0, 0, 0);
        fields.add(btns, gbc);

        JButton signup = linkButton("Create account");
        signup.addActionListener(e -> {
            subtitle.setText("Create account");
            cards.show(cardHost, CARD_SIGNUP);
        });
        JButton back = linkButton("Change role");
        back.addActionListener(e -> {
            subtitle.setText("Choose how you use AI TestPro");
            cards.show(cardHost, CARD_PORTAL);
        });
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(signup);
        actions.add(back);

        card.add(fields, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildEmailLoginCard() {
        JPanel card = formCard("Continue with Email");
        JPanel fields = fieldsPanel();
        int row = 0;
        row = addField(fields, row, "Email or username", emailLoginField);
        row = addField(fields, row, "Password", emailPasswordField);

        JButton send = UiKit.primaryButton("Send Email OTP");
        send.addActionListener(e -> doLogin("EMAIL"));
        JButton forgot = linkButton("Forgot Password");
        forgot.addActionListener(e -> cards.show(cardHost, CARD_FORGOT));
        JButton back = linkButton("Back");
        back.addActionListener(e -> cards.show(cardHost, CARD_METHOD));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(send);
        actions.add(forgot);
        actions.add(back);
        card.add(fields, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildMobileLoginCard() {
        JPanel card = formCard("Continue with Mobile Number");
        JPanel fields = fieldsPanel();
        int row = 0;
        JPanel phoneRow = new JPanel(new BorderLayout(8, 0));
        phoneRow.setOpaque(false);
        mobileCountry.setPreferredSize(new Dimension(160, 28));
        phoneRow.add(mobileCountry, BorderLayout.WEST);
        phoneRow.add(mobileNumberField, BorderLayout.CENTER);
        row = addField(fields, row, "Mobile (India +91, Germany +49, …)", phoneRow);
        row = addField(fields, row, "Password", mobilePasswordField);

        JButton send = UiKit.primaryButton("Send SMS OTP");
        send.addActionListener(e -> doLogin("SMS"));
        JButton back = linkButton("Back");
        back.addActionListener(e -> cards.show(cardHost, CARD_METHOD));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(send);
        actions.add(back);
        card.add(fields, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildSignupCard() {
        JPanel card = formCard("Create your account");
        JPanel fields = fieldsPanel();
        int row = 0;
        row = addField(fields, row, "Full name", signupFullName);
        row = addField(fields, row, "Username", signupUsername);
        row = addField(fields, row, "Email", signupEmail);
        row = addField(fields, row, "Password (min 8 characters)", signupPassword);
        JPanel phoneRow = new JPanel(new BorderLayout(8, 0));
        phoneRow.setOpaque(false);
        signupCountry.setPreferredSize(new Dimension(160, 28));
        phoneRow.add(signupCountry, BorderLayout.WEST);
        phoneRow.add(signupPhone, BorderLayout.CENTER);
        row = addField(fields, row, "Mobile number", phoneRow);
        row = addField(fields, row, "Verify account via", signupVerifyVia);

        JButton create = UiKit.primaryButton("Create & Send OTP");
        create.addActionListener(e -> doSignup());
        JButton back = linkButton("Back");
        back.addActionListener(e -> cards.show(cardHost, CARD_METHOD));

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(create);
        actions.add(back);
        card.add(fields, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildOtpCard() {
        JPanel card = formCard("OTP verification");
        JPanel fields = fieldsPanel();
        int row = 0;

        otpHintLabel.setForeground(AppColors.TEXT_SECONDARY);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = row++;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.insets = new Insets(0, 0, 10, 0);
        fields.add(otpHintLabel, gbc);

        otpDestinationLabel.setForeground(AppColors.ACCENT);
        otpDestinationLabel.setFont(otpDestinationLabel.getFont().deriveFont(Font.BOLD, 13f));
        gbc.gridy = row++;
        fields.add(otpDestinationLabel, gbc);

        otpCountdownLabel.setForeground(AppColors.TEXT_SECONDARY);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 14, 0);
        fields.add(otpCountdownLabel, gbc);

        row = addField(fields, row, "6-digit verification code", otpCodeField);

        otpVerifyBtn.addActionListener(e -> doVerifyOtp());
        otpResendBtn.addActionListener(e -> doResendOtp());
        JButton cancel = linkButton("Cancel");
        cancel.addActionListener(e -> {
            stopResendTimer();
            otpChallengeId = null;
            cards.show(cardHost, CARD_METHOD);
            subtitle.setText((ROLE_DEVELOPER.equals(selectedRole) ? "Developer" : "Tester")
                    + " — choose verification method");
        });
        JButton back = linkButton("Back");
        back.addActionListener(e -> {
            stopResendTimer();
            cards.show(cardHost, "EMAIL".equals(otpChannel) ? CARD_LOGIN_EMAIL : CARD_LOGIN_MOBILE);
        });

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(otpVerifyBtn);
        actions.add(otpResendBtn);
        actions.add(back);
        actions.add(cancel);

        card.add(fields, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildForgotCard() {
        JPanel card = formCard("Forgot password");
        JPanel fields = fieldsPanel();
        int row = 0;
        row = addField(fields, row, "Account email", forgotEmail);
        JButton send = UiKit.primaryButton("Send Reset Token");
        send.addActionListener(e -> doForgot());
        JButton toReset = linkButton("I have a token");
        toReset.addActionListener(e -> cards.show(cardHost, CARD_RESET));
        JButton back = linkButton("Back");
        back.addActionListener(e -> cards.show(cardHost, CARD_LOGIN_EMAIL));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(send);
        actions.add(toReset);
        actions.add(back);
        card.add(fields, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private JPanel buildResetCard() {
        JPanel card = formCard("Reset password");
        JPanel fields = fieldsPanel();
        int row = 0;
        row = addField(fields, row, "One-time reset token", resetToken);
        row = addField(fields, row, "New password", resetPassword);
        JButton save = UiKit.primaryButton("Update Password");
        save.addActionListener(e -> doReset());
        JButton back = linkButton("Back");
        back.addActionListener(e -> cards.show(cardHost, CARD_LOGIN_EMAIL));
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(save);
        actions.add(back);
        card.add(fields, BorderLayout.CENTER);
        card.add(actions, BorderLayout.SOUTH);
        return card;
    }

    private void doLogin(String channel) {
        final String key;
        final String password;
        if ("SMS".equals(channel)) {
            String dial = extractDialCode((String) mobileCountry.getSelectedItem());
            String national = mobileNumberField.getText().trim();
            if (dial == null || national.isBlank()) {
                JOptionPane.showMessageDialog(this, "Enter country code and mobile number.", "Mobile Login",
                        JOptionPane.WARNING_MESSAGE);
                return;
            }
            key = "+" + dial + national.replaceFirst("^0+", "");
            password = new String(mobilePasswordField.getPassword());
        } else {
            key = emailLoginField.getText().trim();
            password = new String(emailPasswordField.getPassword());
        }
        if (key.isBlank() || password.isBlank()) {
            JOptionPane.showMessageDialog(this, "Enter your credentials and password.", "Sign In",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        String role = selectedRole;
        setBusy(true, "Sending OTP…");
        SwingWorker<LoginChallengeDto, Void> worker = new SwingWorker<>() {
            @Override
            protected LoginChallengeDto doInBackground() throws Exception {
                return apiClient.login(key, password, role, channel);
            }

            @Override
            protected void done() {
                try {
                    openOtpStep(get());
                } catch (Exception ex) {
                    showError("Sign In", ex);
                } finally {
                    setBusy(false, " ");
                }
            }
        };
        worker.execute();
    }

    private void doSignup() {
        String username = signupUsername.getText().trim();
        String email = signupEmail.getText().trim();
        String fullName = signupFullName.getText().trim();
        String password = new String(signupPassword.getPassword());
        String national = signupPhone.getText().trim();
        String dial = extractDialCode((String) signupCountry.getSelectedItem());
        boolean sms = signupVerifyVia.getSelectedIndex() == 1;
        String channel = sms ? "SMS" : "EMAIL";
        if (username.isBlank() || email.isBlank() || fullName.isBlank() || password.length() < 8) {
            JOptionPane.showMessageDialog(this, "Fill all fields. Password min 8 characters.", "Sign Up",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (national.isBlank() || dial == null) {
            JOptionPane.showMessageDialog(this, "Mobile number is required (unique per account).", "Sign Up",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        String role = selectedRole;
        setBusy(true, "Creating account & sending OTP…");
        SwingWorker<LoginChallengeDto, Void> worker = new SwingWorker<>() {
            @Override
            protected LoginChallengeDto doInBackground() throws Exception {
                return apiClient.signup(username, email, password, fullName, role, dial, national, channel);
            }

            @Override
            protected void done() {
                try {
                    openOtpStep(get());
                } catch (Exception ex) {
                    showError("Sign Up", ex);
                } finally {
                    setBusy(false, " ");
                }
            }
        };
        worker.execute();
    }

    private void openOtpStep(LoginChallengeDto challenge) {
        otpChallengeId = challenge.getChallengeId();
        otpChannel = challenge.getChannel() == null ? "EMAIL" : challenge.getChannel();
        otpCodeField.setText("");
        boolean signup = "SIGNUP".equalsIgnoreCase(challenge.getStep());
        String dest = challenge.getDestinationMasked() != null
                ? challenge.getDestinationMasked()
                : ("SMS".equals(otpChannel) ? challenge.getPhoneMasked() : challenge.getEmailMasked());
        otpHintLabel.setText("<html>"
                + (signup ? "Account created. " : "")
                + "Enter the 6-digit code sent to your "
                + ("SMS".equals(otpChannel) ? "mobile" : "email")
                + ". OTP expires in 5 minutes. Max 3 attempts.</html>");
        otpDestinationLabel.setText("Sent to " + (dest == null ? "…" : dest));
        subtitle.setText("Verify OTP");
        cards.show(cardHost, CARD_OTP);
        statusLabel.setText(challenge.getMessage() == null ? "OTP sent" : challenge.getMessage());
        statusLabel.setForeground(AppColors.SUCCESS);
        startResendCountdown(challenge.getResendAfterSeconds() > 0 ? challenge.getResendAfterSeconds() : 60);
    }

    private void startResendCountdown(int seconds) {
        stopResendTimer();
        resendSecondsLeft = seconds;
        otpResendBtn.setEnabled(false);
        otpCountdownLabel.setText("Resend available in " + resendSecondsLeft + "s");
        resendTimer = new Timer(1000, e -> {
            resendSecondsLeft--;
            if (resendSecondsLeft <= 0) {
                stopResendTimer();
                otpResendBtn.setEnabled(true);
                otpCountdownLabel.setText("You can resend the OTP now.");
            } else {
                otpCountdownLabel.setText("Resend available in " + resendSecondsLeft + "s");
            }
        });
        resendTimer.start();
    }

    private void stopResendTimer() {
        if (resendTimer != null) {
            resendTimer.stop();
            resendTimer = null;
        }
    }

    private void doVerifyOtp() {
        String code = otpCodeField.getText().trim();
        if (otpChallengeId == null || code.isBlank()) {
            JOptionPane.showMessageDialog(this, "Enter the 6-digit OTP from your email or phone.", "Verify",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        String challengeId = otpChallengeId;
        runAuth("Verifying OTP…", () -> apiClient.verifyOtp(challengeId, code), session -> {
            stopResendTimer();
            String roleLabel = portalName(session.getRole());
            JOptionPane.showMessageDialog(this,
                    "Verified. Opening " + roleLabel + " dashboard for " + session.getFullName() + ".",
                    "Access granted", JOptionPane.INFORMATION_MESSAGE);
            enterApp(session);
        });
    }

    private void doResendOtp() {
        if (otpChallengeId == null || otpChannel == null) {
            return;
        }
        String challengeId = otpChallengeId;
        String channel = otpChannel;
        setBusy(true, "Resending OTP…");
        SwingWorker<com.fasterxml.jackson.databind.JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected com.fasterxml.jackson.databind.JsonNode doInBackground() throws Exception {
                return apiClient.resendOtp(challengeId, channel);
            }

            @Override
            protected void done() {
                try {
                    var json = get();
                    otpDestinationLabel.setText("Sent to " + json.path("destinationMasked").asText(""));
                    statusLabel.setText(json.path("message").asText("OTP resent"));
                    statusLabel.setForeground(AppColors.SUCCESS);
                    int wait = json.path("resendAfterSeconds").asInt(60);
                    startResendCountdown(wait);
                } catch (Exception ex) {
                    showError("Resend OTP", ex);
                } finally {
                    setBusy(false, " ");
                }
            }
        };
        worker.execute();
    }

    private void doForgot() {
        String email = forgotEmail.getText().trim();
        if (email.isBlank()) {
            JOptionPane.showMessageDialog(this, "Enter the email on your account.", "Forgot Password",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        setBusy(true, "Sending reset token…");
        SwingWorker<com.fasterxml.jackson.databind.JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected com.fasterxml.jackson.databind.JsonNode doInBackground() throws Exception {
                return apiClient.forgotPassword(email);
            }

            @Override
            protected void done() {
                try {
                    var json = get();
                    String message = json.path("message").asText("Check your email.");
                    String demoToken = json.hasNonNull("demoResetToken") ? json.get("demoResetToken").asText() : null;
                    if (demoToken != null && !demoToken.isBlank()) {
                        resetToken.setText(demoToken);
                        cards.show(cardHost, CARD_RESET);
                    }
                    JOptionPane.showMessageDialog(LoginFrame.this, message, "Forgot Password",
                            JOptionPane.INFORMATION_MESSAGE);
                    statusLabel.setText("Reset email handled");
                    statusLabel.setForeground(AppColors.SUCCESS);
                } catch (Exception ex) {
                    showError("Forgot Password", ex);
                } finally {
                    setBusy(false, " ");
                }
            }
        };
        worker.execute();
    }

    private void doReset() {
        String token = resetToken.getText().trim();
        String password = new String(resetPassword.getPassword());
        if (token.isBlank() || password.length() < 8) {
            JOptionPane.showMessageDialog(this, "Enter the token and a new password (min 8).", "Reset",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        setBusy(true, "Updating password…");
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                apiClient.resetPassword(token, password);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(LoginFrame.this, "Password updated. Sign in again.",
                            "Reset Password", JOptionPane.INFORMATION_MESSAGE);
                    cards.show(cardHost, CARD_LOGIN_EMAIL);
                } catch (Exception ex) {
                    showError("Reset Password", ex);
                } finally {
                    setBusy(false, " ");
                }
            }
        };
        worker.execute();
    }

    private void runAuth(String busyText, AuthCall call, Consumer<AuthSessionDto> onSuccess) {
        setBusy(true, busyText);
        SwingWorker<AuthSessionDto, Void> worker = new SwingWorker<>() {
            @Override
            protected AuthSessionDto doInBackground() throws Exception {
                return call.run();
            }

            @Override
            protected void done() {
                try {
                    onSuccess.accept(get());
                } catch (Exception ex) {
                    showError("Authentication", ex);
                } finally {
                    setBusy(false, " ");
                }
            }
        };
        worker.execute();
    }

    private void enterApp(AuthSessionDto session) {
        UserSession.set(
                session.getToken(),
                session.getUserId(),
                session.getUsername(),
                session.getEmail(),
                session.getFullName(),
                session.getRole()
        );
        MainFrame main = new MainFrame(apiClient);
        main.setVisible(true);
        dispose();
    }

    private void checkHealthQuietly() {
        SwingWorker<HealthCheckResult, Void> worker = new SwingWorker<>() {
            @Override
            protected HealthCheckResult doInBackground() {
                return apiClient.checkHealth();
            }

            @Override
            protected void done() {
                try {
                    HealthCheckResult result = get();
                    if (result.getStatus() != null && "UP".equalsIgnoreCase(result.getStatus().name())) {
                        statusLabel.setText("Backend connected");
                        statusLabel.setForeground(AppColors.SUCCESS);
                    } else {
                        statusLabel.setText("Backend not reachable — start Spring Boot first");
                        statusLabel.setForeground(AppColors.DANGER);
                    }
                } catch (Exception ex) {
                    statusLabel.setText("Backend not reachable");
                    statusLabel.setForeground(AppColors.DANGER);
                }
            }
        };
        worker.execute();
    }

    private void setBusy(boolean busy, String text) {
        statusLabel.setText(text);
        statusLabel.setForeground(busy ? AppColors.WARNING : AppColors.TEXT_SECONDARY);
        otpVerifyBtn.setEnabled(!busy);
    }

    private void showError(String title, Exception ex) {
        Throwable t = ex;
        while (t.getCause() != null) {
            t = t.getCause();
        }
        String message = t instanceof ApiException api ? api.getMessage() : t.getMessage();
        statusLabel.setText("Request failed");
        statusLabel.setForeground(AppColors.DANGER);
        JOptionPane.showMessageDialog(this, message == null ? ex.toString() : message, title,
                JOptionPane.ERROR_MESSAGE);
    }

    private JPanel formCard(String title) {
        JPanel card = new JPanel(new BorderLayout(0, 18));
        card.setOpaque(false);
        JLabel label = new JLabel(title);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 18f));
        label.setForeground(AppColors.TEXT_PRIMARY);
        card.add(label, BorderLayout.NORTH);
        return card;
    }

    private JPanel fieldsPanel() {
        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        return fields;
    }

    private int addField(JPanel fields, int row, String label, java.awt.Component field) {
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.insets = new Insets(0, 0, 6, 0);
        gbc.gridy = row++;
        JLabel l = new JLabel(label);
        l.setForeground(AppColors.TEXT_SECONDARY);
        fields.add(l, gbc);
        gbc.gridy = row++;
        gbc.insets = new Insets(0, 0, 14, 0);
        fields.add(field, gbc);
        return row;
    }

    private static JButton linkButton(String text) {
        JButton button = new JButton(text);
        button.setBorderPainted(false);
        button.setContentAreaFilled(false);
        button.setForeground(AppColors.ACCENT);
        button.setCursor(java.awt.Cursor.getPredefinedCursor(java.awt.Cursor.HAND_CURSOR));
        return button;
    }

    private static String extractDialCode(String label) {
        if (label == null) {
            return null;
        }
        int plus = label.lastIndexOf('+');
        if (plus < 0) {
            return null;
        }
        StringBuilder digits = new StringBuilder();
        for (int i = plus + 1; i < label.length(); i++) {
            char c = label.charAt(i);
            if (c >= '0' && c <= '9') {
                digits.append(c);
            } else if (!Character.isWhitespace(c) && digits.length() > 0) {
                break;
            }
        }
        return digits.length() == 0 ? null : digits.toString();
    }

    @FunctionalInterface
    private interface AuthCall {
        AuthSessionDto run() throws Exception;
    }
}
