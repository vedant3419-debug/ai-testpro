package com.aitestpro.desktop.ui.bugs;

import com.aitestpro.desktop.ui.theme.AppColors;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.RowFilter;
import javax.swing.SwingWorker;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Bug Tracking screen — demo defect management + AI draft report helper.
 */
public class BugsPanel extends JPanel {

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTextField searchField;
    private final JComboBox<String> statusFilter;

    private JTextField idField;
    private JTextField titleField;
    private JTextField linkedTestField;
    private JTextField screenshotField;
    private JTextArea stepsArea;
    private JTextArea notesArea;
    private JComboBox<String> severityCombo;
    private JComboBox<String> priorityCombo;
    private JComboBox<String> statusCombo;
    private JLabel formHint;

    public BugsPanel() {
        setLayout(new BorderLayout());
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        add(buildHeader(), BorderLayout.NORTH);

        String[] columns = {"ID", "Title", "Severity", "Priority", "Status", "Linked Test"};
        tableModel = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        table = new JTable(tableModel);
        table.setRowHeight(34);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.getTableHeader().setReorderingAllowed(false);
        table.setFillsViewportHeight(true);
        sorter = new TableRowSorter<>(tableModel);
        table.setRowSorter(sorter);

        JPanel listCard = card();
        JPanel filterRow = new JPanel(new BorderLayout(10, 0));
        filterRow.setOpaque(false);
        JLabel listTitle = new JLabel("Defects  ·  DEMO DATA");
        listTitle.setFont(listTitle.getFont().deriveFont(Font.BOLD, 14f));
        listTitle.setForeground(AppColors.TEXT_PRIMARY);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);
        statusFilter = new JComboBox<>(new String[]{
                "All statuses", "OPEN", "IN_PROGRESS", "FIXED", "RETEST", "CLOSED", "DUPLICATE"
        });
        searchField = new JTextField(16);
        searchField.putClientProperty("JTextField.placeholderText", "Search title...");
        statusFilter.addActionListener(e -> applyFilters());
        searchField.getDocument().addDocumentListener(filterListener());
        filters.add(statusFilter);
        filters.add(searchField);
        filterRow.add(listTitle, BorderLayout.WEST);
        filterRow.add(filters, BorderLayout.EAST);

        listCard.add(filterRow, BorderLayout.NORTH);
        listCard.add(new JScrollPane(table), BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, listCard, buildFormCard());
        split.setResizeWeight(0.55);
        split.setBorder(null);
        split.setDividerSize(10);
        add(split, BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelected();
            }
        });
        if (tableModel.getRowCount() > 0) {
            table.setRowSelectionInterval(0, 0);
        }
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);
        header.setBorder(BorderFactory.createEmptyBorder(0, 0, 20, 0));

        JPanel titles = new JPanel();
        titles.setOpaque(false);
        titles.setLayout(new BoxLayout(titles, BoxLayout.Y_AXIS));

        JLabel title = new JLabel("Bug Tracking");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 28f));
        title.setForeground(AppColors.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Create, update, and draft AI bug reports  ·  DEMO DATA");
        subtitle.setFont(subtitle.getFont().deriveFont(14f));
        subtitle.setForeground(AppColors.TEXT_SECONDARY);
        subtitle.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));

        titles.add(title);
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton newButton = new JButton("New Bug");
        newButton.setBackground(AppColors.ACCENT);
        newButton.setForeground(Color.WHITE);
        newButton.setFocusPainted(false);
        newButton.addActionListener(e -> clearForCreate());
        actions.add(newButton);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildFormCard() {
        JPanel formCard = card();
        formCard.setPreferredSize(new Dimension(420, 0));

        JLabel formTitle = new JLabel("Bug details");
        formTitle.setFont(formTitle.getFont().deriveFont(Font.BOLD, 15f));
        formTitle.setForeground(AppColors.TEXT_PRIMARY);
        formHint = new JLabel("Select a row or click New Bug");
        formHint.setForeground(AppColors.TEXT_SECONDARY);

        idField = new JTextField();
        idField.setEditable(false);
        titleField = new JTextField();
        linkedTestField = new JTextField();
        screenshotField = new JTextField();
        stepsArea = area(4);
        notesArea = area(4);
        severityCombo = new JComboBox<>(new String[]{"Critical", "High", "Medium", "Low"});
        priorityCombo = new JComboBox<>(new String[]{
                "P1 (Urgent)", "P2 (High)", "P3 (Normal)", "P4 (Low)"
        });
        statusCombo = new JComboBox<>(new String[]{
                "OPEN", "IN_PROGRESS", "FIXED", "RETEST", "CLOSED", "DUPLICATE"
        });
        severityCombo.insertItemAt("", 0);
        priorityCombo.insertItemAt("", 0);
        severityCombo.setSelectedIndex(0);
        priorityCombo.setSelectedIndex(0);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.insets = new Insets(0, 0, 6, 0);

        int row = 0;
        row = addField(fields, gbc, row, "Bug ID", idField, false);
        row = addField(fields, gbc, row, "Title", titleField, false);
        row = addField(fields, gbc, row, "Severity", severityCombo, false);
        row = addField(fields, gbc, row, "Priority", priorityCombo, false);
        row = addField(fields, gbc, row, "Status", statusCombo, false);
        row = addField(fields, gbc, row, "Linked test case / run", linkedTestField, false);
        row = addField(fields, gbc, row, "Screenshot path", screenshotField, false);
        row = addField(fields, gbc, row, "Reproduction steps", new JScrollPane(stepsArea), true);
        addField(fields, gbc, row, "Notes / evidence", new JScrollPane(notesArea), true);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton aiButton = new JButton("AI draft report (demo)");
        JButton deleteButton = new JButton("Delete (demo)");
        JButton saveButton = new JButton("Save (demo)");
        aiButton.addActionListener(e -> draftAiReport());
        deleteButton.addActionListener(e -> deleteSelected());
        saveButton.addActionListener(e -> saveDemo());
        buttons.add(aiButton);
        buttons.add(deleteButton);
        buttons.add(saveButton);

        JPanel north = new JPanel();
        north.setOpaque(false);
        north.setLayout(new BoxLayout(north, BoxLayout.Y_AXIS));
        formTitle.setAlignmentX(LEFT_ALIGNMENT);
        formHint.setAlignmentX(LEFT_ALIGNMENT);
        north.add(formTitle);
        north.add(Box.createVerticalStrut(4));
        north.add(formHint);

        formCard.add(north, BorderLayout.NORTH);
        formCard.add(new JScrollPane(fields), BorderLayout.CENTER);
        formCard.add(buttons, BorderLayout.SOUTH);
        return formCard;
    }

    private int addField(
            JPanel fields,
            GridBagConstraints gbc,
            int row,
            String label,
            java.awt.Component component,
            boolean grow
    ) {
        gbc.gridy = row++;
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        fields.add(sectionLabel(label), gbc);
        gbc.gridy = row++;
        if (grow) {
            gbc.weighty = 0.25;
            gbc.fill = GridBagConstraints.BOTH;
        }
        fields.add(component, gbc);
        return row;
    }

    private void applyFilters() {
        String status = String.valueOf(statusFilter.getSelectedItem());
        String text = searchField.getText().trim();
        List<RowFilter<Object, Object>> filters = new ArrayList<>();
        if (!"All statuses".equals(status)) {
            filters.add(RowFilter.regexFilter("^" + Pattern.quote(status) + "$", 4));
        }
        if (!text.isEmpty()) {
            filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(text), 1));
        }
        sorter.setRowFilter(filters.isEmpty() ? null : RowFilter.andFilter(filters));
    }

    private DocumentListener filterListener() {
        return new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilters();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilters();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilters();
            }
        };
    }

    private void clearForCreate() {
        table.clearSelection();
        idField.setText("(assigned on save)");
        titleField.setText("");
        severityCombo.setSelectedIndex(0);
        priorityCombo.setSelectedIndex(0);
        statusCombo.setSelectedItem("OPEN");
        linkedTestField.setText("");
        screenshotField.setText("");
        stepsArea.setText("1. \n2. \n3. ");
        notesArea.setText("");
        formHint.setText("Creating new demo bug — Severity and Priority required");
        titleField.requestFocusInWindow();
    }

    private void loadSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        idField.setText(String.valueOf(tableModel.getValueAt(modelRow, 0)));
        titleField.setText(String.valueOf(tableModel.getValueAt(modelRow, 1)));
        severityCombo.setSelectedItem(String.valueOf(tableModel.getValueAt(modelRow, 2)));
        priorityCombo.setSelectedItem(String.valueOf(tableModel.getValueAt(modelRow, 3)));
        statusCombo.setSelectedItem(String.valueOf(tableModel.getValueAt(modelRow, 4)));
        linkedTestField.setText(String.valueOf(tableModel.getValueAt(modelRow, 5)));
        screenshotField.setText("screenshots/demo-" + idField.getText().toLowerCase() + ".png");
        stepsArea.setText("1. Open the related feature\n2. Perform the failing scenario\n3. Observe incorrect behavior");
        notesArea.setText("Linked failure evidence is demo-only.\nDo not treat AI suggestions as confirmed root cause.");
        formHint.setText("Editing " + idField.getText() + " · " + statusCombo.getSelectedItem());
    }

    private void saveDemo() {
        String title = titleField.getText().trim();
        if (title.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Title is required.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        String severity = selectedComboText(severityCombo);
        String priority = selectedComboText(priorityCombo);
        if (severity.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Severity is required.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (priority.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Priority is required.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int viewRow = table.getSelectedRow();
        if (viewRow >= 0) {
            int modelRow = table.convertRowIndexToModel(viewRow);
            tableModel.setValueAt(title, modelRow, 1);
            tableModel.setValueAt(severity, modelRow, 2);
            tableModel.setValueAt(priority, modelRow, 3);
            tableModel.setValueAt(statusCombo.getSelectedItem(), modelRow, 4);
            tableModel.setValueAt(linkedTestField.getText().trim(), modelRow, 5);
            formHint.setText("Demo update saved — Bug ID unchanged");
        } else {
            String id = "BUG-" + String.format("%04d", nextDemoBugNumber());
            tableModel.addRow(new Object[]{
                    id,
                    title,
                    severity,
                    priority,
                    statusCombo.getSelectedItem(),
                    linkedTestField.getText().trim()
            });
            int last = tableModel.getRowCount() - 1;
            table.setRowSelectionInterval(table.convertRowIndexToView(last), table.convertRowIndexToView(last));
            idField.setText(id);
            formHint.setText("Demo bug added as " + id);
        }
        JOptionPane.showMessageDialog(this, "Saved in UI table (demo). Not written to MySQL yet.", "Demo save", JOptionPane.INFORMATION_MESSAGE);
    }

    private static String selectedComboText(JComboBox<String> combo) {
        Object value = combo.getSelectedItem();
        return value == null ? "" : String.valueOf(value).trim();
    }

    /** Demo-only: next unused BUG-#### number (never reuses deleted IDs in this session). */
    private int nextDemoBugNumber() {
        int max = 0;
        for (int i = 0; i < tableModel.getRowCount(); i++) {
            String id = String.valueOf(tableModel.getValueAt(i, 0));
            if (id.startsWith("BUG-")) {
                try {
                    max = Math.max(max, Integer.parseInt(id.substring(4)));
                } catch (NumberFormatException ignored) {
                    // skip non-numeric demo ids
                }
            }
        }
        return max + 1;
    }

    private void deleteSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Select a bug first.", "Delete", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(this, "Delete this demo row?", "Confirm delete", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            tableModel.removeRow(table.convertRowIndexToModel(viewRow));
            clearForCreate();
        }
    }

    private void draftAiReport() {
        formHint.setText("Generating AI draft report (demo)...");
        SwingWorker<String, Void> worker = new SwingWorker<>() {
            @Override
            protected String doInBackground() throws Exception {
                Thread.sleep(800);
                return """
                        DEMO AI BUG REPORT DRAFT

                        Summary: %s

                        Possible causes (not confirmed):
                        • Assertion expected text may have changed in UI
                        • Timing issue / element not ready
                        • Incorrect test data

                        Suggested next checks:
                        1. Re-run the linked test once
                        2. Compare screenshot with expected UI
                        3. Verify environment/config

                        Disclaimer: This is a draft based on available demo evidence only.
                        Do not treat any cause as confirmed without supporting proof.
                        """.formatted(titleField.getText().isBlank() ? "(untitled bug)" : titleField.getText().trim());
            }

            @Override
            protected void done() {
                try {
                    notesArea.setText(get());
                    formHint.setText("Demo AI draft inserted into notes");
                    JOptionPane.showMessageDialog(
                            BugsPanel.this,
                            "Draft generated into Notes.\nRemember: AI must not claim a confirmed root cause without evidence.",
                            "AI draft report",
                            JOptionPane.INFORMATION_MESSAGE
                    );
                } catch (Exception ex) {
                    formHint.setText("AI draft failed");
                }
            }
        };
        worker.execute();
    }

    private JPanel card() {
        JPanel card = new JPanel(new BorderLayout(0, 12));
        card.setBackground(AppColors.CARD_BG);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));
        return card;
    }

    private JLabel sectionLabel(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(AppColors.TEXT_SECONDARY);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
        return label;
    }

    private JTextArea area(int rows) {
        JTextArea area = new JTextArea(rows, 20);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return area;
    }
}
