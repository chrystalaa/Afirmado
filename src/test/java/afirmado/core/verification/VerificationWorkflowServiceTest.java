package afirmado.core.verification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import afirmado.audit.ActivityManagement;
import afirmado.audit.ActivityRecord;
import afirmado.audit.ActivityStatus;
import afirmado.audit.ActivityType;
import afirmado.audit.AuditLogger;

import afirmado.core.document.DocumentManagement;
import afirmado.core.document.StoredDocument;
import afirmado.core.keymanagement.PublicKeyStorageService;

import afirmado.events.EventPublisher;

import afirmado.persistence.repository.SqlActivityRepository;
import afirmado.persistence.repository.SqlDocumentRepository;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;

import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * VerificationWorkflowServiceTest: Tests the integration
 * of document management, public-key loading, cryptographic
 * verification, and audit logging.
 *
 * Test Cases:
 * TC01 - Reject a nonexistent document.
 * TC02 - Reject an unsigned document.
 * TC03 - Reject a missing key alias.
 * TC04 - Reject an unsupported public key algorithm.
 * TC05 - Verify a valid stored signed document.
 * TC06 - Reject an incorrect public key.
 * TC07 - Record successful verification activity.
 * TC08 - Record unsuccessful verification activity.
 * TC09 - Prevent duplicate verification activity records.
 */
public class VerificationWorkflowServiceTest {

    private static final String KEY_ALIAS = "test-key";

    private static final byte[] DOCUMENT =
            "Original document content"
                .getBytes(StandardCharsets.UTF_8);

    @TempDir
    Path tempDirectory;

    private DocumentManagement documentManagement;
    private ActivityManagement activityManagement;
    private VerificationWorkflowService workflowService;

    private KeyPair keyPair;
    private byte[] signature;

    @BeforeEach
    void setUp() throws Exception {

        // initialize a temporary database
        String databasePath = tempDirectory
                .resolve("afirmado-test.db").toString();

        // initialize the shared event publisher
        EventPublisher eventPublisher = new EventPublisher();

        // initialize document management
        documentManagement = new DocumentManagement(
                new SqlDocumentRepository(databasePath),
                eventPublisher
        );

        // initialize activity management
        activityManagement = new ActivityManagement(
                new SqlActivityRepository(databasePath)
        );

        // register the actual audit logger
        AuditLogger auditLogger =
                new AuditLogger(activityManagement);

        eventPublisher.addListener(auditLogger);

        // initialize cryptographic verification
        VerificationService verificationService =
                new VerificationService(eventPublisher);

        // initialize the workflow with a temporary key loader
        workflowService = new VerificationWorkflowService(
                documentManagement,
                verificationService,
                (alias) ->
                    PublicKeyStorageService.loadKey(
                        Files.readAllBytes(
                            tempDirectory.resolve(alias + ".pub")
                        ),
                        "EC"
                    )
        );

        // generate an EC key pair
        KeyPairGenerator generator =
                KeyPairGenerator.getInstance("EC");

        generator.initialize(
                new ECGenParameterSpec("secp256r1"));

        keyPair = generator.generateKeyPair();

        // store the test public key in a temporary directory
        Files.write(
                tempDirectory.resolve(KEY_ALIAS + ".pub"),
                keyPair.getPublic().getEncoded()
        );

        // generate a valid digital signature
        Signature signer =
                Signature.getInstance("SHA256withECDSA");

        signer.initSign(keyPair.getPrivate());
        signer.update(DOCUMENT);

        signature = signer.sign();
    }

    /**
     * Retrieves verification activities associated
     * with a particular document.
     */
    private List<ActivityRecord> getVerificationActivities(
            long documentId) {

        return activityManagement
                .listActivitiesByDocument(documentId)
                .stream()
                .filter(record ->
                    record.activity() == ActivityType.VERIFICATION)
                .toList();
    }

    @Test // 01
    void testRejectNonexistentDocument() {

        assertThrows(
                IllegalArgumentException.class,
                () -> workflowService.verifyDocument(
                        Long.MAX_VALUE,
                        KEY_ALIAS)
        );
    }

    @Test // 02
    void testRejectUnsignedDocument() {

        StoredDocument stored =
                documentManagement.addDocument(DOCUMENT);

        assertThrows(
                IllegalStateException.class,
                () -> workflowService.verifyDocument(
                        stored.id(),
                        KEY_ALIAS)
        );
    }

    @Test // 03
    void testRejectMissingKeyAlias() {

        StoredDocument stored =
                documentManagement.addDocument(
                        DOCUMENT, signature);

        assertThrows(
                IllegalArgumentException.class,
                () -> workflowService.verifyDocument(
                        stored.id(),
                        "")
        );
    }

    @Test // 04
    void testRejectUnsupportedAlgorithm() throws Exception {

        // generate a key pair unsupported by Afirmado
        KeyPairGenerator generator =
                KeyPairGenerator.getInstance("Ed25519");

        KeyPair unsupportedKeyPair =
                generator.generateKeyPair();

        EventPublisher eventPublisher = new EventPublisher();

        VerificationService verificationService =
                new VerificationService(eventPublisher);

        // inject an unsupported public key
        VerificationWorkflowService unsupportedWorkflow =
                new VerificationWorkflowService(
                        documentManagement,
                        verificationService,
                        alias -> unsupportedKeyPair.getPublic()
                );

        StoredDocument stored =
                documentManagement.addDocument(
                        DOCUMENT, signature);

        assertThrows(
                IllegalArgumentException.class,
                () -> unsupportedWorkflow.verifyDocument(
                        stored.id(),
                        KEY_ALIAS)
        );
    }

    @Test // 05
    void testVerifyValidStoredDocument() throws Exception {

        StoredDocument stored =
                documentManagement.addDocument(
                        DOCUMENT, signature);

        VerificationReport report =
                workflowService.verifyDocument(
                        stored.id(),
                        KEY_ALIAS);

        assertEquals(
                VerificationResult.VALID,
                report.getResult());
        assertEquals(
                "ECDSA",
                report.getAlgorithm());
    }

    @Test // 06
    void testRejectIncorrectPublicKey() throws Exception {

        // generate another EC key pair
        KeyPairGenerator generator =
                KeyPairGenerator.getInstance("EC");

        generator.initialize(
                new ECGenParameterSpec("secp256r1"));

        KeyPair incorrectKeyPair =
                generator.generateKeyPair();

        String incorrectAlias = "incorrect-key";

        // store the incorrect public key
        Files.write(
                tempDirectory.resolve(incorrectAlias + ".pub"),
                incorrectKeyPair.getPublic().getEncoded()
        );

        StoredDocument stored =
                documentManagement.addDocument(
                        DOCUMENT, signature);

        VerificationReport report =
                workflowService.verifyDocument(
                        stored.id(),
                        incorrectAlias);

        assertEquals(
                VerificationResult.INVALID,
                report.getResult());
    }

    @Test // 07
    void testRecordSuccessfulVerification() throws Exception {

        StoredDocument stored =
                documentManagement.addDocument(
                        DOCUMENT, signature);

        workflowService.verifyDocument(
                stored.id(),
                KEY_ALIAS);

        List<ActivityRecord> records =
                getVerificationActivities(stored.id());

        assertEquals(1, records.size());

        assertEquals(
                ActivityStatus.SUCCESS,
                records.get(0).status());

        assertEquals(
                KEY_ALIAS,
                records.get(0).subject());

        assertEquals(
                "VALID",
                records.get(0).detail());
    }

    @Test // 08
    void testRecordUnsuccessfulVerification() throws Exception {

        byte[] modifiedDocument =
                "Modified document content"
                    .getBytes(StandardCharsets.UTF_8);

        StoredDocument stored =
                documentManagement.addDocument(
                        modifiedDocument, signature);

        VerificationReport report =
                workflowService.verifyDocument(
                        stored.id(),
                        KEY_ALIAS);

        assertEquals(
                VerificationResult.INVALID,
                report.getResult());

        List<ActivityRecord> records =
                getVerificationActivities(stored.id());

        assertEquals(1, records.size());

        assertEquals(
                ActivityStatus.FAILURE,
                records.get(0).status());

        assertEquals(
                "INVALID",
                records.get(0).detail());
    }

    @Test // 09
    void testNoDuplicateVerificationRecords() throws Exception {

        StoredDocument stored =
                documentManagement.addDocument(
                        DOCUMENT, signature);

        workflowService.verifyDocument(
                stored.id(),
                KEY_ALIAS);

        assertEquals(
                1,
                getVerificationActivities(stored.id()).size());

        workflowService.verifyDocument(
                stored.id(),
                KEY_ALIAS);

        assertEquals(
                2,
                getVerificationActivities(stored.id()).size());
    }
}