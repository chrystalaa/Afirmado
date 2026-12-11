
package afirmado.ui.panels;

import afirmado.core.document.DocumentManagement;
import afirmado.core.document.StoredDocument;
import afirmado.exceptions.document.DocumentStorageException;

import afirmado.ui.UITheme;
import afirmado.ui.components.documents.DocumentDetailsPanel;
import afirmado.ui.components.documents.DocumentTable;
import afirmado.ui.components.documents.DocumentTableModel;
import afirmado.ui.components.documents.DocumentToolbar;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dialog;
import java.awt.FlowLayout;
import java.awt.Window;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Optional;

import javax.swing.SwingUtilities;

/**
 * Displays stored documents and provides filtering, metadata viewing and deletion
 * controls.
 */
public class DocumentStoragePanel extends JPanel {

    private final DocumentManagement documents;

    private final DocumentTableModel tableModel;

    private final DocumentTable table;

    private final DocumentToolbar toolbar;

    private DocumentToolbar.Filter filter =
        DocumentToolbar.Filter.ALL;

    public DocumentStoragePanel(DocumentManagement documents) {

        this.documents = documents;
        this.tableModel = new DocumentTableModel(documents);
        this.table = new DocumentTable(tableModel);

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

        // Initialize table filter and styling.
        tableModel.setFilter(filter);
        table.centerTableContents();
        table.updateRenderers();

        // Initialize toolbar.
        toolbar = new DocumentToolbar(
            this::refresh,
            this::deleteSelected,
            selected -> {
                filter = selected;

                tableModel.setFilter(selected);

                table.centerTableContents();
                table.updateRenderers();

                refresh();
            }
        );

        // Configure table.
        JScrollPane tableScrollPane = new JScrollPane(table);

        tableScrollPane.setBorder(
            BorderFactory.createLineBorder(UITheme.BORDER)
        );

        tableScrollPane.getViewport()
            .setBackground(UITheme.SURFACE);

        // Open document details when the filename column is clicked
        // Or when a table row is double-clicked.
        table.addMouseListener(new MouseAdapter() {

            @Override
            public void mouseClicked(MouseEvent e) {

                int row = table.rowAtPoint(e.getPoint());
                int column = table.columnAtPoint(e.getPoint());

                if (row < 0) {
                    return;
                }

                if (e.getClickCount() == 2 ||
                    (column >= 0 &&
                     table.convertColumnIndexToModel(column)
                         == tableModel.getColumnCount() - 1)) {

                    table.setRowSelectionInterval(row, row);
                    openSelectedDocument();
                }
            }
        });

        // Main layout.
        JPanel tablePanel = new JPanel(new BorderLayout());

        tablePanel.setBackground(UITheme.SURFACE);
        tablePanel.setBorder(
            BorderFactory.createLineBorder(UITheme.BORDER)
        );

        tablePanel.add(tableScrollPane, BorderLayout.CENTER);

        add(toolbar, BorderLayout.NORTH);
        add(tablePanel, BorderLayout.CENTER);

        refresh();
    }

    /**
     * Reloads documents according to the selected filter.
     */
    public void refresh() {

        try {

            List<StoredDocument> list = switch (filter) {

                case ALL -> documents.listDocuments();

                case READY_FOR_SIGNING ->
                    documents.listReadyForSigning();

                case READY_FOR_VERIFICATION ->
                    documents.listReadyForVerification();
            };

            tableModel.setDocuments(list);

            table.clearSelection();

        } catch (DocumentStorageException e) {

            showError("Could not load documents", e);
        }
    }

    /**
     * Opens the metadata dialog for the selected document.
     */
    private void openSelectedDocument() {

        Optional<StoredDocument> selected =
            table.getSelectedDocument();

        selected.ifPresent(this::showDocumentDetails);
    }

    /**
     * Displays document information in a floating dialog.
     */
    private void showDocumentDetails(StoredDocument stored) {

        Window owner = SwingUtilities.getWindowAncestor(this);

        JDialog dialog = new JDialog(
            owner,
            "Document Details",
            Dialog.ModalityType.APPLICATION_MODAL
        );

        dialog.setDefaultCloseOperation(
            JDialog.DISPOSE_ON_CLOSE
        );

        dialog.setLayout(new BorderLayout());

        DocumentDetailsPanel details =
            new DocumentDetailsPanel();

        details.showDocument(stored, documents.getSignatures(stored.id()));

        JPanel footer = new JPanel(
            new FlowLayout(FlowLayout.RIGHT)
        );

        footer.setBackground(UITheme.SURFACE);

        footer.setBorder(BorderFactory.createEmptyBorder(
            0,
            UITheme.SPACING_MEDIUM,
            UITheme.SPACING_MEDIUM,
            UITheme.SPACING_MEDIUM
        ));

        JButton closeButton = new JButton("Close");

        styleDialogButton(closeButton, true);

        closeButton.addActionListener(e -> dialog.dispose());

        footer.add(closeButton);

        dialog.add(details, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);

        dialog.pack();
        dialog.setSize(480, 390);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);
    }

    /**
     * Deletes the currently selected document.
     */
    private void deleteSelected() {

        table.getSelectedDocument().ifPresent(stored -> {

            if (!confirmDelete(stored)) {
                return;
            }

            try {

                documents.removeDocument(stored.id());

                refresh();

            } catch (DocumentStorageException e) {

                showError("Could not delete the document", e);
            }
        });
    }

    /**
     * Displays a custom deletion confirmation dialog.
     */
    private boolean confirmDelete(StoredDocument stored) {

        Window owner = SwingUtilities.getWindowAncestor(this);

        JDialog dialog = new JDialog(
            owner,
            "Confirm Deletion",
            Dialog.ModalityType.APPLICATION_MODAL
        );

        dialog.setDefaultCloseOperation(
            JDialog.DISPOSE_ON_CLOSE
        );

        dialog.setLayout(new BorderLayout());

        JPanel content = new JPanel(new BorderLayout(
            0,
            UITheme.SPACING_MEDIUM
        ));

        content.setBackground(UITheme.SURFACE);

        content.setBorder(BorderFactory.createEmptyBorder(
            UITheme.SPACING_MEDIUM * 2,
            UITheme.SPACING_MEDIUM * 2,
            UITheme.SPACING_MEDIUM,
            UITheme.SPACING_MEDIUM * 2
        ));

        JLabel title = new JLabel("Delete Document?");

        title.setFont(UITheme.BUTTON_FONT);
        title.setForeground(UITheme.PRIMARY);

        JLabel message = new JLabel(
            "<html>Are you sure you want to delete document #"
            + stored.id()
            + "?<br>This action cannot be undone.</html>"
        );

        message.setFont(UITheme.BODY_FONT);
        message.setForeground(UITheme.TEXT);

        content.add(title, BorderLayout.NORTH);
        content.add(message, BorderLayout.CENTER);

        JPanel footer = new JPanel(
            new FlowLayout(FlowLayout.RIGHT)
        );

        footer.setBackground(UITheme.SURFACE);

        footer.setBorder(BorderFactory.createEmptyBorder(
            0,
            UITheme.SPACING_MEDIUM,
            UITheme.SPACING_MEDIUM,
            UITheme.SPACING_MEDIUM
        ));

        final boolean[] confirmed = { false };

        JButton cancelButton = new JButton("Cancel");
        JButton deleteButton = new JButton("Delete");

        styleDialogButton(cancelButton, false);
        styleDialogButton(deleteButton, true);

        deleteButton.setForeground(Color.WHITE);
        deleteButton.setBackground(UITheme.ERROR);

        cancelButton.addActionListener(e -> dialog.dispose());

        deleteButton.addActionListener(e -> {
            confirmed[0] = true;
            dialog.dispose();
        });

        footer.add(cancelButton);
        footer.add(deleteButton);

        dialog.add(content, BorderLayout.CENTER);
        dialog.add(footer, BorderLayout.SOUTH);

        dialog.pack();
        dialog.setSize(420, 200);
        dialog.setLocationRelativeTo(this);
        dialog.setVisible(true);

        return confirmed[0];
    }

    /**
     * Applies consistent styling to dialog buttons.
     */
    private void styleDialogButton(
            JButton button,
            boolean primary) {

        button.setFont(UITheme.BUTTON_FONT);
        button.setFocusPainted(false);
        button.setOpaque(true);

        button.setBorder(BorderFactory.createEmptyBorder(
            9, 18, 9, 18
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

            button.setForeground(UITheme.TEXT);
            button.setBackground(UITheme.SURFACE);

            button.setBorder(BorderFactory.createLineBorder(
                UITheme.BORDER
            ));
        }
    }

    /**
     * Displays an error message.
     */
    private void showError(String message, Exception e) {

        javax.swing.JOptionPane.showMessageDialog(
            this,
            message + ": " + e.getMessage(),
            "Error",
            javax.swing.JOptionPane.ERROR_MESSAGE
        );
    }
}




