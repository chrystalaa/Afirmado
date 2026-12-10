package afirmado.ui.components.reports;

import afirmado.core.verification.VerificationReport;

import javax.swing.table.AbstractTableModel;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * Adapts verification reports for display in the report history table.
 */
public class ReportTableModel extends AbstractTableModel {

    private static final String[] COLUMNS = {
        "Document",
        "Algorithm",
        "Result",
        "Timestamp"
    };

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
                    .withZone(ZoneId.systemDefault());

    private List<VerificationReport> reports = new ArrayList<>();

    @Override
    public int getRowCount() {
        return reports.size();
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
    public Object getValueAt(int row, int column) {

        VerificationReport report = reports.get(row);

        return switch (column) {

            case 0 -> report.getDocumentName();

            case 1 -> report.getAlgorithm() == null
                    ? "N/A"
                    : report.getAlgorithm();

            case 2 -> report.getResult().name();

            case 3 -> DATE_FORMAT.format(report.getTimestamp());

            default -> throw new IllegalArgumentException(
                    "Unknown column: " + column);
        };
    }

    /**
     * Replaces the displayed reports and refreshes the table.
     *
     * @param reports the reports to display
     */
    public void setReports(List<VerificationReport> reports) {

        this.reports = new ArrayList<>(reports);

        fireTableDataChanged();
    }

    /**
     * Retrieves the report at the specified model row.
     *
     * @param row the row index in the table model
     * @return the report at the given model row
     */
    public VerificationReport getReportAt(int row) {
        return reports.get(row);
    }
}