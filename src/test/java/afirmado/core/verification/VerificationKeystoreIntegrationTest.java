package afirmado.core.verification;

import static org.junit.jupiter.api.Assertions.assertEquals;

import afirmado.core.document.DocumentManagement;
import afirmado.core.keymanagement.KeyManagementService;

import afirmado.events.EventPublisher;

import afirmado.persistence.repository.SqlDocumentRepository;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import java.security.PrivateKey;
import java.security.Signature;

import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * VerificationKeystoreIntegrationTest: Tests the integration
 * between actual key management and verification services.
 *
 * Uses the default public key retrieval mechanism instead
 * of an injected test public key loader.
 *
 * Test Cases:
 * TC01 - Verify using an internally stored RSA key.
 * TC02 - Verify using an internally stored EC key.
 */
public class VerificationKeystoreIntegrationTest {

    private static final Path KEYSTORE_DIRECTORY =
            Path.of("src/main/java/afirmado/persistence/keystore");
    private static final byte[] DOCUMENT =
            "Original document content"
                .getBytes(StandardCharsets.UTF_8);

    @TempDir
    Path tempDirectory;

    private VerificationWorkflowService workflowService;

    @BeforeEach
    void setUp() {

        // initialize a temporary database
        String databasePath = tempDirectory
                .resolve("afirmado-test.db").toString();

        // initialize the shared event publisher
        EventPublisher eventPublisher = new EventPublisher();

        // initialize document management
        DocumentManagement documentManagement =
                new DocumentManagement(
                        new SqlDocumentRepository(databasePath),
                        eventPublisher
                );

        // initialize cryptographic verification
        VerificationService verificationService =
                new VerificationService(eventPublisher);

        // use the actual default public key loader
        workflowService = new VerificationWorkflowService(
                documentManagement,
                verificationService
        );
    }

    /**
     * Generates an actual stored key pair, signs a document,
     * and verifies it using only its key alias.
     *
     * Removes the generated test keys after execution.
     */
    private void testActualKeystoreIntegration(
            String keyAlgorithm,
            String signatureAlgorithm,
            String expectedAlgorithm) throws Exception {

        // generate a unique alias to avoid key conflicts
        String alias =
                "integration-test-" + UUID.randomUUID();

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

            // verify using the actual stored public key
            VerificationReport report =
                    workflowService.verifyFile(
                            documentPath,
                            signaturePath,
                            alias
                    );

            // validate the verification result
            assertEquals(
                    VerificationResult.VALID,
                    report.getResult());

            // validate automatic algorithm selection
            assertEquals(
                    expectedAlgorithm,
                    report.getAlgorithm());

            // validate the selected key alias
            assertEquals(
                    alias,
                    report.getKeyId());

        } finally {

            // remove only the generated integration test keys
            try {
                Files.deleteIfExists(privateKeyPath);
            } finally {
                Files.deleteIfExists(publicKeyPath);
            }
        }
    }

    @Test // 01
    void testActualRSAKeystoreIntegration() throws Exception {

        testActualKeystoreIntegration(
                "RSA",
                "SHA256withRSA",
                "RSA"
        );
    }

    @Test // 02
    void testActualECKeystoreIntegration() throws Exception {

        testActualKeystoreIntegration(
                "EC",
                "SHA256withECDSA",
                "ECDSA"
        );
    }
}