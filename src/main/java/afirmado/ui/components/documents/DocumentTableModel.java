
package afirmado.ui.components.documents;

import afirmado.core.document.Document;
import afirmado.core.document.DocumentManagement;
import afirmado.core.document.DocumentStatus;
import afirmado.core.document.StoredDocument;

import javax.swing.table.AbstractTableModel;

import java.util.ArrayList;
import java.util.List;

/**
 * Adapts stored documents for display in a filtered table, including signature-based
 * status.
 */
public class DocumentTableModel extends AbstractTableModel {

    private static final String[] ALL_COLUMNS = {
        "Date",
        "ID",
        "Status",
        "Size (bytes)",
        "Original File Name"
    };

    private static final String[] FILTERED_COLUMNS = {
        "Date",
        "ID",
        "Size (bytes)",
        "Original File Name"
    };

    private final DocumentManagement documents;

    private List<StoredDocument> rows = new ArrayList<>();

    private DocumentToolbar.Filter currentFilter =
        DocumentToolbar.Filter.ALL;

    /**
     * Connects the table model to document management.
     *
     * @param documents the document management service
     */
    public DocumentTableModel(DocumentManagement documents) {
        this.documents = documents;
    }

    /**
     * Updates the selected document filter.
     *
     * @param filter the document filter to apply
     */
    public void setFilter(DocumentToolbar.Filter filter) {
        if (filter == null || filter == currentFilter) {
            return;
        }

        this.currentFilter = filter;
        fireTableStructureChanged();
    }

    /**
     * Replaces all rows and refreshes the table.
     *
     * @param documents the stored documents to display
     */
    public void setDocuments(List<StoredDocument> documents) {

        this.rows = new ArrayList<>(documents);
        fireTableDataChanged();
    }

    /**
     * Returns a document using its model row index.
     *
     * @param modelRow the row index in the table model
     * @return the document at the given model row
     */
    public StoredDocument getDocumentAt(int modelRow) {
        return rows.get(modelRow);
    }

    /**
     * Returns the status based on stored signatures.
     *
     * @param modelRow the row index in the table model
     * @return the document's effective status
     */
    public DocumentStatus getDocumentStatus(int modelRow) {
        StoredDocument stored = rows.get(modelRow);

        boolean hasNewSignature =
            !documents.getSignatures(stored.id()).isEmpty();

        boolean hasLegacySignature =
            documents.hasLegacySignature(stored.id());

        return hasNewSignature || hasLegacySignature
            ? DocumentStatus.READY_FOR_VERIFICATION
            : DocumentStatus.READY_FOR_SIGNING;
    }

    /**
     * Returns the column names based on the selected filter.
     */
    private String[] getColumns() {

        return switch (currentFilter) {
            case ALL -> ALL_COLUMNS;
            case READY_FOR_VERIFICATION, READY_FOR_SIGNING ->
                FILTERED_COLUMNS;
        };
    }

    @Override
    public int getRowCount() {
        return rows.size();
    }

    @Override
    public int getColumnCount() {
        return getColumns().length;
    }

    @Override
    public String getColumnName(int column) {
        return getColumns()[column];
    }

    /**
     * Defines the data type of each column.
     */
    @Override
    public Class<?> getColumnClass(int column) {
        if (currentFilter == DocumentToolbar.Filter.ALL) {
            return switch (column) {
                case 1, 3 -> Long.class;
                default -> String.class;
            };
        }

        return switch (column) {
            case 1, 2 -> Long.class;
            default -> String.class;
        };
    }

    /**
     * Returns the value displayed in each table cell.
     */
    @Override
    public Object getValueAt(int row, int column) {
        StoredDocument stored = rows.get(row);
        Document document = stored.document();

        long size = document.getContent().length;

        return switch (currentFilter) {
            case ALL -> switch (column) {
                case 0 -> document.getCreatedAt()
                    .format(StatusStyle.DATE_TIME);
                case 1 -> stored.id();
                case 2 -> StatusStyle.label(getDocumentStatus(row));
                case 3 -> size;
                case 4 -> document.getOriginalName().orElse("Name unavailable");
                default -> throw new IllegalArgumentException(
                    "Unknown column " + column
                );
            };

            case READY_FOR_VERIFICATION, READY_FOR_SIGNING ->
                switch (column) {
                    case 0 -> document.getCreatedAt()
                        .format(StatusStyle.DATE_TIME);
                    case 1 -> stored.id();
                    case 2 -> size;
                    case 3 -> document.getOriginalName().orElse("Name unavailable");
                    default -> throw new IllegalArgumentException(
                        "Unknown column " + column
                    );
                };
        };
    }
}
