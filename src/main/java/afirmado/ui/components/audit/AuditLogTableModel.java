
package afirmado.ui.components.audit;

import afirmado.audit.ActivityRecord;

import javax.swing.table.AbstractTableModel;

import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Adapts activity records for display in the audit log table.
 */
public class AuditLogTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
        "Date",
        "Activity",
        "Status",
        "Document ID",
        "Subject",
        "Details"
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
        return String.class;
    }

    @Override
    public Object getValueAt(int rowIndex, int columnIndex) {

        ActivityRecord record = activities.get(rowIndex);

        return switch (columnIndex) {

            case 0 -> record.timestamp().format(FORMATTER);

            case 1 -> formatActivity(record);

            case 2 -> formatStatus(record);

            case 3 -> record.documentId() == null
                ? "N/A"
                : String.valueOf(record.documentId());

            case 4 -> record.subject() == null ? "N/A" : record.subject();

            case 5 -> record.detail() == null ? "N/A" : record.detail();

            default -> throw new IllegalArgumentException(
                "Unknown column: " + columnIndex
            );
        };
    }

    private String formatActivity(ActivityRecord record) {
        return record.activity().displayName();
    }

    private String formatStatus(ActivityRecord record) {
        return record.status().toString();
    }
    
    public void setActivities(List<ActivityRecord> activities) {
        this.activities = new ArrayList<>(activities);
        fireTableDataChanged();
    }

    public ActivityRecord getActivityAt(int rowIndex) {
        return activities.get(rowIndex);
    }
}
