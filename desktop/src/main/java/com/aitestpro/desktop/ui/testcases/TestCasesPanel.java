package com.aitestpro.desktop.ui.testcases;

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
 * Test Case Management screen — review, edit, approve demo test cases.
 */
public class TestCasesPanel extends JPanel {

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTextField searchField;
    private final JComboBox<String> statusFilter;
    private final JComboBox<String> typeFilter;

    private JTextField idField;
    private JTextField requirementField;
    private JTextField titleField;
    private JTextArea descriptionArea;
    private JTextArea preconditionsArea;
    private JTextArea stepsArea;
    private JTextArea testDataArea;
    private JTextArea expectedArea;
    private JComboBox<String> typeCombo;
    private JComboBox<String> priorityCombo;
    private JComboBox<String> reviewCombo;
    private JLabel formHint;

    public TestCasesPanel() {
        setLayout(new BorderLayout());
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        add(buildHeader(), BorderLayout.NORTH);

        String[] columns = {"ID", "Requirement", "Title", "Type", "Priority", "Review"};
        Object[][] demoRows = {
                {"TC-001", "REQ-001", "Login succeeds with valid credentials", "POSITIVE", "HIGH", "APPROVED"},
                {"TC-002", "REQ-001", "Login fails with wrong password", "NEGATIVE", "HIGH", "PENDING_REVIEW"},
                {"TC-003", "REQ-001", "Account locks on 5th failed attempt", "BOUNDARY", "CRITICAL", "PENDING_REVIEW"},
                {"TC-004", "REQ-002", "Transfer succeeds within balance", "POSITIVE", "HIGH", "APPROVED"},
                {"TC-005", "REQ-002", "Transfer rejected for amount = 0", "BOUNDARY", "MEDIUM", "DRAFT"},
                {"TC-AI-001", "REQ-001", "Reject SQL injection in username", "SECURITY", "CRITICAL", "PENDING_REVIEW"}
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

        JPanel listCard = card();
        JPanel filterRow = new JPanel(new BorderLayout(10, 0));
        filterRow.setOpaque(false);

        JLabel listTitle = new JLabel("Test cases  ·  DEMO DATA");
        listTitle.setFont(listTitle.getFont().deriveFont(Font.BOLD, 14f));
        listTitle.setForeground(AppColors.TEXT_PRIMARY);

        JPanel filters = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        filters.setOpaque(false);
        statusFilter = new JComboBox<>(new String[]{"All statuses", "DRAFT", "PENDING_REVIEW", "APPROVED"});
        typeFilter = new JComboBox<>(new String[]{"All types", "POSITIVE", "NEGATIVE", "BOUNDARY", "EDGE", "SECURITY"});
        searchField = new JTextField(16);
        searchField.putClientProperty("JTextField.placeholderText", "Search title...");
        statusFilter.addActionListener(e -> applyFilters());
        typeFilter.addActionListener(e -> applyFilters());
        searchField.getDocument().addDocumentListener(filterListener());
        filters.add(statusFilter);
        filters.add(typeFilter);
        filters.add(searchField);

        filterRow.add(listTitle, BorderLayout.WEST);
        filterRow.add(filters, BorderLayout.EAST);
        listCard.add(filterRow, BorderLayout.NORTH);
        listCard.add(tableScroll, BorderLayout.CENTER);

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

        JLabel title = new JLabel("Test Cases");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 28f));
        title.setForeground(AppColors.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Review, edit, and approve test cases  ·  DEMO DATA (not saved to MySQL yet)");
        subtitle.setFont(subtitle.getFont().deriveFont(14f));
        subtitle.setForeground(AppColors.TEXT_SECONDARY);
        subtitle.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));

        titles.add(title);
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton newButton = new JButton("New Test Case");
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

        JLabel formTitle = new JLabel("Test case details");
        formTitle.setFont(formTitle.getFont().deriveFont(Font.BOLD, 15f));
        formTitle.setForeground(AppColors.TEXT_PRIMARY);
        formHint = new JLabel("Select a row or click New Test Case");
        formHint.setForeground(AppColors.TEXT_SECONDARY);

        idField = new JTextField();
        idField.setEditable(false);
        requirementField = new JTextField();
        titleField = new JTextField();
        descriptionArea = area(3);
        preconditionsArea = area(2);
        stepsArea = area(4);
        testDataArea = area(2);
        expectedArea = area(2);
        typeCombo = new JComboBox<>(new String[]{"POSITIVE", "NEGATIVE", "BOUNDARY", "EDGE", "SECURITY", "VALIDATION"});
        priorityCombo = new JComboBox<>(new String[]{"LOW", "MEDIUM", "HIGH", "CRITICAL"});
        reviewCombo = new JComboBox<>(new String[]{"DRAFT", "PENDING_REVIEW", "APPROVED"});

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.insets = new Insets(0, 0, 6, 0);

        int row = 0;
        row = addField(fields, gbc, row, "Test Case ID", idField);
        row = addField(fields, gbc, row, "Requirement ID", requirementField);
        row = addField(fields, gbc, row, "Title", titleField);
        row = addField(fields, gbc, row, "Description", new JScrollPane(descriptionArea), true);
        row = addField(fields, gbc, row, "Preconditions", new JScrollPane(preconditionsArea), true);
        row = addField(fields, gbc, row, "Test steps", new JScrollPane(stepsArea), true);
        row = addField(fields, gbc, row, "Test data", new JScrollPane(testDataArea), true);
        row = addField(fields, gbc, row, "Expected result", new JScrollPane(expectedArea), true);
        row = addField(fields, gbc, row, "Type", typeCombo);
        row = addField(fields, gbc, row, "Priority", priorityCombo);
        addField(fields, gbc, row, "Review status", reviewCombo);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton deleteButton = new JButton("Delete (demo)");
        JButton saveButton = new JButton("Save (demo)");
        JButton approveButton = new JButton("Approve (demo)");
        approveButton.setBackground(AppColors.SUCCESS);
        approveButton.setForeground(Color.WHITE);
        approveButton.setFocusPainted(false);
        deleteButton.addActionListener(e -> deleteSelected());
        saveButton.addActionListener(e -> saveDemo());
        approveButton.addActionListener(e -> approveSelected());
        buttons.add(deleteButton);
        buttons.add(saveButton);
        buttons.add(approveButton);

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

    private int addField(JPanel fields, GridBagConstraints gbc, int row, String label, java.awt.Component component) {
        return addField(fields, gbc, row, label, component, false);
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
            gbc.weighty = 0.2;
            gbc.fill = GridBagConstraints.BOTH;
        }
        fields.add(component, gbc);
        return row;
    }

    private void applyFilters() {
        String status = String.valueOf(statusFilter.getSelectedItem());
        String type = String.valueOf(typeFilter.getSelectedItem());
        String text = searchField.getText().trim();
        List<RowFilter<Object, Object>> filters = new ArrayList<>();
        if (!"All statuses".equals(status)) {
            filters.add(RowFilter.regexFilter("^" + Pattern.quote(status) + "$", 5));
        }
        if (!"All types".equals(type)) {
            filters.add(RowFilter.regexFilter("^" + Pattern.quote(type) + "$", 3));
        }
        if (!text.isEmpty()) {
            filters.add(RowFilter.regexFilter("(?i)" + Pattern.quote(text), 2));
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
        idField.setText("(auto)");
        requirementField.setText("REQ-001");
        titleField.setText("");
        descriptionArea.setText("");
        preconditionsArea.setText("User is on the login page");
        stepsArea.setText("1. Enter username\n2. Enter password\n3. Click Login");
        testDataArea.setText("username=demo, password=Demo@123");
        expectedArea.setText("User is authenticated and redirected to home");
        typeCombo.setSelectedItem("POSITIVE");
        priorityCombo.setSelectedItem("MEDIUM");
        reviewCombo.setSelectedItem("DRAFT");
        formHint.setText("Creating new demo test case — click Save");
        titleField.requestFocusInWindow();
    }

    private void loadSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        String id = String.valueOf(tableModel.getValueAt(modelRow, 0));
        String req = String.valueOf(tableModel.getValueAt(modelRow, 1));
        String title = String.valueOf(tableModel.getValueAt(modelRow, 2));
        String type = String.valueOf(tableModel.getValueAt(modelRow, 3));
        String priority = String.valueOf(tableModel.getValueAt(modelRow, 4));
        String review = String.valueOf(tableModel.getValueAt(modelRow, 5));

        idField.setText(id);
        requirementField.setText(req);
        titleField.setText(title);
        typeCombo.setSelectedItem(type);
        priorityCombo.setSelectedItem(priority);
        reviewCombo.setSelectedItem(review);
        descriptionArea.setText("Demo description for " + title);
        preconditionsArea.setText("Application is reachable\nTest user exists");
        stepsArea.setText("1. Open the feature under test\n2. Perform the action\n3. Observe the result");
        testDataArea.setText("sample input for " + type.toLowerCase());
        expectedArea.setText("System behaves as specified for " + type.toLowerCase() + " scenario");
        formHint.setText("Editing " + id + " · " + review);
    }

    private void saveDemo() {
        String title = titleField.getText().trim();
        if (title.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Title is required.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int viewRow = table.getSelectedRow();
        if (viewRow >= 0) {
            int modelRow = table.convertRowIndexToModel(viewRow);
            tableModel.setValueAt(requirementField.getText().trim(), modelRow, 1);
            tableModel.setValueAt(title, modelRow, 2);
            tableModel.setValueAt(typeCombo.getSelectedItem(), modelRow, 3);
            tableModel.setValueAt(priorityCombo.getSelectedItem(), modelRow, 4);
            tableModel.setValueAt(reviewCombo.getSelectedItem(), modelRow, 5);
            formHint.setText("Demo update saved in table only");
        } else {
            String id = "TC-" + String.format("%03d", tableModel.getRowCount() + 1);
            tableModel.addRow(new Object[]{
                    id,
                    requirementField.getText().trim(),
                    title,
                    typeCombo.getSelectedItem(),
                    priorityCombo.getSelectedItem(),
                    reviewCombo.getSelectedItem()
            });
            int last = tableModel.getRowCount() - 1;
            table.setRowSelectionInterval(table.convertRowIndexToView(last), table.convertRowIndexToView(last));
            formHint.setText("Demo test case added");
        }
        JOptionPane.showMessageDialog(
                this,
                "Saved in the UI table (demo).\nNot written to MySQL yet.",
                "Demo save",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    private void approveSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Select a test case first.", "Approve", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        tableModel.setValueAt("APPROVED", modelRow, 5);
        reviewCombo.setSelectedItem("APPROVED");
        formHint.setText("Demo approved: " + tableModel.getValueAt(modelRow, 0));
    }

    private void deleteSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Select a test case first.", "Delete", JOptionPane.WARNING_MESSAGE);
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
            clearForCreate();
        }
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
