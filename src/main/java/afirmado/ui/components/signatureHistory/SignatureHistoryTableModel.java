
package afirmado.ui.components.signatureHistory;

import afirmado.core.signature.ActivityRecord;

import javax.swing.table.AbstractTableModel;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

// Provides the data displayed in the Signature History table.
public class SignatureHistoryTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
        "Date",
        "Activity",
        "Status",
        "Document ID"
    };

    private static final DateTimeFormatter FORMATTER =
        DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a");

    private List<ActivityRecord> activities = new ArrayList<>();

    @Override
    public int getRowCount() {
        return activities.size();
    }

    @Override
    public int getColumnCount() {
        return COLUMNS.length;
    }

    @Override
    public String getColumnName(int column) {
        return COLUMNS[column];
    }

    @Override
    public Class<?> getColumnClass(int column) {
        return switch (column) {
            case 3 -> Long.class;
            default -> String.class;
        };
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {

        ActivityRecord record = activities.get(rowIndex);

        return switch (columnIndex) {

            case 0 -> record.timestamp().format(FORMATTER);

            case 1 -> formatActivity(record);

            case 2 -> formatStatus(record);

            case 3 -> record.documentId();

            default -> throw new IllegalArgumentException(
                "Unknown column: " + columnIndex
            );
        };
    }

    // Makes the activity name easier to read.
    private String formatActivity(ActivityRecord record) {
        return switch (record.activity()) {
            case SIGNING -> "Signing";
            case VERIFICATION -> "Verification";
        };
    }

    // Makes the activity status easier to read.
    private String formatStatus(ActivityRecord record) {
        return switch (record.status()) {
            case SUCCESS -> "Success";
            case FAILURE -> "Failure";
        };
    }

    // Replaces the current activity records.
    public void setActivities(List<ActivityRecord> activities) {
        this.activities = new ArrayList<>(activities);
        fireTableDataChanged();
    }

    // Returns an activity record using its model row index.
    public ActivityRecord getActivityAt(int rowIndex) {
        return activities.get(rowIndex);
    }
}
