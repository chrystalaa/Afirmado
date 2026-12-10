package afirmado.core.verification;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * ReportExportServiceTest: Tests the formatting and
 * exporting of verification reports as plain text files.
 *
 * Test Cases:
 * TC01 - Format a valid verification report.
 * TC02 - Format an invalid verification report.
 * TC03 - Format an error report with missing attributes.
 * TC04 - Export a report to a text file.
 * TC05 - Preserve the original verification timestamp.
 * TC06 - Reject an invalid export destination.
 * TC07 - Reject a null verification report.
 */
public class ReportExportServiceTest {

    private static final String DOCUMENT_NAME = "document.txt";
    private static final String KEY_ID = "test-key-001";
    private static final String DOCUMENT_HASH = "a".repeat(64);

    private static final Instant TIMESTAMP =
            Instant.parse("2026-12-05T01:00:00Z");

    @TempDir
    Path tempDirectory;

    private ReportExportService exportService;

    @BeforeEach
    void setUp() {
        exportService = new ReportExportService();
    }

    /**
     * Creates a sample verification report independently
     * of cryptographic verification.
     */
    private VerificationReport createReport(
            VerificationResult result,
            String description) {

        return new VerificationReport.Builder()
                .documentName(DOCUMENT_NAME)
                .algorithm("RSA")
                .keyId(KEY_ID)
                .documentHash(DOCUMENT_HASH)
                .result(result)
                .description(description)
                .timestamp(TIMESTAMP)
                .build();
    }

    @Test // 01
    void testFormatValidReport() {

        VerificationReport report = createReport(
                VerificationResult.VALID,
                "Digital signature is valid."
        );

        String formattedReport = exportService.format(report);

        // verify that all report attributes are included
        assertTrue(formattedReport.contains("AFIRMADO"));

        assertTrue(formattedReport.contains(
                "Digital Signature Verification Report"));

        assertTrue(formattedReport.contains("Result: VALID"));

        assertTrue(formattedReport.contains(
                "Document: " + DOCUMENT_NAME));

        assertTrue(formattedReport.contains("Algorithm: RSA"));

        assertTrue(formattedReport.contains(
                "Key Alias: " + KEY_ID));

        assertTrue(formattedReport.contains(
                "Document Hash (SHA-256): " + DOCUMENT_HASH));

        assertTrue(formattedReport.contains(
                "Timestamp: " + TIMESTAMP));

        assertTrue(formattedReport.contains(
                "VERIFICATION FINDINGS"));

        assertTrue(formattedReport.contains(
                report.getDescription()));
    }

    @Test // 02
    void testFormatInvalidReport() {

        VerificationReport report = createReport(
                VerificationResult.INVALID,
                "Digital signature does not match."
        );

        String formattedReport = exportService.format(report);

        assertTrue(formattedReport.contains("Result: INVALID"));

        assertTrue(formattedReport.contains(
                report.getDescription()));
    }

    @Test // 03
    void testFormatErrorReportWithMissingAttributes() {

        // ERROR reports may have incomplete metadata
        VerificationReport report =
                new VerificationReport.Builder()
                        .documentName(DOCUMENT_NAME)
                        .result(VerificationResult.ERROR)
                        .description("Verification failed.")
                        .timestamp(TIMESTAMP)
                        .build();

        String formattedReport = exportService.format(report);

        assertTrue(formattedReport.contains("Result: ERROR"));

        assertTrue(formattedReport.contains(
                "Algorithm: Not available"));

        assertTrue(formattedReport.contains(
                "Key Alias: Not available"));

        assertTrue(formattedReport.contains(
                "Document Hash (SHA-256): Not available"));

        assertTrue(formattedReport.contains(
                report.getDescription()));
    }

    @Test // 04
    void testExportReportToTextFile() throws IOException {

        VerificationReport report = createReport(
                VerificationResult.VALID,
                "Digital signature is valid."
        );

        Path outputPath =
                tempDirectory.resolve("verification-report.txt");

        exportService.export(report, outputPath);

        // ensure that the report file was created
        assertTrue(Files.isRegularFile(outputPath));

        // ensure that the exported content matches the formatted report
        assertEquals(
                exportService.format(report),
                Files.readString(outputPath));
    }

    @Test // 05
    void testPreserveOriginalVerificationTimestamp()
            throws IOException {

        VerificationReport historicalReport = createReport(
                VerificationResult.VALID,
                "Digital signature is valid."
        );

        Path outputPath =
                tempDirectory.resolve("historical-report.txt");

        exportService.export(historicalReport, outputPath);

        String exportedContent = Files.readString(outputPath);

        // exporting must preserve the original verification time
        assertTrue(exportedContent.contains(
                "Timestamp: " + TIMESTAMP));

        assertEquals(
                TIMESTAMP,
                historicalReport.getTimestamp());
    }

    @Test // 06
    void testRejectInvalidExportDestination() {

        VerificationReport report = createReport(
                VerificationResult.VALID,
                "Digital signature is valid."
        );

        // parent directory does not exist
        Path invalidPath = tempDirectory
                .resolve("nonexistent")
                .resolve("report.txt");

        assertThrows(
                IOException.class,
                () -> exportService.export(report, invalidPath));

        assertFalse(Files.exists(invalidPath));
    }

    @Test // 07
    void testRejectNullReport() {

        NullPointerException exception = assertThrows(
                NullPointerException.class,
                () -> exportService.format(null));

        assertEquals(
                "Report is required.",
                exception.getMessage());
    }
}