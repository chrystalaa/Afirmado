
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
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSplitPane;

import java.awt.BorderLayout;
import java.util.List;
import java.util.Optional;

// displays stored signed and unsigned documents
public class DocumentPanel extends JPanel {

    private final DocumentManagement documents;

    private final DocumentTableModel tableModel;
    private final DocumentTable table;
    private final DocumentDetailsPanel details;

    private final DocumentToolbar toolbar;

    private DocumentToolbar.Filter filter =
        DocumentToolbar.Filter.ALL;

    public DocumentPanel(DocumentManagement documents) {

        this.documents = documents;

        // initialize components that depend on document management
        this.tableModel = new DocumentTableModel(documents);
        this.table = new DocumentTable(tableModel);
        this.details = new DocumentDetailsPanel(documents);

        // main panel appearance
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

        // initialize the default table filter
        tableModel.setFilter(filter);
        table.centerTableContents();
        table.updateRenderers();

        // initialize toolbar and its actions
        toolbar = new DocumentToolbar(
            this::refresh,
            this::deleteSelected,
            selected -> {
                filter = selected;

                tableModel.setFilter(selected);

                // reapply table styling after changing its structure
                table.centerTableContents();
                table.updateRenderers();

                refresh();
            }
        );

        // update details when a document is selected
        table.onSelectionChanged(this::showSelection);

        // configure table scroll pane
        JScrollPane tableScrollPane = new JScrollPane(table);

        tableScrollPane.setBorder(
            BorderFactory.createLineBorder(UITheme.BORDER)
        );

        tableScrollPane.getViewport().setBackground(UITheme.SURFACE);

        // documents table and details panel
        JSplitPane split = new JSplitPane(
            JSplitPane.HORIZONTAL_SPLIT,
            tableScrollPane,
            details
        );

        split.setResizeWeight(0.7);
        split.setBorder(null);
        split.setBackground(UITheme.BACKGROUND);
        split.setDividerSize(8);

        add(toolbar, BorderLayout.NORTH);
        add(split, BorderLayout.CENTER);

        refresh();
    }

    // reloads documents according to the selected filter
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

            // clear the previous selection and details
            table.clearSelection();
            showSelection(Optional.empty());

        } catch (DocumentStorageException e) {
            showError("Could not load documents", e);
        }
    }

    // updates the details panel and delete button
    private void showSelection(Optional<StoredDocument> selected) {

        toolbar.setDeleteEnabled(selected.isPresent());

        selected.ifPresentOrElse(
            details::showDocument,
            details::clear
        );
    }

    // deletes the currently selected document
    private void deleteSelected() {

        table.getSelectedDocument().ifPresent(stored -> {

            int choice = JOptionPane.showConfirmDialog(
                this,
                "Delete document #" + stored.id() + "?",
                "Confirm delete",
                JOptionPane.YES_NO_OPTION,
                JOptionPane.WARNING_MESSAGE
            );

            if (choice != JOptionPane.YES_OPTION) {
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

    // displays an error message
    private void showError(String message, Exception e) {

        JOptionPane.showMessageDialog(
            this,
            message + ": " + e.getMessage(),
            "Error",
            JOptionPane.ERROR_MESSAGE
        );
    }
}
