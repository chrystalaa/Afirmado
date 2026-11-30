
package afirmado.ui.panels;

import afirmado.core.signature.ActivityManagement;
import afirmado.core.signature.ActivityRecord;
import afirmado.ui.UITheme;
import afirmado.ui.components.signatureHistory.SignatureHistoryTableModel;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.util.List;

public class SignatureHistoryPanel extends JPanel {

    private final ActivityManagement activities;

    private final SignatureHistoryTableModel tableModel =
        new SignatureHistoryTableModel();

    private final JTable table = new JTable(tableModel);

    public SignatureHistoryPanel(ActivityManagement activities) {

        this.activities = activities;

        // Main panel appearance.
        setLayout(new BorderLayout(
            UITheme.SPACING_MEDIUM,
            UITheme.SPACING_MEDIUM
        ));

        setBackground(UITheme.BACKGROUND);

        setBorder(BorderFactory.createEmptyBorder(
            UITheme.SPACING_MEDIUM,
            UITheme.SPACING_MEDIUM,
            UITheme.SPACING_MEDIUM,
            UITheme.SPACING_MEDIUM
        ));

        // Configure table.
        styleTable();

        // Table scroll pane.
        JScrollPane scrollPane = new JScrollPane(table);

        scrollPane.setBorder(
            BorderFactory.createLineBorder(UITheme.BORDER)
        );

        scrollPane.getViewport().setBackground(UITheme.SURFACE);

        // Toolbar.
        JPanel toolbar = new JPanel(new BorderLayout());
        toolbar.setBackground(UITheme.BACKGROUND);

        JButton refreshButton = new JButton("Refresh");
        UITheme.stylePrimaryButton(refreshButton);

        refreshButton.addActionListener(e -> refresh());

        toolbar.add(refreshButton, BorderLayout.EAST);

        add(toolbar, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        // Load activity records.
        refresh();
    }

    // Applies the shared Afirmado table styling.
    private void styleTable() {

        table.setFillsViewportHeight(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setRowHeight(36);

        table.setBackground(UITheme.SURFACE);
        table.setForeground(UITheme.TEXT);
        table.setFont(UITheme.BODY_FONT);

        table.setSelectionBackground(UITheme.ACCENT);
        table.setSelectionForeground(Color.WHITE);

        table.setGridColor(UITheme.BORDER);
        table.setShowGrid(true);

        table.setAutoCreateRowSorter(true);

        // Center all table contents.
        DefaultTableCellRenderer centerRenderer =
            new DefaultTableCellRenderer();

        centerRenderer.setHorizontalAlignment(
            javax.swing.SwingConstants.CENTER
        );

        for (int i = 0; i < table.getColumnCount(); i++) {
            table.getColumnModel()
                .getColumn(i)
                .setCellRenderer(centerRenderer);
        }

        // Style table header.
        JTableHeader header = table.getTableHeader();

        header.setBackground(UITheme.PRIMARY);
        header.setForeground(Color.WHITE);
        header.setFont(UITheme.BUTTON_FONT);
        header.setPreferredSize(new Dimension(0, 40));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer headerRenderer =
            new DefaultTableCellRenderer();

        headerRenderer.setHorizontalAlignment(
            javax.swing.SwingConstants.CENTER
        );

        headerRenderer.setBackground(UITheme.PRIMARY);
        headerRenderer.setForeground(Color.WHITE);
        headerRenderer.setFont(UITheme.BUTTON_FONT);
        headerRenderer.setOpaque(true);

        header.setDefaultRenderer(headerRenderer);
    }

    // Reloads activity records.
    public void refresh() {

        try {

            List<ActivityRecord> records =
                activities.listActivities();

            tableModel.setActivities(records);

        } catch (RuntimeException e) {

            JOptionPane.showMessageDialog(
                this,
                "Could not load signature history: " + e.getMessage(),
                "History Error",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }
}
