package afirmado.core.verification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;

import afirmado.audit.ActivityManagement;
import afirmado.audit.ActivityRecord;
import afirmado.audit.ActivityStatus;
import afirmado.audit.ActivityType;
import afirmado.audit.AuditLogger;

import afirmado.core.document.DocumentManagement;
import afirmado.core.document.StoredDocument;
import afirmado.core.keymanagement.PublicKeyStorageService;
import afirmado.core.keymanagement.KeyManagementService;

import afirmado.events.EventPublisher;

import afirmado.persistence.repository.SqlActivityRepository;
import afirmado.persistence.repository.SqlDocumentRepository;
import afirmado.persistence.repository.SqlSignatureRepository;

import afirmado.core.signature.SignatureRecord;

import java.time.LocalDateTime;

import afirmado.exceptions.verification.VerificationException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.NoSuchFileException;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.security.PrivateKey;

import java.util.UUID;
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
 * TC01 - Reject a nonexistent stored document in the database.
 * TC02 - Reject an unsigned document.
 * TC03 - Reject a missing key alias.
 * TC04 - Reject an unsupported public key algorithm.
 * TC05 - Verify a valid stored signed document.
 * TC06 - Reject an incorrect public key.
 * TC07 - Record successful verification activity.
 * TC08 - Record unsuccessful verification activity.
 * TC09 - Record each verification attempt exactly once.
 * TC10 - Automatically select the RSA signature strategy.
 * TC11 - Verify a valid external document and signature.
 * TC12 - Reject a modified external document.
 * TC13 - Reject a nonexistent document file in the file system.
 * TC14 - Reject a nonexistent signature file.
 * TC15 - Reject a nonexistent key alias.
 * TC16 - Reject an empty signature file.
 * TC17 - Verify using an actual stored RSA key pair.
 * TC18 - Verify using an actual stored ECDSA key pair.
 * TC19 - Verify a document with multiple stored signatures.
 * TC20 - Reject a key alias without a corresponding signature.
 */
public class VerificationWorkflowServiceTest {

    private static final Path KEYSTORE_DIRECTORY = Path.of("src/main/java/afirmado/persistence/keystore");

    private static final String KEY_ALIAS = "test-key";

    private static final byte[] DOCUMENT =
            "Original document content"
                .getBytes(StandardCharsets.UTF_8);

    private static final PublicKeyStorageService pubStorage = new PublicKeyStorageService();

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
        String databasePath = tempDirectory.resolve("afirmado-test.db").toString();

        // initialize the shared event publisher
        EventPublisher eventPublisher = new EventPublisher();

        // initialize document management
        documentManagement = new DocumentManagement(
                new SqlDocumentRepository(databasePath),
                new SqlSignatureRepository(databasePath),
                eventPublisher
        );

        // initialize activity management
        activityManagement = new ActivityManagement(
                new SqlActivityRepository(databasePath)
        );

        // register the actual audit logger
        AuditLogger auditLogger = new AuditLogger(activityManagement);
        eventPublisher.addListener(auditLogger);

        // initialize cryptographic verification
        VerificationService verificationService = new VerificationService(eventPublisher);

        // initialize the workflow with a temporary key loader
        workflowService = new VerificationWorkflowService(
                documentManagement,
                verificationService,
                (alias) ->
                    pubStorage.loadKey(
                        Files.readAllBytes(
                            tempDirectory.resolve(alias + ".pub")
                        )
                    )
        );

        // generate an EC key pair
        KeyPairGenerator generator =
                KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"));
        keyPair = generator.generateKeyPair();

        // store the test public key in a temporary directory
        Files.write(
                tempDirectory.resolve(KEY_ALIAS + ".pub"),
                keyPair.getPublic().getEncoded()
        );

        // generate a valid digital signature
        Signature signer = Signature.getInstance("SHA256withECDSA");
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

    /**
     * Tests verification using actual internally stored keys
     * and the default public key retrieval mechanism.
     */
    private void testActualKeystoreIntegration(
            String keyAlgorithm,
            String signatureAlgorithm,
            String expectedAlgorithm) throws Exception {

        // generate a unique alias to avoid existing key conflicts
        String alias = "integration-test-" + UUID.randomUUID();

        Path publicKeyPath = KEYSTORE_DIRECTORY
                .resolve("public")
                .resolve(alias + ".pub");
        Path privateKeyPath = KEYSTORE_DIRECTORY
                .resolve("private")
                .resolve(alias + ".key");

        try {
            // generate and store an actual key pair
            new KeyManagementService().createPersistentKey(
                    alias,
                    "TestPassword123".toCharArray(),
                    keyAlgorithm
            );

            // retrieve the stored private key for signing
            PrivateKey privateKey =
                    new KeyManagementService().getPrivateKey(
                            alias,
                            "TestPassword123".toCharArray(),
                            keyAlgorithm
                    );

            // generate the digital signature
            Signature signer =
                    Signature.getInstance(signatureAlgorithm);

            signer.initSign(privateKey);
            signer.update(DOCUMENT);

            byte[] generatedSignature = signer.sign();

            // create temporary document and signature files
            Path documentPath =
                    tempDirectory.resolve("integration.txt");

            Path signaturePath =
                    tempDirectory.resolve("integration.txt.sig");

            Files.write(documentPath, DOCUMENT);
            Files.write(signaturePath, generatedSignature);

            // use the actual default public key loader
            VerificationWorkflowService actualWorkflow =
                    new VerificationWorkflowService(
                            documentManagement,
                            new VerificationService(
                                    new EventPublisher())
                    );

            // verify using only the document, signature, and alias
            VerificationReport report =
                    actualWorkflow.verifyFile(
                            documentPath,
                            signaturePath,
                            alias
                    );

            assertEquals(
                    VerificationResult.VALID,
                    report.getResult());
            assertEquals(
                    expectedAlgorithm,
                    report.getAlgorithm());
            assertEquals(
                    alias,
                    report.getKeyId());

        } finally {

            // remove only the generated integration test keys
            Files.deleteIfExists(privateKeyPath);
            Files.deleteIfExists(publicKeyPath);
        }
    }

    @Test // 01
    void testRejectNonexistentStoredDocument() {
        assertThrows(
                IllegalArgumentException.class,
                () -> workflowService.verifyDocument(
                        Long.MAX_VALUE,
                        KEY_ALIAS)
        );
    }

    @Test // 02
    void testRejectUnsignedStoredDocument() {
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
    void testRejectBlankKeyAlias() {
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
        KeyPairGenerator generator = KeyPairGenerator.getInstance("Ed25519");
        KeyPair unsupportedKeyPair = generator.generateKeyPair();

        EventPublisher eventPublisher = new EventPublisher();

        VerificationService verificationService = new VerificationService(eventPublisher);

        VerificationWorkflowService unsupportedWorkflow =
                new VerificationWorkflowService(
                        documentManagement,
                        verificationService,
                        alias -> unsupportedKeyPair.getPublic()    // inject an unsupported public key
                );

        StoredDocument stored =
                documentManagement.addDocument(
                        DOCUMENT, signature);

        VerificationException exception = assertThrows(
                VerificationException.class,
                () -> unsupportedWorkflow.verifyDocument(
                        stored.id(),
                        KEY_ALIAS)
        );

        assertEquals(
                "Unsupported public key algorithm: "
                        + unsupportedKeyPair.getPublic().getAlgorithm(),
                exception.getMessage()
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
        KeyPairGenerator generator = KeyPairGenerator.getInstance("EC");
        generator.initialize(new ECGenParameterSpec("secp256r1"));
        KeyPair incorrectKeyPair = generator.generateKeyPair();

        String incorrectAlias = "incorrect-key";
        
        Files.write(
                tempDirectory.resolve(incorrectAlias + ".pub"),
                incorrectKeyPair.getPublic().getEncoded()    // store the incorrect public key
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
    void testRecordEachVerificationAttempt() throws Exception {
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

    @Test // 10
    void testAutomaticRSASelection() throws Exception {
        // generate an RSA key pair
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        KeyPair rsaKeyPair = generator.generateKeyPair();

        // generate an RSA digital signature
        Signature signer = Signature.getInstance("SHA256withRSA");

        signer.initSign(rsaKeyPair.getPrivate());
        signer.update(DOCUMENT);

        byte[] rsaSignature = signer.sign();

        // initialize a workflow using the RSA public key
        VerificationWorkflowService rsaWorkflow =
                new VerificationWorkflowService(
                        documentManagement,
                        new VerificationService(new EventPublisher()),
                        alias -> rsaKeyPair.getPublic()
                );

        StoredDocument stored =
                documentManagement.addDocument(
                        DOCUMENT, rsaSignature);

        VerificationReport report =
                rsaWorkflow.verifyDocument(
                        stored.id(),
                        "rsa-test-key");

        assertEquals(
                VerificationResult.VALID,
                report.getResult());
        assertEquals(
                "RSA",
                report.getAlgorithm());
    }

    @Test // 11
    void testVerifyValidExternalDocument() throws Exception {
        Path documentPath = tempDirectory.resolve("original.txt");
        Path signaturePath = tempDirectory.resolve("original.txt.sig");
        Files.write(documentPath, DOCUMENT);
        Files.write(signaturePath, signature);

        VerificationReport report = workflowService.verifyFile(
                    documentPath,
                    signaturePath,
                    KEY_ALIAS);  // verify using the key alias

        assertEquals(
                VerificationResult.VALID,
                report.getResult());
        assertEquals(
                "ECDSA",
                report.getAlgorithm());
        assertEquals(
                "original.txt",
                report.getDocumentName());
    }

    @Test // 12
    void testRejectModifiedExternalDocument() throws Exception {
        Path documentPath = tempDirectory.resolve("modified.txt");
        Path signaturePath = tempDirectory.resolve("original.txt.sig");
        Files.writeString(documentPath,"Modified document content"); // write modified document content
        Files.write(signaturePath, signature);  // retain the original digital signature

        VerificationReport report =
                workflowService.verifyFile(
                        documentPath,
                        signaturePath,
                        KEY_ALIAS);

        assertEquals(
                VerificationResult.INVALID,
                report.getResult());
    }

    @Test // 13
    void testRejectNonexistentDocumentFile() throws Exception {
        Path documentPath = tempDirectory.resolve("missing.txt");
        Path signaturePath = tempDirectory.resolve("original.txt.sig");
        Files.write(signaturePath, signature);

        VerificationException exception = assertThrows(
                VerificationException.class,
                () -> workflowService.verifyFile(
                        documentPath,
                        signaturePath,
                        KEY_ALIAS)
        );

        assertEquals(
                "Document file could not be found.",
                exception.getMessage()
        );
        assertInstanceOf(
                NoSuchFileException.class,
                exception.getCause()
        );
    }

    @Test // 14
    void testRejectNonexistentSignatureFile() throws Exception {
        Path documentPath = tempDirectory.resolve("original.txt");
        Path signaturePath = tempDirectory.resolve("missing.sig");
        Files.write(documentPath, DOCUMENT);

        VerificationException exception = assertThrows(
                VerificationException.class,
                () -> workflowService.verifyFile(
                        documentPath,
                        signaturePath,
                        KEY_ALIAS)
        );

        assertEquals(
                "Signature file could not be found.",
                exception.getMessage()
        );
        assertInstanceOf(
                NoSuchFileException.class,
                exception.getCause()
        );
    }

    @Test // 15
    void testRejectNonexistentKeyAlias() throws Exception {
        Path documentPath = tempDirectory.resolve("document.txt");
        Path signaturePath = tempDirectory.resolve("document.sig");
        Files.write(documentPath, DOCUMENT);
        Files.write(signaturePath, signature);

        VerificationException exception = assertThrows(
                VerificationException.class,
                () -> workflowService.verifyFile(
                        documentPath,
                        signaturePath,
                        "nonexistent-key")
        );

        assertEquals(
                "No public key found for alias: nonexistent-key",
                exception.getMessage()
        );
        assertInstanceOf(
                NoSuchFileException.class,
                exception.getCause()
        );
    }

    @Test // 16
    void testRejectEmptySignatureFile() throws Exception {
        Path documentPath = tempDirectory.resolve("original.txt");
        Path signaturePath = tempDirectory.resolve("empty.sig");
        Files.write(documentPath, DOCUMENT);
        Files.write(signaturePath, new byte[0]);

        assertThrows(
                IllegalArgumentException.class,
                () -> workflowService.verifyFile(
                        documentPath,
                        signaturePath,
                        KEY_ALIAS)
        );
    }

    @Test // 17
    void testActualRSAKeystoreIntegration() throws Exception {
        testActualKeystoreIntegration(
                "RSA",
                "SHA256withRSA",
                "RSA"
        );
    }

    @Test // 18
    void testActualECDSAKeystoreIntegration() throws Exception {
        testActualKeystoreIntegration(
                "EC",
                "SHA256withECDSA",
                "ECDSA"
        );
    }

    @Test // 19
    void testVerifyMultipleStoredSignatures() throws Exception {

        // store the original document
        StoredDocument stored =
                documentManagement.addDocument(DOCUMENT);

        // store the existing ECDSA signature
        documentManagement.addSignature(
                new SignatureRecord(
                        stored.id(),
                        signature,
                        KEY_ALIAS,
                        "ECDSA",
                        LocalDateTime.now()
                )
        );

        // generate another key pair using RSA
        KeyPairGenerator generator =
                KeyPairGenerator.getInstance("RSA");

        generator.initialize(2048);
        KeyPair rsaKeys = generator.generateKeyPair();

        String rsaAlias = "rsa-test-key";

        Files.write(
                tempDirectory.resolve(rsaAlias + ".pub"),
                rsaKeys.getPublic().getEncoded()
        );

        // generate the second signature
        Signature signer =
                Signature.getInstance("SHA256withRSA");

        signer.initSign(rsaKeys.getPrivate());
        signer.update(DOCUMENT);

        byte[] rsaSignature = signer.sign();

        // store the RSA signature under a different alias
        documentManagement.addSignature(
                new SignatureRecord(
                        stored.id(),
                        rsaSignature,
                        rsaAlias,
                        "RSA",
                        LocalDateTime.now()
                )
        );

        assertEquals(
                2,
                documentManagement.getSignatures(stored.id()).size());

        // verify the ECDSA signature
        VerificationReport ecReport =
                workflowService.verifyDocument(
                        stored.id(),
                        KEY_ALIAS);

        assertEquals(
                VerificationResult.VALID,
                ecReport.getResult());

        assertEquals("ECDSA", ecReport.getAlgorithm());
        assertEquals(KEY_ALIAS, ecReport.getKeyId());

        // verify the RSA signature
        VerificationReport rsaReport =
                workflowService.verifyDocument(
                        stored.id(),
                        rsaAlias);

        assertEquals(
                VerificationResult.VALID,
                rsaReport.getResult());

        assertEquals("RSA", rsaReport.getAlgorithm());
        assertEquals(rsaAlias, rsaReport.getKeyId());
    }

    @Test // 20
    void testRejectAliasWithoutMatchingSignature() {

        StoredDocument stored =
                documentManagement.addDocument(DOCUMENT);

        documentManagement.addSignature(
                new SignatureRecord(
                        stored.id(),
                        signature,
                        KEY_ALIAS,
                        "ECDSA",
                        LocalDateTime.now()
                )
        );

        VerificationException exception = assertThrows(
                VerificationException.class,
                () -> workflowService.verifyDocument(
                        stored.id(),
                        "incorrect-key")
        );

        assertEquals(
                "No signature found for key alias: incorrect-key",
                exception.getMessage()
        );
    }

}