package afirmado.core.verification;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import afirmado.events.EventPublisher;
import afirmado.persistence.repository.ReportRepository;
import afirmado.persistence.repository.SqlReportRepository;

/**
 * VerificationReportIntegrationTest: Tests the integration
 * between cryptographic verification and persistent report storage.
 *
 * Test Cases:
 * TC01 - Automatically persist a valid verification report.
 * TC02 - Automatically persist an invalid verification report.
 * TC03 - Automatically persist a verification error report.
 * TC04 - Persist repeated verification attempts separately.
 */
public class VerificationReportIntegrationTest {

    private static final String DOCUMENT_NAME = "document.txt";
    private static final String KEY_ID = "test-key-001";

    private static final byte[] DOCUMENT =
            "Original document content"
                    .getBytes(StandardCharsets.UTF_8);

    @TempDir
    Path tempDirectory;

    private ReportRepository reportRepository;
    private VerificationService verificationService;

    private KeyPair rsaKeys;
    private byte[] rsaSignature;

    /**
     * Initializes an isolated database and cryptographic
     * dependencies before each test.
     */
    @BeforeEach
    void setUp() throws GeneralSecurityException {

        EventPublisher eventPublisher = new EventPublisher();

        // initialize report storage using a temporary database
        reportRepository = new SqlReportRepository(
                tempDirectory.resolve("test-reports.db").toString()
        );

        // initialize verification with persistent report storage
        verificationService = new VerificationService(
                eventPublisher,
                reportRepository
        );

        // generate RSA key pair
        KeyPairGenerator generator =
                KeyPairGenerator.getInstance("RSA");

        generator.initialize(2048);
        rsaKeys = generator.generateKeyPair();

        // generate signature independently of the signing service
        Signature signer = Signature.getInstance("SHA256withRSA");

        signer.initSign(rsaKeys.getPrivate());
        signer.update(DOCUMENT);

        rsaSignature = signer.sign();
    }

    @Test // 01
    void testPersistValidVerificationReport() {

        VerificationReport report = verificationService.verify(
                DOCUMENT_NAME,
                DOCUMENT,
                rsaSignature,
                rsaKeys.getPublic(),
                "RSA",
                KEY_ID
        );

        assertEquals(
                VerificationResult.VALID,
                report.getResult());

        List<VerificationReport> reports =
                reportRepository.findAll();

        assertEquals(1, reports.size());

        assertReportEquals(report, reports.get(0));
    }

    @Test // 02
    void testPersistInvalidVerificationReport() {

        byte[] modifiedDocument =
                "Modified document content"
                        .getBytes(StandardCharsets.UTF_8);

        VerificationReport report = verificationService.verify(
                DOCUMENT_NAME,
                modifiedDocument,
                rsaSignature,
                rsaKeys.getPublic(),
                "RSA",
                KEY_ID
        );

        assertEquals(
                VerificationResult.INVALID,
                report.getResult());

        List<VerificationReport> reports =
                reportRepository.findAll();

        assertEquals(1, reports.size());

        assertReportEquals(report, reports.get(0));
    }

    @Test // 03
    void testPersistVerificationErrorReport()
            throws GeneralSecurityException {

        // generate an incompatible EC public key
        KeyPairGenerator generator =
                KeyPairGenerator.getInstance("EC");

        generator.initialize(
                new ECGenParameterSpec("secp256r1"));

        KeyPair ecKeys = generator.generateKeyPair();

        // trigger a cryptographic error using an incompatible key
        VerificationReport report = verificationService.verify(
                DOCUMENT_NAME,
                DOCUMENT,
                rsaSignature,
                ecKeys.getPublic(),
                "RSA",
                KEY_ID
        );

        assertEquals(
                VerificationResult.ERROR,
                report.getResult());

        List<VerificationReport> reports =
                reportRepository.findAll();

        assertEquals(1, reports.size());

        assertReportEquals(report, reports.get(0));
    }

    @Test // 04
    void testPersistRepeatedVerificationAttempts() {

        VerificationReport firstReport = verificationService.verify(
                DOCUMENT_NAME,
                DOCUMENT,
                rsaSignature,
                rsaKeys.getPublic(),
                "RSA",
                KEY_ID
        );

        VerificationReport secondReport = verificationService.verify(
                DOCUMENT_NAME,
                DOCUMENT,
                rsaSignature,
                rsaKeys.getPublic(),
                "RSA",
                KEY_ID
        );

        List<VerificationReport> reports =
                reportRepository.findAll();

        // ensure that each attempt has a separate record
        assertEquals(2, reports.size());

        // ensure that the latest saved report appears first
        assertReportEquals(secondReport, reports.get(0));
        assertReportEquals(firstReport, reports.get(1));
    }

    /**
     * Ensures that all report attributes are preserved
     * after persistent storage and retrieval.
     *
     * @param expected the originally generated report
     * @param actual the retrieved report
     */
    private void assertReportEquals(
            VerificationReport expected,
            VerificationReport actual) {

        assertEquals(
                expected.getDocumentName(),
                actual.getDocumentName());

        assertEquals(
                expected.getAlgorithm(),
                actual.getAlgorithm());

        assertEquals(
                expected.getKeyId(),
                actual.getKeyId());

        assertEquals(
                expected.getDocumentHash(),
                actual.getDocumentHash());

        assertEquals(
                expected.getResult(),
                actual.getResult());

        assertEquals(
                expected.getDescription(),
                actual.getDescription());

        assertEquals(
                expected.getTimestamp(),
                actual.getTimestamp());
    }
}