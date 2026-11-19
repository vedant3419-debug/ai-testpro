package com.aitestpro.desktop.ui.projects;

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

/**
 * Project Management screen — interactive UI with clearly marked demo data.
 * Backend wiring comes later after you approve the layout.
 */
public class ProjectsPanel extends JPanel {

    private final DefaultTableModel tableModel;
    private final JTable table;
    private final TableRowSorter<DefaultTableModel> sorter;
    private final JTextField searchField;
    private JTextField nameField;
    private JTextArea descriptionArea;
    private JComboBox<String> statusCombo;
    private JLabel formHint;

    public ProjectsPanel() {
        setLayout(new BorderLayout(0, 0));
        setBackground(AppColors.CONTENT_BG);
        setBorder(BorderFactory.createEmptyBorder(28, 28, 28, 28));

        add(buildHeader(), BorderLayout.NORTH);

        String[] columns = {"ID", "Project Name", "Status", "Members", "Requirements", "Updated"};
        Object[][] demoRows = {
                {"PRJ-001", "Demo Banking App", "ACTIVE", "5", "12", "Today"},
                {"PRJ-002", "HR Portal", "ACTIVE", "3", "8", "Yesterday"},
                {"PRJ-003", "Inventory API", "ACTIVE", "4", "6", "2 days ago"},
                {"PRJ-004", "Legacy Checkout", "ARCHIVED", "2", "15", "Last week"}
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
        JLabel listTitle = new JLabel("All projects  ·  DEMO DATA");
        listTitle.setFont(listTitle.getFont().deriveFont(Font.BOLD, 14f));
        listTitle.setForeground(AppColors.TEXT_PRIMARY);
        searchField = new JTextField();
        searchField.setToolTipText("Filter projects by name");
        searchField.putClientProperty("JTextField.placeholderText", "Search projects...");
        searchField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                applyFilter();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                applyFilter();
            }
        });
        filterRow.add(listTitle, BorderLayout.WEST);
        filterRow.add(searchField, BorderLayout.CENTER);
        listCard.add(filterRow, BorderLayout.NORTH);
        listCard.add(tableScroll, BorderLayout.CENTER);

        JPanel formCard = buildFormCard();

        JSplitPane split = new JSplitPane(JSplitPane.HORIZONTAL_SPLIT, listCard, formCard);
        split.setResizeWeight(0.62);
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

        JLabel title = new JLabel("Projects");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 28f));
        title.setForeground(AppColors.TEXT_PRIMARY);

        JLabel subtitle = new JLabel("Create and manage software projects  ·  DEMO DATA (not saved to MySQL yet)");
        subtitle.setFont(subtitle.getFont().deriveFont(14f));
        subtitle.setForeground(AppColors.TEXT_SECONDARY);
        subtitle.setBorder(BorderFactory.createEmptyBorder(6, 0, 0, 0));

        titles.add(title);
        titles.add(subtitle);
        header.add(titles, BorderLayout.WEST);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        JButton newButton = new JButton("New Project");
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
        formCard.setPreferredSize(new Dimension(360, 0));

        JLabel formTitle = new JLabel("Project details");
        formTitle.setFont(formTitle.getFont().deriveFont(Font.BOLD, 15f));
        formTitle.setForeground(AppColors.TEXT_PRIMARY);

        formHint = new JLabel("Select a row or click New Project");
        formHint.setForeground(AppColors.TEXT_SECONDARY);

        JPanel fields = new JPanel(new GridBagLayout());
        fields.setOpaque(false);
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.weightx = 1;
        gbc.insets = new Insets(0, 0, 8, 0);

        nameField = new JTextField();
        descriptionArea = new JTextArea(6, 20);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        statusCombo = new JComboBox<>(new String[]{"ACTIVE", "ARCHIVED"});

        int row = 0;
        gbc.gridy = row++;
        fields.add(label("Project name"), gbc);
        gbc.gridy = row++;
        fields.add(nameField, gbc);
        gbc.gridy = row++;
        fields.add(label("Description"), gbc);
        gbc.gridy = row++;
        gbc.weighty = 1;
        gbc.fill = GridBagConstraints.BOTH;
        fields.add(new JScrollPane(descriptionArea), gbc);
        gbc.weighty = 0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.gridy = row++;
        fields.add(label("Status"), gbc);
        gbc.gridy = row++;
        fields.add(statusCombo, gbc);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        JButton saveButton = new JButton("Save (demo)");
        JButton archiveButton = new JButton("Archive (demo)");
        JButton deleteButton = new JButton("Delete (demo)");
        saveButton.addActionListener(e -> saveDemoProject());
        archiveButton.addActionListener(e -> archiveSelected());
        deleteButton.addActionListener(e -> deleteSelected());
        buttons.add(archiveButton);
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

    private void applyFilter() {
        String text = searchField.getText().trim();
        if (text.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + java.util.regex.Pattern.quote(text), 1));
        }
    }

    private void clearFormForCreate() {
        table.clearSelection();
        nameField.setText("");
        descriptionArea.setText("");
        statusCombo.setSelectedItem("ACTIVE");
        formHint.setText("Creating new demo project — click Save");
        nameField.requestFocusInWindow();
    }

    private void loadSelectedIntoForm() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        nameField.setText(String.valueOf(tableModel.getValueAt(modelRow, 1)));
        statusCombo.setSelectedItem(String.valueOf(tableModel.getValueAt(modelRow, 2)));
        descriptionArea.setText("Demo description for " + nameField.getText()
                + ".\n\nReplace this with real project details later when we connect the API.");
        formHint.setText("Editing " + tableModel.getValueAt(modelRow, 0) + " (demo)");
    }

    private void saveDemoProject() {
        String name = nameField.getText().trim();
        if (name.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Project name is required.", "Validation", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int viewRow = table.getSelectedRow();
        if (viewRow >= 0) {
            int modelRow = table.convertRowIndexToModel(viewRow);
            tableModel.setValueAt(name, modelRow, 1);
            tableModel.setValueAt(statusCombo.getSelectedItem(), modelRow, 2);
            tableModel.setValueAt("Just now", modelRow, 5);
            formHint.setText("Demo update saved in the table only");
        } else {
            String id = "PRJ-" + String.format("%03d", tableModel.getRowCount() + 1);
            tableModel.addRow(new Object[]{
                    id,
                    name,
                    statusCombo.getSelectedItem(),
                    "1",
                    "0",
                    "Just now"
            });
            int last = tableModel.getRowCount() - 1;
            int viewIndex = table.convertRowIndexToView(last);
            table.setRowSelectionInterval(viewIndex, viewIndex);
            formHint.setText("Demo project added to the table only");
        }
        JOptionPane.showMessageDialog(
                this,
                "Saved in the UI table (demo).\nNot written to MySQL yet — we will connect the API after you approve this screen.",
                "Demo save",
                JOptionPane.INFORMATION_MESSAGE
        );
    }

    private void archiveSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Select a project first.", "Archive", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int modelRow = table.convertRowIndexToModel(viewRow);
        tableModel.setValueAt("ARCHIVED", modelRow, 2);
        statusCombo.setSelectedItem("ARCHIVED");
        tableModel.setValueAt("Just now", modelRow, 5);
    }

    private void deleteSelected() {
        int viewRow = table.getSelectedRow();
        if (viewRow < 0) {
            JOptionPane.showMessageDialog(this, "Select a project first.", "Delete", JOptionPane.WARNING_MESSAGE);
            return;
        }
        int confirm = JOptionPane.showConfirmDialog(
                this,
                "Delete this demo row from the table?\n(This does not touch MySQL yet.)",
                "Confirm delete",
                JOptionPane.YES_NO_OPTION
        );
        if (confirm == JOptionPane.YES_OPTION) {
            tableModel.removeRow(table.convertRowIndexToModel(viewRow));
            clearFormForCreate();
        }
    }
}
