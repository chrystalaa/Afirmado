package afirmado.ui.components.reports;

import static org.junit.jupiter.api.Assertions.*;

import afirmado.core.verification.VerificationReport;
import afirmado.core.verification.VerificationResult;

import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * ReportTableModelTest: Tests the representation and
 * retrieval of verification reports in the history table.
 *
 * Test Cases:
 * TC01 - Initialize an empty table model.
 * TC02 - Retrieve the correct column names.
 * TC03 - Display the correct report attributes.
 * TC04 - Retrieve a report using its model row index.
 * TC05 - Replace existing report history.
 * TC06 - Display unavailable signature algorithms.
 */
public class ReportTableModelTest {

    private static final Instant TIMESTAMP =
            Instant.parse("2026-12-05T01:00:00Z");

    private static final String DOCUMENT_HASH =
            "a".repeat(64);

    private ReportTableModel tableModel;

    @BeforeEach
    void setUp() {
        tableModel = new ReportTableModel();
    }

    /**
     * Creates a sample verification report for testing.
     */
    private VerificationReport createReport(
            String documentName,
            String algorithm,
            VerificationResult result) {

        return new VerificationReport.Builder()
                .documentName(documentName)
                .algorithm(algorithm)
                .keyId("test-key-001")
                .documentHash(DOCUMENT_HASH)
                .result(result)
                .description("Sample verification findings.")
                .timestamp(TIMESTAMP)
                .build();
    }

    @Test // 01
    void testInitializeEmptyTableModel() {

        assertEquals(0, tableModel.getRowCount());
        assertEquals(4, tableModel.getColumnCount());
    }

    @Test // 02
    void testColumnNames() {

        assertEquals("Document", tableModel.getColumnName(0));
        assertEquals("Algorithm", tableModel.getColumnName(1));
        assertEquals("Result", tableModel.getColumnName(2));
        assertEquals("Timestamp", tableModel.getColumnName(3));
    }

    @Test // 03
    void testDisplayReportAttributes() {

        VerificationReport report = createReport(
                "document.txt",
                "RSA",
                VerificationResult.VALID
        );

        tableModel.setReports(List.of(report));

        // format the expected timestamp using the local time zone
        String expectedTimestamp = DateTimeFormatter
                .ofPattern("yyyy-MM-dd HH:mm:ss")
                .withZone(ZoneId.systemDefault())
                .format(TIMESTAMP);

        assertEquals(1, tableModel.getRowCount());

        assertEquals(
                "document.txt",
                tableModel.getValueAt(0, 0));

        assertEquals(
                "RSA",
                tableModel.getValueAt(0, 1));

        assertEquals(
                "VALID",
                tableModel.getValueAt(0, 2));

        assertEquals(
                expectedTimestamp,
                tableModel.getValueAt(0, 3));
    }

    @Test // 04
    void testRetrieveReportAtRow() {

        VerificationReport firstReport = createReport(
                "first.txt",
                "RSA",
                VerificationResult.VALID
        );

        VerificationReport secondReport = createReport(
                "second.txt",
                "ECDSA",
                VerificationResult.INVALID
        );

        tableModel.setReports(
                List.of(firstReport, secondReport));

        assertSame(firstReport, tableModel.getReportAt(0));
        assertSame(secondReport, tableModel.getReportAt(1));
    }

    @Test // 05
    void testReplaceReportHistory() {

        VerificationReport oldReport = createReport(
                "old.txt",
                "RSA",
                VerificationResult.VALID
        );

        VerificationReport newReport = createReport(
                "new.txt",
                "ECDSA",
                VerificationResult.INVALID
        );

        tableModel.setReports(List.of(oldReport));

        // replace the existing report history
        tableModel.setReports(List.of(newReport));

        assertEquals(1, tableModel.getRowCount());

        assertSame(newReport, tableModel.getReportAt(0));

        // confirm that the table can also be emptied
        tableModel.setReports(List.of());

        assertEquals(0, tableModel.getRowCount());
    }

    @Test // 06
    void testDisplayUnavailableAlgorithm() {

        // ERROR reports may contain incomplete metadata
        VerificationReport errorReport =
                new VerificationReport.Builder()
                        .documentName("document.txt")
                        .result(VerificationResult.ERROR)
                        .description("Verification failed.")
                        .timestamp(TIMESTAMP)
                        .build();

        tableModel.setReports(List.of(errorReport));

        assertEquals(
                "N/A",
                tableModel.getValueAt(0, 1));

        assertEquals(
                "ERROR",
                tableModel.getValueAt(0, 2));
    }
}