package com.aitestpro.desktop.ui.settings;

import com.aitestpro.desktop.api.ApiException;
import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.BackendStatus;
import com.aitestpro.desktop.api.HealthCheckResult;
import com.aitestpro.desktop.session.UserSession;
import com.aitestpro.desktop.ui.components.NestedScrollFix;
import com.aitestpro.desktop.ui.theme.AppColors;
import com.aitestpro.desktop.ui.theme.ThemeManager;
import com.aitestpro.desktop.ui.theme.ThemeMode;
import com.fasterxml.jackson.databind.JsonNode;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Profile, theme, default browser, change password, and connection checks.
 * Theme + browser also persist to MySQL via /api/preferences when signed in.
 */
public class SettingsPanel extends JPanel {

    private final BackendApiClient apiClient;
    private final Runnable onSignOut;

    private final JTextField backendUrlField;
    private final JComboBox<String> aiProviderCombo;
    private final JPasswordField aiApiKeyField;
    private final JTextField dbHostField;
    private final JTextField dbNameField;
    private final JTextField dbUserField;
    private final JPasswordField dbPasswordField;
    private final JCheckBox keepWindowOnTopBox;
    private final JComboBox<String> browserCombo;
    private final JTextArea statusArea;
    private final JLabel statusLabel;
    private final JLabel themeHintLabel;
    private final JLabel profileLabel;
    private final JButton testBackendButton;
    private final JButton saveButton;
    private final JButton cancelButton;
    private final JRadioButton lightThemeRadio;
    private final JRadioButton darkThemeRadio;
    private final JRadioButton systemThemeRadio;
    private boolean applyingThemeUi;
    private boolean loadingPrefs;

    public SettingsPanel(BackendApiClient apiClient, Runnable onSignOut) {
        this.apiClient = apiClient;
        this.onSignOut = onSignOut;
        setLayout(new BorderLayout());
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        statusLabel = new JLabel("Profile & preferences");
        themeHintLabel = new JLabel(" ");
        profileLabel = new JLabel(" ");
        add(buildHeader(), BorderLayout.NORTH);

        backendUrlField = new JTextField("http://localhost:8080");
        aiProviderCombo = new JComboBox<>(new String[]{"builtin", "OpenAI", "Gemini"});
        aiApiKeyField = new JPasswordField();
        dbHostField = new JTextField("localhost:3306");
        dbNameField = new JTextField("ai_testpro");
        dbUserField = new JTextField("root");
        dbPasswordField = new JPasswordField();
        // Default off — always-on-top steals focus/cursor from other windows and
        // makes in-app controls feel unresponsive when the frame overlaps the IDE.
        keepWindowOnTopBox = new JCheckBox("Keep AI TestPro window always on top while designing", false);
        keepWindowOnTopBox.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        keepWindowOnTopBox.addActionListener(e -> applyAlwaysOnTop(keepWindowOnTopBox.isSelected()));
        browserCombo = new JComboBox<>(new String[]{"Chrome", "Edge", "Firefox", "Safari", "System default"});

        lightThemeRadio = new JRadioButton(ThemeMode.LIGHT.getLabel());
        darkThemeRadio = new JRadioButton(ThemeMode.DARK.getLabel());
        systemThemeRadio = new JRadioButton(ThemeMode.SYSTEM.getLabel());
        lightThemeRadio.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        darkThemeRadio.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        systemThemeRadio.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        ButtonGroup themeGroup = new ButtonGroup();
        themeGroup.add(lightThemeRadio);
        themeGroup.add(darkThemeRadio);
        themeGroup.add(systemThemeRadio);
        selectThemeRadio(ThemeManager.getMode());

        lightThemeRadio.addActionListener(e -> onThemeSelected(ThemeMode.LIGHT));
        darkThemeRadio.addActionListener(e -> onThemeSelected(ThemeMode.DARK));
        systemThemeRadio.addActionListener(e -> onThemeSelected(ThemeMode.SYSTEM));
        browserCombo.addActionListener(e -> {
            if (!loadingPrefs) {
                persistPreferences();
            }
        });

        statusArea = new JTextArea(5, 50);
        statusArea.setEditable(false);
        statusArea.setFocusable(false);
        statusArea.setLineWrap(true);
        statusArea.setWrapStyleWord(true);
        statusArea.setText("Theme and default browser save to your account when signed in.\n");

        testBackendButton = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("Test Backend Connection");
        saveButton = com.aitestpro.desktop.ui.components.UiKit.primaryButton("Save Preferences");
        cancelButton = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("Cancel");
        handCursor(testBackendButton);
        handCursor(saveButton);
        handCursor(cancelButton);

        testBackendButton.addActionListener(e -> testBackend());
        saveButton.addActionListener(e -> persistPreferences());
        cancelButton.addActionListener(e -> {
            loadServerPreferences();
            selectThemeRadio(ThemeManager.getMode());
            statusLabel.setText("Changes discarded");
            statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        });

        ThemeManager.addListener(mode -> {
            applyingThemeUi = true;
            try {
                selectThemeRadio(mode);
                setBackground(AppColors.CONTENT_BG);
                updateThemeHint(mode);
                statusLabel.setText("Theme: " + mode.getLabel());
                statusLabel.setForeground(AppColors.TEXT_SECONDARY);
                saveButton.setBackground(AppColors.ACCENT);
                saveButton.setForeground(Color.WHITE);
                repaint();
            } finally {
                applyingThemeUi = false;
            }
        });
        updateThemeHint(ThemeManager.getMode());
        refreshProfileLabel();
        loadServerPreferences();

        JScrollPane pageScroll = new JScrollPane(buildBody());
        pageScroll.setBorder(BorderFactory.createEmptyBorder());
        pageScroll.setWheelScrollingEnabled(true);
        pageScroll.getViewport().setScrollMode(javax.swing.JViewport.SIMPLE_SCROLL_MODE);
        pageScroll.getVerticalScrollBar().setUnitIncrement(28);
        NestedScrollFix.install(pageScroll);
        add(pageScroll, BorderLayout.CENTER);

        // Match main frame: never start with always-on-top stealing the cursor.
        SwingUtilities.invokeLater(() -> applyAlwaysOnTop(false));
    }

    private static void handCursor(JButton button) {
        button.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private void applyAlwaysOnTop(boolean onTop) {
        JFrame frame = (JFrame) SwingUtilities.getWindowAncestor(this);
        if (frame != null) {
            frame.setAlwaysOnTop(onTop);
        }
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));

        JPanel titles = com.aitestpro.desktop.ui.components.UiKit.pageHeader(
                "Settings",
                "Profile · theme · browser · password");
        profileLabel.setForeground(AppColors.TEXT_SECONDARY);
        profileLabel.setBorder(BorderFactory.createEmptyBorder(4, 0, 0, 0));
        titles.add(profileLabel, BorderLayout.SOUTH);
        header.add(titles, BorderLayout.WEST);

        statusLabel.setFont(statusLabel.getFont().deriveFont(Font.BOLD, 13f));
        statusLabel.setForeground(AppColors.TEXT_SECONDARY);
        header.add(statusLabel, BorderLayout.EAST);
        return header;
    }

    private JPanel buildBody() {
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(AppColors.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.insets = new Insets(0, 0, 8, 0);

        int row = 0;
        row = addSection(fields, gbc, row, "Account");
        gbc.gridy = row++;
        JPanel accountRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        accountRow.setOpaque(false);
        JButton changePassword = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("Change Password");
        JButton signOut = com.aitestpro.desktop.ui.components.UiKit.secondaryButton("Sign Out");
        handCursor(changePassword);
        handCursor(signOut);
        changePassword.addActionListener(e -> changePasswordDialog());
        signOut.addActionListener(e -> {
            if (onSignOut != null) {
                onSignOut.run();
            }
        });
        accountRow.add(changePassword);
        accountRow.add(signOut);
        fields.add(accountRow, gbc);

        row = addSection(fields, gbc, row, "Appearance & Personalization");
        gbc.gridy = row++;
        fields.add(label("Theme"), gbc);
        gbc.gridy = row++;
        JPanel themeRow = new JPanel(new FlowLayout(FlowLayout.LEFT, 16, 0));
        themeRow.setOpaque(false);
        themeRow.add(lightThemeRadio);
        themeRow.add(darkThemeRadio);
        themeRow.add(systemThemeRadio);
        fields.add(themeRow, gbc);
        gbc.gridy = row++;
        themeHintLabel.setForeground(AppColors.TEXT_SECONDARY);
        fields.add(themeHintLabel, gbc);
        row = addField(fields, gbc, row, "Default Browser (for bug environment notes)", browserCombo);

        row = addSection(fields, gbc, row, "Backend API");
        row = addField(fields, gbc, row, "Backend URL", backendUrlField);
        row = addSection(fields, gbc, row, "AI Provider (key stays on the server)");
        row = addField(fields, gbc, row, "Provider (desktop display only)", aiProviderCombo);
        row = addField(fields, gbc, row, "Local note only — do not put keys in Git", aiApiKeyField);
        row = addSection(fields, gbc, row, "MySQL (Workbench uses the same schema)");
        row = addField(fields, gbc, row, "Host", dbHostField);
        row = addField(fields, gbc, row, "Database", dbNameField);
        row = addField(fields, gbc, row, "Username", dbUserField);
        row = addField(fields, gbc, row, "Password (local only)", dbPasswordField);
        row = addSection(fields, gbc, row, "Desktop");
        gbc.gridy = row++;
        fields.add(keepWindowOnTopBox, gbc);
        gbc.gridy = row++;
        fields.add(label("Status / diagnostics"), gbc);
        gbc.gridy = row;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        // Fixed height — a weighty nested scroll used to expand over the page and
        // eat mouse-wheel / click targeting for the controls above.
        JScrollPane statusScroll = new JScrollPane(statusArea);
        statusScroll.setPreferredSize(new Dimension(100, 120));
        statusScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 140));
        statusScroll.setWheelScrollingEnabled(true);
        fields.add(statusScroll, gbc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(testBackendButton);
        buttons.add(cancelButton);
        buttons.add(saveButton);

        card.add(fields, BorderLayout.CENTER);
        card.add(buttons, BorderLayout.SOUTH);
        return card;
    }

    private void refreshProfileLabel() {
        if (UserSession.isSignedIn()) {
            profileLabel.setText("Signed in as " + UserSession.getFullName()
                    + " (" + UserSession.getUsername() + ")");
        } else {
            profileLabel.setText("Not signed in");
        }
    }

    private void loadServerPreferences() {
        if (!UserSession.isSignedIn()) {
            return;
        }
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.getPreferences();
            }

            @Override
            protected void done() {
                try {
                    JsonNode prefs = get();
                    loadingPrefs = true;
                    String theme = prefs.path("theme").asText("SYSTEM");
                    ThemeMode mode = switch (theme) {
                        case "LIGHT" -> ThemeMode.LIGHT;
                        case "DARK" -> ThemeMode.DARK;
                        default -> ThemeMode.SYSTEM;
                    };
                    ThemeManager.setMode(mode);
                    selectThemeRadio(mode);
                    String browser = prefs.path("defaultBrowser").asText("");
                    if (!browser.isBlank()) {
                        browserCombo.setSelectedItem(browser);
                    }
                    statusArea.append("Loaded preferences from MySQL.\n");
                } catch (Exception ex) {
                    statusArea.append("Could not load preferences: " + ex.getMessage() + "\n");
                } finally {
                    loadingPrefs = false;
                }
            }
        };
        worker.execute();
    }

    private void persistPreferences() {
        ThemeMode mode = ThemeManager.getMode();
        String theme = switch (mode) {
            case LIGHT -> "LIGHT";
            case DARK -> "DARK";
            default -> "SYSTEM";
        };
        String browser = String.valueOf(browserCombo.getSelectedItem());
        if (!UserSession.isSignedIn()) {
            statusArea.append("Theme saved locally. Sign in to store browser preference on the server.\n");
            return;
        }
        SwingWorker<JsonNode, Void> worker = new SwingWorker<>() {
            @Override
            protected JsonNode doInBackground() throws Exception {
                return apiClient.updatePreferences(theme, browser);
            }

            @Override
            protected void done() {
                try {
                    get();
                    statusLabel.setText("Preferences saved");
                    statusLabel.setForeground(AppColors.SUCCESS);
                    statusArea.append("Saved theme=" + theme + ", browser=" + browser + " to user_preferences.\n");
                } catch (Exception ex) {
                    statusLabel.setText("Save failed");
                    statusLabel.setForeground(AppColors.DANGER);
                    statusArea.append("Save failed: " + root(ex) + "\n");
                }
            }
        };
        worker.execute();
    }

    private void changePasswordDialog() {
        JPasswordField current = new JPasswordField();
        JPasswordField next = new JPasswordField();
        JPasswordField confirm = new JPasswordField();
        JPanel form = new JPanel(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.insets = new Insets(4, 0, 4, 0);
        int row = 0;
        gbc.gridy = row++;
        form.add(new JLabel("Current password"), gbc);
        gbc.gridy = row++;
        form.add(current, gbc);
        gbc.gridy = row++;
        form.add(new JLabel("New password (min 8)"), gbc);
        gbc.gridy = row++;
        form.add(next, gbc);
        gbc.gridy = row++;
        form.add(new JLabel("Confirm new password"), gbc);
        gbc.gridy = row;
        form.add(confirm, gbc);

        int ok = JOptionPane.showConfirmDialog(this, form, "Change Password",
                JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        String n1 = new String(next.getPassword());
        String n2 = new String(confirm.getPassword());
        if (!n1.equals(n2)) {
            JOptionPane.showMessageDialog(this, "New passwords do not match.", "Change Password",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        SwingWorker<Void, Void> worker = new SwingWorker<>() {
            @Override
            protected Void doInBackground() throws Exception {
                apiClient.changePassword(new String(current.getPassword()), n1);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    JOptionPane.showMessageDialog(SettingsPanel.this,
                            "Password updated. Use it next time you sign in.",
                            "Change Password", JOptionPane.INFORMATION_MESSAGE);
                } catch (Exception ex) {
                    JOptionPane.showMessageDialog(SettingsPanel.this, root(ex),
                            "Change Password", JOptionPane.ERROR_MESSAGE);
                }
            }
        };
        worker.execute();
    }

    private void onThemeSelected(ThemeMode mode) {
        if (applyingThemeUi) {
            return;
        }
        ThemeManager.setMode(mode);
        statusArea.append("Applied theme: " + mode.getLabel()
                + (ThemeManager.isDark() ? " (dark effective)\n" : " (light effective)\n"));
        statusLabel.setText("Theme applied · " + mode.getLabel());
        statusLabel.setForeground(AppColors.SUCCESS);
        persistPreferences();
    }

    private void selectThemeRadio(ThemeMode mode) {
        switch (mode) {
            case DARK -> darkThemeRadio.setSelected(true);
            case SYSTEM -> systemThemeRadio.setSelected(true);
            default -> lightThemeRadio.setSelected(true);
        }
    }

    private void updateThemeHint(ThemeMode mode) {
        if (mode == ThemeMode.SYSTEM) {
            themeHintLabel.setText("System Default → currently using "
                    + (ThemeManager.isDark() ? "Dark" : "Light")
                    + " (OS detection with Light fallback).");
        } else {
            themeHintLabel.setText("Saved preference: " + mode.getLabel() + " · applies to all open windows.");
        }
        themeHintLabel.setForeground(AppColors.TEXT_SECONDARY);
    }

    private int addSection(JPanel fields, GridBagConstraints gbc, int row, String title) {
        JLabel section = new JLabel(title);
        section.setFont(section.getFont().deriveFont(Font.BOLD, 14f));
        section.setForeground(AppColors.TEXT_PRIMARY);
        section.setBorder(BorderFactory.createEmptyBorder(8, 0, 0, 0));
        gbc.gridy = row++;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        fields.add(section, gbc);
        return row;
    }

    private int addField(JPanel fields, GridBagConstraints gbc, int row, String name, java.awt.Component component) {
        gbc.gridy = row++;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        fields.add(label(name), gbc);
        gbc.gridy = row++;
        fields.add(component, gbc);
        return row;
    }

    private void testBackend() {
        String url = backendUrlField.getText().trim();
        if (url.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Backend URL is required.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        testBackendButton.setEnabled(false);
        statusLabel.setText("Testing backend...");
        statusLabel.setForeground(AppColors.WARNING);
        statusArea.setText("Calling " + url + "/api/health ...\n");

        SwingWorker<HealthCheckResult, Void> worker = new SwingWorker<>() {
            @Override
            protected HealthCheckResult doInBackground() {
                return new BackendApiClient(url).checkHealth();
            }

            @Override
            protected void done() {
                try {
                    HealthCheckResult result = get();
                    statusArea.append(result.getMessage() + "\n");
                    if (result.getRawBody() != null) {
                        statusArea.append(result.getRawBody() + "\n");
                    }
                    if (result.getStatus() == BackendStatus.UP) {
                        statusLabel.setText("Backend UP");
                        statusLabel.setForeground(AppColors.SUCCESS);
                    } else {
                        statusLabel.setText("Backend not healthy");
                        statusLabel.setForeground(AppColors.DANGER);
                    }
                } catch (Exception ex) {
                    statusLabel.setText("Connection test failed");
                    statusLabel.setForeground(AppColors.DANGER);
                    statusArea.append("Error: " + ex.getMessage() + "\n");
                } finally {
                    testBackendButton.setEnabled(true);
                }
            }
        };
        worker.execute();
    }

    private static String root(Throwable ex) {
        Throwable t = ex;
        while (t.getCause() != null) {
            t = t.getCause();
        }
        if (t instanceof ApiException api) {
            return api.getMessage();
        }
        return t.getMessage() == null ? t.toString() : t.getMessage();
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(AppColors.TEXT_SECONDARY);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
        return label;
    }
}
