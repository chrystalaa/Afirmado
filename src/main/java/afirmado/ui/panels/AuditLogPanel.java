
package afirmado.ui.panels;

import afirmado.audit.ActivityManagement;
import afirmado.audit.ActivityRecord;
import afirmado.ui.UITheme;
import afirmado.ui.components.audit.AuditLogTableModel;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.JOptionPane;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * Displays and refreshes the history of recorded application activities.
 */
public class AuditLogPanel extends JPanel {

    private final ActivityManagement activities;

    private final AuditLogTableModel tableModel =
        new AuditLogTableModel();

    private final JTable table =
        new JTable(tableModel);

    public AuditLogPanel(ActivityManagement activities) {

        this.activities = activities;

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

        // Configure table appearance.
        styleTable();

        // Configure toolbar.
        JPanel toolbar = createToolbar();

        // Configure scroll pane.
        JScrollPane scrollPane = new JScrollPane(table);

        scrollPane.setBorder(
            BorderFactory.createLineBorder(UITheme.BORDER)
        );

        scrollPane.getViewport()
            .setBackground(UITheme.SURFACE);

        // Main table container.
        JPanel tablePanel = new JPanel(new BorderLayout());

        tablePanel.setBackground(UITheme.SURFACE);

        tablePanel.setBorder(
            BorderFactory.createLineBorder(UITheme.BORDER)
        );

        tablePanel.add(scrollPane, BorderLayout.CENTER);

        add(toolbar, BorderLayout.NORTH);
        add(tablePanel, BorderLayout.CENTER);

        refresh();
    }

    /**
     * Creates the Audit Logs toolbar.
     */
    private JPanel createToolbar() {

        JPanel toolbar = new JPanel(new BorderLayout());

        toolbar.setBackground(UITheme.SURFACE);

        toolbar.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(
                0, 0, 1, 0, UITheme.BORDER
            ),
            BorderFactory.createEmptyBorder(
                UITheme.SPACING_SMALL,
                UITheme.SPACING_MEDIUM,
                UITheme.SPACING_SMALL,
                UITheme.SPACING_MEDIUM
            )
        ));

        JLabel title = new JLabel("Audit Logs");

        title.setFont(UITheme.BUTTON_FONT);
        title.setForeground(UITheme.TEXT);

        JButton refreshButton = new JButton("Refresh");

        styleRefreshButton(refreshButton);

        refreshButton.addActionListener(e -> refresh());

        JPanel actions = new JPanel(
            new FlowLayout(FlowLayout.RIGHT, 8, 0)
        );

        actions.setBackground(UITheme.SURFACE);
        JButton detailsButton = new JButton("View Details");
        styleRefreshButton(detailsButton);
        detailsButton.setEnabled(false);
        detailsButton.addActionListener(e -> showSelectedActivity());
        table.getSelectionModel().addListSelectionListener(e ->
            detailsButton.setEnabled(table.getSelectedRow() >= 0));

        actions.add(detailsButton);
        actions.add(refreshButton);

        toolbar.add(title, BorderLayout.WEST);
        toolbar.add(actions, BorderLayout.EAST);

        return toolbar;
    }

    /**
     * Applies consistent styling to the table.
     */
    private void styleTable() {

        table.setFillsViewportHeight(true);

        table.setRowHeight(44);

        table.setBackground(UITheme.SURFACE);
        table.setForeground(UITheme.TEXT);
        table.setFont(UITheme.BODY_FONT);

        table.setSelectionBackground(UITheme.ACCENT);
        table.setSelectionForeground(Color.WHITE);

        table.setGridColor(UITheme.BORDER);
        table.setShowGrid(true);
        table.setShowVerticalLines(false);

        table.setAutoCreateRowSorter(true);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);

        int[] widths = {220, 200, 105, 115, 195, 460};
        for (int i = 0; i < widths.length; i++) {
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }

        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2
                        && javax.swing.SwingUtilities.isLeftMouseButton(e)
                        && table.rowAtPoint(e.getPoint()) >= 0) {
                    showSelectedActivity();
                }
            }
        });

        // Center table contents.
        DefaultTableCellRenderer centerRenderer =
            new DefaultTableCellRenderer();

        centerRenderer.putClientProperty("html.disable", Boolean.TRUE);
        centerRenderer.setHorizontalAlignment(
            SwingConstants.CENTER
        );

        centerRenderer.setBorder(
            BorderFactory.createEmptyBorder(0, 10, 0, 10)
        );

        for (int i = 0; i < table.getColumnCount(); i++) {

            table.getColumnModel()
                .getColumn(i)
                .setCellRenderer(centerRenderer);
        }

        // Style table header.
        JTableHeader header = table.getTableHeader();

        header.setBackground(UITheme.SURFACE);
        header.setForeground(UITheme.TEXT);
        header.setFont(UITheme.BUTTON_FONT);

        header.setPreferredSize(new Dimension(0, 46));
        header.setReorderingAllowed(false);

        header.setBorder(BorderFactory.createMatteBorder(
            0, 0, 1, 0, UITheme.BORDER
        ));

        DefaultTableCellRenderer headerRenderer =
            new DefaultTableCellRenderer();

        headerRenderer.setHorizontalAlignment(
            SwingConstants.CENTER
        );

        headerRenderer.setBackground(UITheme.SURFACE);
        headerRenderer.setForeground(UITheme.TEXT);
        headerRenderer.setFont(UITheme.BUTTON_FONT);
        headerRenderer.setOpaque(true);

        headerRenderer.setBorder(
            BorderFactory.createEmptyBorder(0, 10, 0, 10)
        );

        header.setDefaultRenderer(headerRenderer);
    }

    /**
     * Displays all values for the selected record, including long details.
     */
    private void showSelectedActivity() {
        int selected = table.getSelectedRow();
        if (selected < 0) {
            return;
        }

        int modelRow = table.convertRowIndexToModel(selected);
        StringBuilder details = new StringBuilder();
        for (int column = 0; column < tableModel.getColumnCount(); column++) {
            details.append(tableModel.getColumnName(column))
                .append(": ")
                .append(tableModel.getValueAt(modelRow, column))
                .append("\n\n");
        }

        JTextArea text = new JTextArea(details.toString(), 12, 48);
        text.setEditable(false);
        text.setLineWrap(true);
        text.setWrapStyleWord(true);
        text.setFont(UITheme.BODY_FONT);
        text.setCaretPosition(0);

        JOptionPane.showMessageDialog(this, new JScrollPane(text),
            "Audit Log Details", JOptionPane.PLAIN_MESSAGE);
    }

    /**
     * Styles the Refresh button.
     */
    private void styleRefreshButton(JButton button) {

        button.setFont(UITheme.BUTTON_FONT);

        button.setForeground(Color.WHITE);
        button.setBackground(UITheme.ACCENT);

        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setBorderPainted(false);

        button.setBorder(BorderFactory.createEmptyBorder(
            9, 16, 9, 16
        ));

        button.setCursor(
            new java.awt.Cursor(
                java.awt.Cursor.HAND_CURSOR
            )
        );
    }

    /**
     * Reloads activity records from ActivityManagement.
     */
    public void refresh() {

        try {

            List<ActivityRecord> records =
                activities.listActivities();

            tableModel.setActivities(records);

        } catch (RuntimeException e) {

            JOptionPane.showMessageDialog(
                this,
                "Could not load audit logs: " + e.getMessage(),
                "Audit Log Error",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }
}
