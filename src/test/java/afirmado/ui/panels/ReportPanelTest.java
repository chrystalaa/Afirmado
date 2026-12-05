package afirmado.ui.panels;

import static org.junit.jupiter.api.Assertions.*;

import afirmado.core.verification.VerificationReport;
import afirmado.core.verification.VerificationResult;
import afirmado.persistence.repository.ReportRepository;
import afirmado.persistence.repository.SqlReportRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.*;

import java.lang.reflect.Field;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.Callable;
import java.util.concurrent.FutureTask;

/**
 * ReportPanelTest: Tests report history retrieval,
 * report selection, displayed information, and
 * export button states.
 *
 * Test Cases:
 * TC01 - Initialize with an empty report history.
 * TC02 - Automatically select the latest saved report.
 * TC03 - Display an older selected report.
 * TC04 - Display the appropriate verification outcome.
 * TC05 - Clear report selection without deleting history.
 * TC06 - Refresh the report history.
 * TC07 - Display incomplete report attributes.
 */
public class ReportPanelTest {

    private static final String DOCUMENT_HASH =
            "a".repeat(64);

    private static final Instant TIMESTAMP =
            Instant.parse("2026-12-05T01:00:00Z");

    @TempDir
    Path tempDirectory;

    private ReportRepository reportRepository;
    private ReportPanel panel;

    /**
     * Initializes an isolated report repository
     * and constructs the panel on the EDT.
     */
    @BeforeEach
    void setUp() throws Exception {

        reportRepository = new SqlReportRepository(
                tempDirectory.resolve("test-reports.db")
                        .toString()
        );

        panel = onEdt(() ->
                new ReportPanel(reportRepository));
    }

    /**
     * Creates a sample verification report for GUI testing.
     */
    private VerificationReport createReport(
            String documentName,
            VerificationResult result) {

        return new VerificationReport.Builder()
                .documentName(documentName)
                .algorithm("RSA")
                .keyId("test-key-001")
                .documentHash(DOCUMENT_HASH)
                .result(result)
                .description("Sample verification findings.")
                .timestamp(TIMESTAMP)
                .build();
    }

    @Test // 01
    void testInitializeEmptyReportHistory()
            throws Exception {

        onEdt(() -> {

            assertEquals(0, reportTable().getRowCount());
            assertEquals(-1, reportTable().getSelectedRow());

            assertEquals("", textField("documentNameField"));
            assertEquals("", textField("algorithmField"));
            assertEquals("", textField("keyIdField"));
            assertEquals("", textField("documentHashField"));
            assertEquals("", textField("timestampField"));

            assertEquals(
                    "No verification report available",
                    resultLabel().getText());

            assertFalse(exportButton().isEnabled());

            return null;
        });
    }

    @Test // 02
    void testAutomaticallySelectLatestReport()
            throws Exception {

        reportRepository.save(createReport(
                "first.txt",
                VerificationResult.VALID));

        reportRepository.save(createReport(
                "latest.txt",
                VerificationResult.INVALID));

        onEdt(() -> {

            // initialize the panel with existing stored reports
            panel = new ReportPanel(reportRepository);

            assertEquals(2, reportTable().getRowCount());
            assertEquals(0, reportTable().getSelectedRow());

            assertEquals(
                    "latest.txt",
                    textField("documentNameField"));

            assertEquals(
                    "Invalid Digital Signature",
                    resultLabel().getText());

            assertTrue(exportButton().isEnabled());

            return null;
        });
    }

    @Test // 03
    void testDisplayOlderSelectedReport()
            throws Exception {

        VerificationReport olderReport = createReport(
                "original.txt",
                VerificationResult.VALID);

        VerificationReport latestReport = createReport(
                "modified.txt",
                VerificationResult.INVALID);

        reportRepository.save(olderReport);
        reportRepository.save(latestReport);

        onEdt(() -> {

            panel.refreshHistory();

            // select the older report
            reportTable().setRowSelectionInterval(1, 1);

            assertEquals(
                    olderReport.getDocumentName(),
                    textField("documentNameField"));

            assertEquals(
                    olderReport.getAlgorithm(),
                    textField("algorithmField"));

            assertEquals(
                    olderReport.getKeyId(),
                    textField("keyIdField"));

            assertEquals(
                    olderReport.getDocumentHash(),
                    textField("documentHashField"));

            assertEquals(
                    olderReport.getDescription(),
                    field("descriptionArea", JTextArea.class)
                            .getText());

            String expectedTimestamp = DateTimeFormatter
                    .ofPattern("yyyy-MM-dd HH:mm:ss z")
                    .withZone(ZoneId.systemDefault())
                    .format(olderReport.getTimestamp());

            assertEquals(
                    expectedTimestamp,
                    textField("timestampField"));

            // ensure that exporting uses the selected report
            VerificationReport selectedReport =
                    field("currentReport",
                            VerificationReport.class);

            assertEquals(
                    olderReport.getDocumentName(),
                    selectedReport.getDocumentName());

            assertEquals(
                    olderReport.getResult(),
                    selectedReport.getResult());

            assertTrue(exportButton().isEnabled());

            return null;
        });
    }

    @Test // 04
    void testDisplayVerificationOutcomes()
            throws Exception {

        onEdt(() -> {

            panel.showReport(createReport(
                    "document.txt",
                    VerificationResult.VALID));

            assertEquals(
                    "Valid Digital Signature",
                    resultLabel().getText());

            panel.showReport(createReport(
                    "document.txt",
                    VerificationResult.INVALID));

            assertEquals(
                    "Invalid Digital Signature",
                    resultLabel().getText());

            panel.showReport(createReport(
                    "document.txt",
                    VerificationResult.ERROR));

            assertEquals(
                    "Verification Error",
                    resultLabel().getText());

            assertTrue(exportButton().isEnabled());

            return null;
        });
    }

    @Test // 05
    void testClearReportSelection()
            throws Exception {

        reportRepository.save(createReport(
                "document.txt",
                VerificationResult.VALID));

        onEdt(() -> {

            panel.refreshHistory();

            assertTrue(exportButton().isEnabled());

            // deselect the current report
            reportTable().clearSelection();

            assertEquals(-1, reportTable().getSelectedRow());

            assertEquals("", textField("documentNameField"));
            assertEquals("", textField("algorithmField"));
            assertEquals("", textField("keyIdField"));
            assertEquals("", textField("documentHashField"));
            assertEquals("", textField("timestampField"));

            assertEquals(
                    "",
                    field("descriptionArea", JTextArea.class)
                            .getText());

            assertNull(field(
                    "currentReport",
                    VerificationReport.class));

            assertFalse(exportButton().isEnabled());

            // clearing selection must not remove history rows
            assertEquals(1, reportTable().getRowCount());

            return null;
        });

        // confirm that the stored report was not deleted
        assertEquals(1, reportRepository.findAll().size());
    }

    @Test // 06
    void testRefreshReportHistory()
            throws Exception {

        reportRepository.save(createReport(
                "first.txt",
                VerificationResult.VALID));

        onEdt(() -> {

            panel.refreshHistory();

            assertEquals(1, reportTable().getRowCount());

            assertEquals(
                    "first.txt",
                    textField("documentNameField"));

            return null;
        });

        // simulate another completed verification
        reportRepository.save(createReport(
                "second.txt",
                VerificationResult.INVALID));

        onEdt(() -> {

            panel.refreshHistory();

            assertEquals(2, reportTable().getRowCount());
            assertEquals(0, reportTable().getSelectedRow());

            assertEquals(
                    "second.txt",
                    textField("documentNameField"));

            assertTrue(exportButton().isEnabled());

            return null;
        });
    }

    @Test // 07
    void testDisplayIncompleteReportAttributes()
            throws Exception {

        VerificationReport errorReport =
                new VerificationReport.Builder()
                        .documentName("document.txt")
                        .result(VerificationResult.ERROR)
                        .description("Verification failed.")
                        .timestamp(TIMESTAMP)
                        .build();

        reportRepository.save(errorReport);

        onEdt(() -> {

            panel.refreshHistory();

            assertEquals(
                    "Not available",
                    textField("algorithmField"));

            assertEquals(
                    "Not available",
                    textField("keyIdField"));

            assertEquals(
                    "Not available",
                    textField("documentHashField"));

            assertEquals(
                    "Verification Error",
                    resultLabel().getText());

            assertTrue(exportButton().isEnabled());

            return null;
        });
    }

    // helper methods

    /**
     * Retrieves a private component or attribute
     * from ReportPanel using Java Reflection.
     */
    private <T> T field(String name, Class<T> type)
            throws Exception {

        Field member = ReportPanel.class
                .getDeclaredField(name);

        member.setAccessible(true);

        return type.cast(member.get(panel));
    }

    /** Retrieves the report history table. */
    private JTable reportTable() throws Exception {
        return field("reportTable", JTable.class);
    }

    /** Retrieves the Export Report button. */
    private JButton exportButton() throws Exception {
        return field("exportButton", JButton.class);
    }

    /** Retrieves the verification result label. */
    private JLabel resultLabel() throws Exception {
        return field("resultLabel", JLabel.class);
    }

    /** Retrieves the displayed text of a report field. */
    private String textField(String name) throws Exception {
        return field(name, JTextField.class).getText();
    }

    /**
     * Executes a Swing operation on the Event Dispatch
     * Thread and returns its result.
     */
    private static <T> T onEdt(Callable<T> action)
            throws Exception {

        if (SwingUtilities.isEventDispatchThread()) {
            return action.call();
        }

        FutureTask<T> task = new FutureTask<>(action);

        SwingUtilities.invokeAndWait(task);

        return task.get();
    }
}