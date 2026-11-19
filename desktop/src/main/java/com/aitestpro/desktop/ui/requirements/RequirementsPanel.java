package com.aitestpro.desktop.ui.requirements;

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
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableRowSorter;
import java.awt.BorderLayout;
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
 * Requirement Management screen — interactive demo UI.
 * API connection comes after you approve this layout.
 */
public class RequirementsPanel extends JPanel {

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTextField searchField;
    private final JComboBox<String> projectFilter;

    private JTextField titleField;
    private JTextArea descriptionArea;
    private JComboBox<String> projectCombo;
    private JComboBox<String> priorityCombo;
    private JComboBox<String> statusCombo;
    private JLabel formHint;

    public RequirementsPanel() {
        setLayout(new BorderLayout());
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        add(buildHeader(), BorderLayout.NORTH);

        String[] columns = {"ID", "Project", "Title", "Priority", "Status", "Version"};
        Object[][] demoRows = {
                {"REQ-001", "Demo Banking App", "User login with valid credentials", "HIGH", "ACTIVE", "2"},
                {"REQ-002", "Demo Banking App", "Transfer funds between accounts", "CRITICAL", "ACTIVE", "1"},
                {"REQ-003", "HR Portal", "Employee can view leave balance", "MEDIUM", "DRAFT", "1"},
                {"REQ-004", "Inventory API", "Stock level must not go negative", "HIGH", "ACTIVE", "3"},
                {"REQ-005", "Demo Banking App", "Lock account after 5 failed logins", "HIGH", "DRAFT", "1"}
        };
        tableModel = new DefaultTableModel(demoRows, columns) {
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

        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(BorderFactory.createLineBorder(AppColors.CARD_BORDER));

        JPanel listCard = new JPanel(new BorderLayout(0, 12));
        listCard.setBackground(AppColors.CARD_BG);
        listCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));

        JPanel filterRow = new JPanel(new BorderLayout(10, 0));
        filterRow.setOpaque(false);
        JLabel listTitle = new JLabel("Requirements  ·  DEMO DATA");
        listTitle.setFont(listTitle.getFont().deriveFont(Font.BOLD, 14f));
        listTitle.setForeground(AppColors.TEXT_PRIMARY);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);
        projectFilter = new JComboBox<>(new String[]{
                "All projects",
                "Demo Banking App",
                "HR Portal",
                "Inventory API"
        });
        projectFilter.addActionListener(e -> applyFilters());
        searchField = new JTextField(18);
        searchField.putClientProperty("JTextField.placeholderText", "Search title...");
        searchField.getDocument().addDocumentListener(simpleFilterListener());
        filters.add(new JLabel("Project:"));
        filters.add(projectFilter);
        filters.add(searchField);

        filterRow.add(listTitle, BorderLayout.WEST);
        filterRow.add(filters, BorderLayout.EAST);
        listCard.add(filterRow, BorderLayout.NORTH);
        listCard.add(tableScroll, BorderLayout.CENTER);

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, listCard, buildFormCard());
        split.setResizeWeight(0.60);
        split.setBorder(null);
        split.setDividerSize(10);
        add(split, BorderLayout.CENTER);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (!e.getValueIsAdjusting()) {
                loadSelectedIntoForm();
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

        JLabel title = new JLabel("Requirements");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 28f));
        title.setForeground(AppColors.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Enter and manage software requirements  ·  DEMO DATA (not saved to MySQL yet)");
        subtitle.setFont(subtitle.getFont().deriveFont(14f));
        subtitle.setForeground(AppColors.TEXT_SECONDARY);
        subtitle.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));

        titles.add(title);
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton newButton = new JButton("New Requirement");
        newButton.setBackground(AppColors.ACCENT);
        newButton.setForeground(java.awt.Color.WHITE);
        newButton.setFocusPainted(false);
        newButton.addActionListener(e -> clearFormForCreate());
        actions.add(newButton);
        header.add(actions, BorderLayout.EAST);
        return header;
    }

    private JPanel buildFormCard() {
        JPanel formCard = new JPanel(new BorderLayout(0, 12));
        formCard.setBackground(AppColors.CARD_BG);
        formCard.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(AppColors.CARD_BORDER),
                BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));
        formCard.setPreferredSize(new Dimension(380, 0));

        JLabel formTitle = new JLabel("Requirement details");
        formTitle.setFont(formTitle.getFont().deriveFont(Font.BOLD, 15f));
        formTitle.setForeground(AppColors.TEXT_PRIMARY);
        formHint = new JLabel("Select a row or click New Requirement");
        formHint.setForeground(AppColors.TEXT_SECONDARY);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.insets = new Insets(0, 0, 8, 0);

        projectCombo = new JComboBox<>(new String[]{"Demo Banking App", "HR Portal", "Inventory API"});
        titleField = new JTextField();
        descriptionArea = new JTextArea(7, 20);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        priorityCombo = new JComboBox<>(new String[]{"LOW", "MEDIUM", "HIGH", "CRITICAL"});
        statusCombo = new JComboBox<>(new String[]{"DRAFT", "ACTIVE", "DEPRECATED"});

        int row = 0;
        gbc.gridy = row++;
        fields.add(label("Project"), gbc);
        gbc.gridy = row++;
        fields.add(projectCombo, gbc);
        gbc.gridy = row++;
        fields.add(label("Title"), gbc);
        gbc.gridy = row++;
        fields.add(titleField, gbc);
        gbc.gridy = row++;
        fields.add(label("Description"), gbc);
        gbc.gridy = row++;
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.BOTH;
        fields.add(new JScrollPane(descriptionArea), gbc);
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridy = row++;
        fields.add(label("Priority"), gbc);
        gbc.gridy = row++;
        fields.add(priorityCombo, gbc);
        gbc.gridy = row++;
        fields.add(label("Status"), gbc);
        gbc.gridy = row++;
        fields.add(statusCombo, gbc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton historyButton = new JButton("History (demo)");
        JButton deleteButton = new JButton("Delete (demo)");
        JButton saveButton = new JButton("Save (demo)");
        historyButton.addActionListener(e -> showDemoHistory());
        deleteButton.addActionListener(e -> deleteSelected());
        saveButton.addActionListener(e -> saveDemoRequirement());
        buttons.add(historyButton);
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
        formCard.add(fields, BorderLayout.CENTER);
        formCard.add(buttons, BorderLayout.SOUTH);
        return formCard;
    }

    private JLabel label(String text) {
        JLabel label = new JLabel(text);
        label.setForeground(AppColors.TEXT_SECONDARY);
        label.setFont(label.getFont().deriveFont(Font.BOLD, 12f));
        return label;
    }

    private DocumentListener simpleFilterListener() {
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

    private void applyFilters() {
        String project = String.valueOf(projectFilter.getSelectedItem());
        String text = searchField.getText().trim();
        List<RowFilter<Object, Object>> filters = new ArrayList<>();
        if (!"All projects".equals(project)) {
            filters.add(RowFilter.regexFilter("^" + Pattern.quote(project) + "$", 1));
        }
        if (!text.isEmpty()) {
            filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(text), 2));
        }
        if (filters.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.andFilter(filters));
        }
    }

    private void clearFormForCreate() {
        table.clearSelection();
        projectCombo.setSelectedIndex(0);
        titleField.setText("");
        descriptionArea.setText("");
        priorityCombo.setSelectedItem("MEDIUM");
        statusCombo.setSelectedItem("DRAFT");
        formHint.setText("Creating new demo requirement — click Save");
        titleField.requestFocusInWindow();
    }

    private void loadSelectedIntoForm() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        projectCombo.setSelectedItem(String.valueOf(tableModel.getValueAt(modelRow, 1)));
        titleField.setText(String.valueOf(tableModel.getValueAt(modelRow, 2)));
        priorityCombo.setSelectedItem(String.valueOf(tableModel.getValueAt(modelRow, 3)));
        statusCombo.setSelectedItem(String.valueOf(tableModel.getValueAt(modelRow, 4)));
        descriptionArea.setText("Demo acceptance notes for: " + titleField.getText()
                + "\n\n- Actor can complete the flow\n- Invalid input is rejected\n- Edge cases are documented");
        formHint.setText("Editing " + tableModel.getValueAt(modelRow, 0)
                + " · version " + tableModel.getValueAt(modelRow, 5));
    }

    private void saveDemoRequirement() {
        String title = titleField.getText().trim();
        if (title.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Title is required.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int viewRow = table.getSelectedRow();
        if (viewRow >= 0) {
            int modelRow = table.convertRowIndexToModel(viewRow);
            int version = Integer.parseInt(String.valueOf(tableModel.getValueAt(modelRow, 5))) + 1;
            tableModel.setValueAt(projectCombo.getSelectedItem(), modelRow, 1);
            tableModel.setValueAt(title, modelRow, 2);
            tableModel.setValueAt(priorityCombo.getSelectedItem(), modelRow, 3);
            tableModel.setValueAt(statusCombo.getSelectedItem(), modelRow, 4);
            tableModel.setValueAt(String.valueOf(version), modelRow, 5);
            formHint.setText("Demo update saved · version " + version);
        } else {
            String id = "REQ-" + String.format("%03d", tableModel.getRowCount() + 1);
            tableModel.addRow(new Object[]{
                    id,
                    projectCombo.getSelectedItem(),
                    title,
                    priorityCombo.getSelectedItem(),
                    statusCombo.getSelectedItem(),
                    "1"
            });
            int last = tableModel.getRowCount() - 1;
            table.setRowSelectionInterval(table.convertRowIndexToView(last), table.convertRowIndexToView(last));
            formHint.setText("Demo requirement added");
        }
        JOptionPane.showMessageDialog(
                this,
                "Saved in the UI table (demo).\nNot written to MySQL yet.",
                "Demo save",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    private void deleteSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Select a requirement first.", "Delete", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Delete this demo row from the table?",
                "Confirm delete",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm == JOptionPane.YES_OPTION) {
            tableModel.removeRow(table.convertRowIndexToModel(viewRow));
            clearFormForCreate();
        }
    }

    private void showDemoHistory() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Select a requirement first.", "History", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        String id = String.valueOf(tableModel.getValueAt(modelRow, 0));
        String version = String.valueOf(tableModel.getValueAt(modelRow, 5));
        JOptionPane.showMessageDialog(
                this,
                id + " history (demo)\n\n"
                        + "v" + version + " — current\n"
                        + "v1 — Requirement created\n\n"
                        + "Real history API exists on the backend and will be wired later.",
                "Requirement history",
                JOptionPane.INFORMATION_MESSAGE
        );
    }
}
