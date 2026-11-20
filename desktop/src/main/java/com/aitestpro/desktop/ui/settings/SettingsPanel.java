package com.aitestpro.desktop.ui.settings;

import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.BackendStatus;
import com.aitestpro.desktop.api.HealthCheckResult;
import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

/**
 * Settings screen — connection and preference controls (demo persistence in-memory).
 * Secrets are not written into the project source tree.
 */
public class SettingsPanel extends JPanel {

    private final JTextField backendUrlField;
    private final JComboBox<String> aiProviderCombo;
    private final JPasswordField aiApiKeyField;
    private final JTextField dbHostField;
    private final JTextField dbNameField;
    private final JTextField dbUserField;
    private final JPasswordField dbPasswordField;
    private final JCheckBox keepWindowOnTopBox;
    private final JTextArea statusArea;
    private final JLabel statusLabel;
    private final JButton testBackendButton;
    private final JButton saveButton;

    public SettingsPanel() {
        setLayout(new BorderLayout());
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        statusLabel = new JLabel("Settings are local demo values for now");
        add(buildHeader(), BorderLayout.NORTH);

        backendUrlField = new JTextField("http://localhost:8080");
        aiProviderCombo = new JComboBox<>(new String[]{"OpenAI", "Gemini"});
        aiApiKeyField = new JPasswordField();
        dbHostField = new JTextField("localhost:3306");
        dbNameField = new JTextField("ai_testpro");
        dbUserField = new JTextField("root");
        dbPasswordField = new JPasswordField();
        keepWindowOnTopBox = new JCheckBox("Keep AI TestPro window always on top while designing", true);

        statusArea = new JTextArea(8, 50);
        statusArea.setEditable(false);
        statusArea.setLineWrap(true);
        statusArea.setWrapStyleWord(true);
        statusArea.setText("Use Test Backend Connection to verify Spring Boot health.\n"
                + "API keys/passwords entered here are not committed to git.");

        testBackendButton = new JButton("Test Backend Connection");
        saveButton = new JButton("Save Settings (demo)");
        saveButton.setBackground(AppColors.ACCENT);
        saveButton.setForeground(Color.WHITE);
        saveButton.setFocusPainted(false);

        testBackendButton.addActionListener(e -> testBackend());
        saveButton.addActionListener(e -> saveDemoSettings());

        add(buildBody(), BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Settings");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 28f));
        title.setForeground(AppColors.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Backend, database, and AI provider configuration  ·  DEMO STORAGE");
        subtitle.setFont(subtitle.getFont().deriveFont(14f));
        subtitle.setForeground(AppColors.TEXT_SECONDARY);
        subtitle.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));

        titles.add(title);
        titles.add(subtitle);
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
        row = addSection(fields, gbc, row, "Backend API");
        row = addField(fields, gbc, row, "Backend URL", backendUrlField);
        row = addSection(fields, gbc, row, "AI Provider");
        row = addField(fields, gbc, row, "Provider", aiProviderCombo);
        row = addField(fields, gbc, row, "API key (not saved to project files)", aiApiKeyField);
        row = addSection(fields, gbc, row, "MySQL");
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
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.BOTH;
        fields.add(new JScrollPane(statusArea), gbc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(testBackendButton);
        buttons.add(saveButton);

        card.add(fields, BorderLayout.CENTER);
        card.add(buttons, BorderLayout.SOUTH);
        return card;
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

    private void saveDemoSettings() {
        statusArea.setText("""
                DEMO SETTINGS SAVED IN MEMORY
                -----------------------------
                Backend URL : %s
                AI Provider : %s
                AI API key  : %s
                DB Host     : %s
                DB Name     : %s
                DB User     : %s
                DB Password : %s
                Always on top: %s

                Note: values are not written into the git project.
                Later we will store non-secret prefs safely and read secrets from env vars.
                """.formatted(
                backendUrlField.getText().trim(),
                aiProviderCombo.getSelectedItem(),
                aiApiKeyField.getPassword().length == 0 ? "(empty)" : "********",
                dbHostField.getText().trim(),
                dbNameField.getText().trim(),
                dbUserField.getText().trim(),
                dbPasswordField.getPassword().length == 0 ? "(empty)" : "********",
                keepWindowOnTopBox.isSelected()
        ));
        statusLabel.setText("Demo settings saved");
        statusLabel.setForeground(AppColors.SUCCESS);
        JOptionPane.showMessageDialog(
                this,
                "Settings saved in memory for this session (demo).\nSecrets were not written to project files.",
                "Saved",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(AppColors.TEXT_SECONDARY);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
        return label;
    }
}
