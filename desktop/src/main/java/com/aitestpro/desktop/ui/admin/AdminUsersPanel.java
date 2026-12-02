package com.aitestpro.desktop.ui.admin;

import com.aitestpro.desktop.api.ApiException;
import com.aitestpro.desktop.api.BackendApiClient;
import com.aitestpro.desktop.api.UserDto;
import com.aitestpro.desktop.session.UserSession;
import com.aitestpro.desktop.ui.components.UiKit;
import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.SwingWorker;
import javax.swing.table.DefaultTableModel;
import java.awt.BorderLayout;
import java.awt.FlowLayout;
import java.util.List;

/**
 * Administrator view: see who is signed in and delete those accounts.
 */
public class AdminUsersPanel extends JPanel {

    private final BackendApiClient apiClient;
    private final DefaultTableModel model = new DefaultTableModel(
            new Object[]{"Id", "Username", "Name", "Email", "Role", "Logged in"}, 0
    ) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final JTable table = new JTable(model);
    private final JLabel hint = new JLabel(" ");
    private final JButton refreshButton = UiKit.secondaryButton("Refresh");
    private final JButton deleteOneButton = UiKit.dangerButton("Delete selected user");
    private final JButton deleteOnlineButton = UiKit.dangerButton("Delete every logged-in user");
    private final JButton deleteTestersButton = UiKit.dangerButton("Delete every Tester");
    private final JButton deleteDevelopersButton = UiKit.dangerButton("Delete every Developer");

    public AdminUsersPanel(BackendApiClient apiClient) {
        this.apiClient = apiClient;
        setLayout(new BorderLayout(0, 12));
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));

        JLabel title = new JLabel("User logins");
        title.setFont(title.getFont().deriveFont(java.awt.Font.BOLD, 20f));
        title.setForeground(AppColors.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Deleting a Tester or Developer removes that username, email, and phone forever. You can then register a new ID.");
        subtitle.setForeground(AppColors.TEXT_SECONDARY);

        JPanel header = new JPanel(new BorderLayout(0, 4));
        header.setOpaque(false);
        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);

        table.setRowHeight(26);
        table.setSelectionMode(javax.swing.ListSelectionModel.SINGLE_SELECTION);
        table.getColumnModel().getColumn(0).setPreferredWidth(50);
        table.getColumnModel().getColumn(0).setMaxWidth(70);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        actions.setOpaque(false);
        actions.add(refreshButton);
        actions.add(deleteOneButton);
        actions.add(deleteOnlineButton);
        actions.add(deleteTestersButton);
        actions.add(deleteDevelopersButton);

        hint.setForeground(AppColors.TEXT_SECONDARY);

        add(header, BorderLayout.NORTH);
        add(new JScrollPane(table), BorderLayout.CENTER);
        JPanel south = new JPanel(new BorderLayout());
        south.setOpaque(false);
        south.add(actions, BorderLayout.NORTH);
        south.add(hint, BorderLayout.SOUTH);
        add(south, BorderLayout.SOUTH);

        refreshButton.addActionListener(e -> load());
        deleteOneButton.addActionListener(e -> deleteSelected());
        deleteOnlineButton.addActionListener(e -> deleteEveryoneOnline());
        deleteTestersButton.addActionListener(e -> deleteRole(
                "QA_TESTER",
                "Delete every Tester account forever? Those usernames and emails can be registered again as new IDs."
        ));
        deleteDevelopersButton.addActionListener(e -> deleteRole(
                "DEVELOPER",
                "Delete every Developer account forever? Those usernames and emails can be registered again as new IDs."
        ));
        load();
    }

    private void load() {
        setBusy(true, "Loading users…");
        new SwingWorker<List<UserDto>, Void>() {
            @Override
            protected List<UserDto> doInBackground() throws Exception {
                return apiClient.listUsers();
            }

            @Override
            protected void done() {
                try {
                    List<UserDto> users = get();
                    model.setRowCount(0);
                    int online = 0;
                    for (UserDto user : users) {
                        if (user.isLoggedIn()) {
                            online++;
                        }
                        model.addRow(new Object[]{
                                user.getId(),
                                user.getUsername(),
                                user.getFullName(),
                                user.getEmail(),
                                user.getRole(),
                                user.isLoggedIn() ? "Yes" : "No"
                        });
                    }
                    setBusy(false, online + " user(s) currently logged in.");
                } catch (Exception ex) {
                    setBusy(false, "Could not load users.");
                    JOptionPane.showMessageDialog(AdminUsersPanel.this, message(ex), "User logins",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void deleteSelected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a user first.", "Delete user", JOptionPane.WARNING_MESSAGE);
            return;
        }
        long id = ((Number) model.getValueAt(row, 0)).longValue();
        String username = String.valueOf(model.getValueAt(row, 1));
        if (UserSession.getUserId() != null && UserSession.getUserId() == id) {
            JOptionPane.showMessageDialog(this, "You cannot delete your own administrator login.", "Delete user",
                    JOptionPane.WARNING_MESSAGE);
            return;
        }
        int ok = JOptionPane.showConfirmDialog(
                this,
                "Delete " + username + " and their login? They will be signed out immediately.",
                "Delete user",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        setBusy(true, "Deleting " + username + "…");
        new SwingWorker<Void, Void>() {
            @Override
            protected Void doInBackground() throws Exception {
                apiClient.deleteUser(id);
                return null;
            }

            @Override
            protected void done() {
                try {
                    get();
                    load();
                } catch (Exception ex) {
                    setBusy(false, "Delete failed.");
                    JOptionPane.showMessageDialog(AdminUsersPanel.this, message(ex), "Delete user",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void deleteEveryoneOnline() {
        int ok = JOptionPane.showConfirmDialog(
                this,
                "Delete every user who is logged in right now, except your administrator account?",
                "Delete logged-in users",
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        setBusy(true, "Deleting logged-in users…");
        new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() throws Exception {
                return apiClient.deleteLoggedInUsers();
            }

            @Override
            protected void done() {
                try {
                    int deleted = get();
                    JOptionPane.showMessageDialog(AdminUsersPanel.this,
                            "Removed " + deleted + " logged-in user account(s).",
                            "Delete logged-in users",
                            JOptionPane.INFORMATION_MESSAGE);
                    load();
                } catch (Exception ex) {
                    setBusy(false, "Delete failed.");
                    JOptionPane.showMessageDialog(AdminUsersPanel.this, message(ex), "Delete logged-in users",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void deleteRole(String role, String confirm) {
        int ok = JOptionPane.showConfirmDialog(
                this,
                confirm,
                "Delete " + role,
                JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.WARNING_MESSAGE
        );
        if (ok != JOptionPane.OK_OPTION) {
            return;
        }
        setBusy(true, "Deleting " + role + " accounts…");
        new SwingWorker<Integer, Void>() {
            @Override
            protected Integer doInBackground() throws Exception {
                return apiClient.deleteUsersByRole(role);
            }

            @Override
            protected void done() {
                try {
                    int deleted = get();
                    JOptionPane.showMessageDialog(AdminUsersPanel.this,
                            "Permanently removed " + deleted + " account(s). Those IDs can be created again.",
                            "Deleted",
                            JOptionPane.INFORMATION_MESSAGE);
                    load();
                } catch (Exception ex) {
                    setBusy(false, "Delete failed.");
                    JOptionPane.showMessageDialog(AdminUsersPanel.this, message(ex), "Delete",
                            JOptionPane.ERROR_MESSAGE);
                }
            }
        }.execute();
    }

    private void setBusy(boolean busy, String text) {
        refreshButton.setEnabled(!busy);
        deleteOneButton.setEnabled(!busy);
        deleteOnlineButton.setEnabled(!busy);
        deleteTestersButton.setEnabled(!busy);
        deleteDevelopersButton.setEnabled(!busy);
        hint.setText(text);
    }

    private static String message(Exception ex) {
        Throwable cause = ex.getCause() == null ? ex : ex.getCause();
        if (cause instanceof ApiException api && api.getMessage() != null) {
            return api.getMessage();
        }
        return cause.getMessage() == null ? "Request failed." : cause.getMessage();
    }
}
