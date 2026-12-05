package afirmado.persistence.repository;

import static org.junit.jupiter.api.Assertions.*;

import afirmado.core.verification.VerificationReport;
import afirmado.core.verification.VerificationResult;

import java.nio.file.Path;
import java.time.Instant;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * SqlReportRepositoryTest: Tests persistent storage
 * and retrieval of verification reports using SQLite.
 *
 * TC01 - Retrieve an empty report history.
 * TC02 - Preserve all stored report attributes.
 * TC03 - Retrieve reports newest saved first.
 * TC04 - Store repeated verification attempts separately.
 * TC05 - Preserve reports after reopening the repository.
 * TC06 - Store an error report with incomplete metadata.
 */
class SqlReportRepositoryTest {

    private static final Instant TIMESTAMP =
            Instant.parse("2026-12-05T01:00:00Z");

    private static final String DOCUMENT_HASH =
            "a".repeat(64);

    @TempDir
    Path tempDirectory;

    private String databasePath;
    private ReportRepository repository;

    @BeforeEach
    void setUp() {

        // use an isolated temporary database for each test
        databasePath = tempDirectory
                .resolve("afirmado-test.db").toString();

        repository = new SqlReportRepository(databasePath);
    }

    /**
     * Creates a sample verification report for testing.
     */
    private VerificationReport createReport(
            String documentName,
            VerificationResult result) {

        return new VerificationReport.Builder()
                .documentName(documentName)
                .algorithm("RSA")
                .keyId("test-key")
                .documentHash(DOCUMENT_HASH)
                .result(result)
                .description("Sample verification findings.")
                .timestamp(TIMESTAMP)
                .build();
    }

    @Test // 01
    void testRetrieveEmptyReportHistory() {

        assertTrue(repository.findAll().isEmpty());
    }

    @Test // 02
    void testSaveAndRetrieveReport() {

        VerificationReport original =
                createReport(
                        "document.txt",
                        VerificationResult.VALID);

        repository.save(original);

        List<VerificationReport> reports =
                repository.findAll();

        assertEquals(1, reports.size());

        VerificationReport retrieved = reports.get(0);

        // ensure all report attributes are preserved
        assertEquals(
                original.getDocumentName(),
                retrieved.getDocumentName());

        assertEquals(
                original.getAlgorithm(),
                retrieved.getAlgorithm());

        assertEquals(
                original.getKeyId(),
                retrieved.getKeyId());

        assertEquals(
                original.getDocumentHash(),
                retrieved.getDocumentHash());

        assertEquals(
                original.getResult(),
                retrieved.getResult());

        assertEquals(
                original.getDescription(),
                retrieved.getDescription());

        assertEquals(
                original.getTimestamp(),
                retrieved.getTimestamp());
    }

    @Test // 03
    void testRetrieveReportsNewestFirst() {

        repository.save(createReport(
                "first.txt",
                VerificationResult.VALID));

        repository.save(createReport(
                "second.txt",
                VerificationResult.INVALID));

        List<VerificationReport> reports =
                repository.findAll();

        assertEquals(2, reports.size());

        assertEquals(
                "second.txt",
                reports.get(0).getDocumentName());

        assertEquals(
                "first.txt",
                reports.get(1).getDocumentName());
    }

    @Test // 04
    void testStoreRepeatedVerificationAttempts() {

        VerificationReport report =
                createReport(
                        "document.txt",
                        VerificationResult.VALID);

        // simulate two separate verification attempts
        repository.save(report);
        repository.save(report);

        assertEquals(2, repository.findAll().size());
    }

    @Test // 05
    void testReportsPersistAfterReopeningRepository() {

        repository.save(createReport(
                "document.txt",
                VerificationResult.VALID));

        // initialize another repository using the same database
        ReportRepository reopenedRepository =
                new SqlReportRepository(databasePath);

        List<VerificationReport> reports =
                reopenedRepository.findAll();

        assertEquals(1, reports.size());

        assertEquals(
                "document.txt",
                reports.get(0).getDocumentName());

        assertEquals(
                TIMESTAMP,
                reports.get(0).getTimestamp());
    }

    @Test // 06
    void testStoreErrorReportWithIncompleteMetadata() {

        VerificationReport errorReport =
                new VerificationReport.Builder()
                        .documentName("document.txt")
                        .result(VerificationResult.ERROR)
                        .description("Verification could not be completed.")
                        .timestamp(TIMESTAMP)
                        .build();

        repository.save(errorReport);

        List<VerificationReport> reports =
                repository.findAll();

        assertEquals(1, reports.size());

        VerificationReport retrieved = reports.get(0);

        assertEquals(
                VerificationResult.ERROR,
                retrieved.getResult());

        assertNull(retrieved.getAlgorithm());
        assertNull(retrieved.getKeyId());
        assertNull(retrieved.getDocumentHash());

        assertEquals(
                errorReport.getDescription(),
                retrieved.getDescription());
    }
}