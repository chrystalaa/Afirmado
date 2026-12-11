
package afirmado.ui.panels;

import afirmado.core.signature.SignatureRecord;
import afirmado.core.document.DocumentManagement;
import afirmado.events.EventPublisher;
import afirmado.ui.components.signing.SignatureExportDialog;
import java.io.File;
import java.io.IOException;
import afirmado.persistence.repository.SignatureRepository;
import afirmado.ui.UITheme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.JOptionPane;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * Displays persisted detached signatures and allows selected records to be deleted.
 */
public class SignatureStoragePanel extends JPanel {

    private final SignatureRepository signatures;
    private final DocumentManagement documents;
    private final EventPublisher events;
    private List<SignatureRecord> displayedRecords = List.of();

    private final DefaultTableModel tableModel =
        new DefaultTableModel(
            new Object[]{
                "Document ID",
                "Key Alias",
                "Signature Size",
                "Date Signed"
            },
            0
        ) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }

            @Override
            public Class<?> getColumnClass(int column) {
                return column == 0 ? Long.class : String.class;
            }
        };

    private final JTable table = new JTable(tableModel);

    private final JButton deleteButton = new JButton("Delete");
    private final JButton exportButton = new JButton("Export Signature");

    private static final DateTimeFormatter DATE_FORMAT =
        DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a");

    public SignatureStoragePanel(SignatureRepository signatures) {

        this(signatures, null, new EventPublisher());
    }

    public SignatureStoragePanel(SignatureRepository signatures, DocumentManagement documents,
            EventPublisher events) {
        this.signatures = signatures;
        this.documents = documents;
        this.events = events;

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

        // Configure table scroll pane.
        JScrollPane scrollPane = new JScrollPane(table);

        scrollPane.setBorder(
            BorderFactory.createLineBorder(UITheme.BORDER)
        );

        scrollPane.getViewport()
            .setBackground(UITheme.SURFACE);

        // Enable Delete only when a row is selected.
        table.getSelectionModel().addListSelectionListener(e -> {

            if (!e.getValueIsAdjusting()) {
                deleteButton.setEnabled(table.getSelectedRow() >= 0);
                exportButton.setEnabled(table.getSelectedRow() >= 0);
            }
        });

        add(toolbar, BorderLayout.NORTH);
        add(scrollPane, BorderLayout.CENTER);

        refresh();
    }

    /**
     * Creates the Signature Storage toolbar.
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

        JLabel title = new JLabel("Signature Storage");

        title.setFont(UITheme.BUTTON_FONT);
        title.setForeground(UITheme.TEXT);

        JPanel actions = new JPanel(
            new FlowLayout(FlowLayout.RIGHT, 8, 0)
        );

        actions.setBackground(UITheme.SURFACE);

        JButton refreshButton = new JButton("Refresh");

        styleButton(refreshButton, true);
        styleButton(exportButton, true);
        exportButton.setEnabled(false);
        exportButton.addActionListener(e -> exportSelected());
        styleButton(deleteButton, false);

        deleteButton.setEnabled(false);

        refreshButton.addActionListener(e -> refresh());
        deleteButton.addActionListener(e -> deleteSelected());

        actions.add(refreshButton);
        actions.add(exportButton);
        actions.add(deleteButton);

        toolbar.add(title, BorderLayout.WEST);
        toolbar.add(actions, BorderLayout.EAST);

        return toolbar;
    }

    /**
     * Applies consistent table styling.
     */
    private void styleTable() {

        table.setFillsViewportHeight(true);

        table.setSelectionMode(
            ListSelectionModel.SINGLE_SELECTION
        );

        table.setRowHeight(44);

        table.setBackground(UITheme.SURFACE);
        table.setForeground(UITheme.TEXT);
        table.setFont(UITheme.BODY_FONT);

        table.setSelectionBackground(UITheme.ACCENT);
        table.setSelectionForeground(Color.WHITE);

        table.setGridColor(UITheme.BORDER);
        table.setShowGrid(true);
        table.setShowVerticalLines(false);
        table.setIntercellSpacing(new Dimension(0, 1));

        table.setAutoCreateRowSorter(true);

        // Center table contents.
        DefaultTableCellRenderer centerRenderer =
            new DefaultTableCellRenderer();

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
     * Styles toolbar buttons.
     */
    private void styleButton(
            JButton button,
            boolean primary) {

        button.setFont(UITheme.BUTTON_FONT);
        button.setFocusPainted(false);
        button.setOpaque(true);

        button.setBorder(BorderFactory.createEmptyBorder(
            9, 16, 9, 16
        ));

        button.setCursor(
            new java.awt.Cursor(
                java.awt.Cursor.HAND_CURSOR
            )
        );

        if (primary) {

            button.setForeground(Color.WHITE);
            button.setBackground(UITheme.ACCENT);
            button.setBorderPainted(false);

        } else {

            button.setForeground(UITheme.ERROR);
            button.setBackground(UITheme.SURFACE);

            button.setBorder(BorderFactory.createLineBorder(
                UITheme.BORDER
            ));
        }
    }

    /**
     * Reloads signature records.
     */
    public void refresh() {

        try {

            List<SignatureRecord> records =
                signatures.findAll();

            displayedRecords = List.copyOf(records);
            tableModel.setRowCount(0);

            for (SignatureRecord record : records) {

                tableModel.addRow(new Object[]{
                    record.documentId(),
                    record.keyAlias(),
                    record.signature().length + " bytes",
                    record.signedAt().format(DATE_FORMAT)
                });
            }

            table.clearSelection();
            deleteButton.setEnabled(false);
            exportButton.setEnabled(false);

        } catch (RuntimeException e) {

            JOptionPane.showMessageDialog(
                this,
                "Could not load signatures: " + e.getMessage(),
                "Signature Storage Error",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }

    /** Exports the selected stored signature without accessing a private key. */
    private void exportSelected() {
        int row = table.getSelectedRow();
        if (row < 0) return;
        SignatureRecord record = displayedRecords.get(table.convertRowIndexToModel(row));
        try {
            String baseName = documents == null ? "document-" + record.documentId()
                    : documents.getDocument(record.documentId())
                        .flatMap(stored -> stored.document().getOriginalName())
                        .orElse("document-" + record.documentId());
            if (SignatureExportDialog.export(this, baseName,
                    new File(System.getProperty("user.home")), record.signature(),
                    record.documentId(), events)) {
                JOptionPane.showMessageDialog(this, "Signature exported successfully.");
            }
        } catch (IOException | RuntimeException e) {
            JOptionPane.showMessageDialog(this, "Could not export signature: " + e.getMessage(),
                    "Export Failed", JOptionPane.ERROR_MESSAGE);
        }
    }

    /**
     * Deletes the selected signature record.
     */
    private void deleteSelected() {

        int selectedRow = table.getSelectedRow();

        if (selectedRow < 0) {
            return;
        }

        // Convert view row to model row in case sorting is active.
        int modelRow = table.convertRowIndexToModel(selectedRow);

        long documentId = (Long) tableModel.getValueAt(modelRow, 0);

        int choice = JOptionPane.showConfirmDialog(
            this,
            "Delete the signature record for document #"
                + documentId + "?",
            "Confirm Deletion",
            JOptionPane.YES_NO_OPTION,
            JOptionPane.WARNING_MESSAGE
        );

        if (choice != JOptionPane.YES_OPTION) {
            return;
        }

        try {

            boolean deleted = signatures.deleteByDocumentId(documentId);

            if (deleted) {
                refresh();
            } else {
                JOptionPane.showMessageDialog(
                    this,
                    "No signature record was found for document #"
                        + documentId + ".",
                    "Deletion Failed",
                    JOptionPane.WARNING_MESSAGE
                );
            }

        } catch (RuntimeException e) {

            JOptionPane.showMessageDialog(
                this,
                "Could not delete signature: " + e.getMessage(),
                "Signature Storage Error",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }
}

