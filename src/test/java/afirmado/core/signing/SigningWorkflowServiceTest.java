
package afirmado.core.signing;

import afirmado.core.document.DocumentStatus;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import afirmado.audit.ActivityManagement;
import afirmado.audit.ActivityRecord;
import afirmado.audit.ActivityStatus;
import afirmado.audit.ActivityType;
import afirmado.audit.AuditLogger;
import afirmado.events.EventPublisher;
import afirmado.persistence.repository.SqlActivityRepository;

import afirmado.core.document.Document;
import afirmado.core.document.DocumentManagement;
import afirmado.core.document.StoredDocument;
import afirmado.core.signature.SignatureRecord;
import afirmado.persistence.repository.DocumentRepository;
import afirmado.persistence.repository.SignatureRepository;

/**
 * Tests the document signing workflow, including RSA and ECDSA signing,
 * automatic algorithm selection, document hashing, signature persistence,
 * preservation of original content, duplicate-signing rules, invalid
 * requests, and audit records.
 */
public class SigningWorkflowServiceTest {

    // variables represent the objects that will reuse in tests
    private SigningWorkflowService workflowService;
    private InMemoryDocumentRepository documentRepository;
    private InMemorySignatureRepository signatureRepository;
    private DocumentManagement documentManagement;

    private KeyPair rsaKeyPair;
    private KeyPair ecdsaKeyPair;

    private long documentId;

    // sets up the services and temporary keys before each test
    @BeforeEach
    public void setUp() throws Exception {

        // creating temporary repositories
        documentRepository = new InMemoryDocumentRepository();
        signatureRepository = new InMemorySignatureRepository();

        documentManagement = new DocumentManagement(
            documentRepository,
            signatureRepository
        );

        workflowService = new SigningWorkflowService(
            documentManagement,
            new HashingService(),
            new SignatureServiceSelector()
        );

        // generating temporary cryptographic keys (RSA)
        KeyPairGenerator rsaGenerator =
            KeyPairGenerator.getInstance("RSA");

        rsaGenerator.initialize(2048);
        rsaKeyPair = rsaGenerator.generateKeyPair();

        // generating temporary cryptographic keys (ECDSA)
        KeyPairGenerator ecGenerator =
            KeyPairGenerator.getInstance("EC");

        ecGenerator.initialize(256);
        ecdsaKeyPair = ecGenerator.generateKeyPair();

        // adding a sample document to the repository
        byte[] content =
            "Afirmado signing workflow test"
                .getBytes(StandardCharsets.UTF_8);

        StoredDocument stored =
            documentManagement.addDocument(content);

        documentId = stored.id();
    }

    @Test
    void testSigningAuditRecords(@TempDir Path tempDir) throws Exception {
        ActivityManagement activities = new ActivityManagement(
                new SqlActivityRepository(tempDir.resolve("audit.db").toString()));
        EventPublisher publisher = new EventPublisher();
        publisher.addListener(new AuditLogger(activities));
        SigningWorkflowService workflow = new SigningWorkflowService(
                documentManagement, new HashingService(), new SignatureServiceSelector(), publisher);

        workflow.signDocument(documentId, "audit-rsa", rsaKeyPair.getPrivate());
        assertThrows(IllegalStateException.class,
                () -> workflow.signDocument(documentId, "audit-rsa", rsaKeyPair.getPrivate()));

        List<ActivityRecord> records = activities.listActivitiesByDocument(documentId);
        assertEquals(2, records.size());
        assertTrue(records.stream().allMatch(record -> record.activity() == ActivityType.SIGNING));
        assertTrue(records.stream().allMatch(record -> "audit-rsa".equals(record.subject())));
        assertEquals(1L, records.stream().filter(record -> record.status() == ActivityStatus.SUCCESS).count());
        assertEquals(1L, records.stream().filter(record -> record.status() == ActivityStatus.FAILURE).count());
    }

    // tests whether a document can be signed using RSA
    @Test
    public void testRSASigning() throws Exception {

        SigningResult result = workflowService.signDocument(
            documentId,
            "test-rsa-key",
            "RSA",
            rsaKeyPair.getPrivate()
        );

        assertNotNull(result);
        assertEquals(documentId, result.documentId());
        assertEquals("RSA", result.algorithm());
        assertNotNull(result.signature());
        assertTrue(result.signature().length > 0);
    }

    // tests whether a document can be signed using ECDSA
    @Test
    public void testECDSASigning() throws Exception {

        SigningResult result = workflowService.signDocument(
            documentId,
            "test-ecdsa-key",
            "ECDSA",
            ecdsaKeyPair.getPrivate()
        );

        assertNotNull(result);
        assertEquals(documentId, result.documentId());
        assertEquals("ECDSA", result.algorithm());
        assertNotNull(result.signature());
        assertTrue(result.signature().length > 0);
    }

    // tests whether the generated document hash has 32 bytes
    @Test
    public void testDocumentHashGeneration() throws Exception {

        SigningResult result = workflowService.signDocument(
            documentId,
            "test-rsa-key",
            "RSA",
            rsaKeyPair.getPrivate()
        );

        // confirms that the workflow returns a SHA-256 hash
        assertEquals(32, result.documentHash().length);
    }

    // tests whether the signature is saved separately
    @Test
    public void testSignedDocumentIsSaved() throws Exception {

        workflowService.signDocument(
            documentId,
            "test-rsa-key",
            "RSA",
            rsaKeyPair.getPrivate()
        );

        Optional<StoredDocument> stored =
            documentManagement.getDocument(documentId);

        assertTrue(stored.isPresent());

        List<SignatureRecord> signatures =
            documentManagement.getSignatures(documentId);

        assertEquals(1, signatures.size());
        assertEquals("test-rsa-key", signatures.get(0).keyAlias());
        assertEquals("RSA", signatures.get(0).algorithm());
    }

    // tests whether the original document remains unchanged
    @Test
    public void testOriginalDocumentRemainsUnchanged() throws Exception {

        byte[] originalContent =
            documentManagement.getDocument(documentId)
                .orElseThrow()
                .document()
                .getContent();

        workflowService.signDocument(
            documentId,
            "test-rsa-key",
            "RSA",
            rsaKeyPair.getPrivate()
        );

        byte[] currentContent =
            documentManagement.getDocument(documentId)
                .orElseThrow()
                .document()
                .getContent();

        assertTrue(java.util.Arrays.equals(
            originalContent,
            currentContent
        ));
    }

    // tests whether signing a nonexistent document is rejected
    @Test
    public void testNonexistentDocument() {

        assertThrows(
            IllegalArgumentException.class,
            () -> workflowService.signDocument(
                9999L,
                "test-rsa-key",
                "RSA",
                rsaKeyPair.getPrivate()
            )
        );
    }

    // tests whether the same alias is prevented from signing twice
    @Test
    public void testAlreadySignedDocument() throws Exception {

        workflowService.signDocument(
            documentId,
            "test-rsa-key",
            "RSA",
            rsaKeyPair.getPrivate()
        );

        assertThrows(
            IllegalStateException.class,
            () -> workflowService.signDocument(
                documentId,
                "test-rsa-key",
                "RSA",
                rsaKeyPair.getPrivate()
            )
        );
    }

    // tests whether different aliases can sign the same document
    @Test
    public void testDifferentAliasesCanSignSameDocument() throws Exception {

        workflowService.signDocument(
            documentId,
            "first-key",
            "RSA",
            rsaKeyPair.getPrivate()
        );

        workflowService.signDocument(
            documentId,
            "second-key",
            "ECDSA",
            ecdsaKeyPair.getPrivate()
        );

        List<SignatureRecord> signatures =
            documentManagement.getSignatures(documentId);

        assertEquals(2, signatures.size());
        assertTrue(documentManagement.hasAliasSigned(
            documentId,
            "first-key"
        ));
        assertTrue(documentManagement.hasAliasSigned(
            documentId,
            "second-key"
        ));
    }

    // tests whether an unsupported algorithm is rejected
    @Test
    public void testUnsupportedAlgorithm() {

        assertThrows(
            IllegalArgumentException.class,
            () -> workflowService.signDocument(
                documentId,
                "test-rsa-key",
                "DSA",
                rsaKeyPair.getPrivate()
            )
        );
    }

    @Test
    // tests automatic signature algorithm resolution for RSA keys
    void testAutomaticRSASigning() throws Exception {

        SigningResult result = workflowService.signDocument(
                documentId,
                "test-rsa-key",
                rsaKeyPair.getPrivate()
        );

        assertEquals("RSA", result.algorithm());
        assertTrue(result.signature().length > 0);
    }

    @Test
    // tests automatic signature algorithm resolution for EC keys
    void testAutomaticECDSASigning() throws Exception {

        SigningResult result = workflowService.signDocument(
                documentId,
                "test-ecdsa-key",
                ecdsaKeyPair.getPrivate()
        );

        assertEquals("ECDSA", result.algorithm());
        assertTrue(result.signature().length > 0);
    }

    // temporary repository used only for unit testing
    private static class InMemoryDocumentRepository
            implements DocumentRepository {

        private final Map<Long, StoredDocument> documents =
            new HashMap<>();

        private long nextId = 1;

        @Override
        public long save(Document document) {

            long id = nextId++;

            documents.put(
                id,
                new StoredDocument(id, document)
            );

            return id;
        }

        @Override
        public Optional<StoredDocument> findById(long id) {
            return Optional.ofNullable(documents.get(id));
        }

        @Override
        public List<StoredDocument> findAll() {
            return new ArrayList<>(documents.values());
        }
        @Override
        public boolean update(long id, Document document) {
            if (!documents.containsKey(id)) {
                return false;
            }

            documents.put(id, new StoredDocument(id, document));
            return true;
        }

        @Override
        public List<StoredDocument> findByStatus(DocumentStatus status) {
            List<StoredDocument> result = new ArrayList<>();

            for (StoredDocument stored : documents.values()) {
                if (stored.document().getStatus() == status) {
                    result.add(stored);
                }
            }

            return result;
        }

        @Override
        public boolean delete(long id) {
            return documents.remove(id) != null;
        }
    }

    // temporary signature repository used only for unit testing
    private static class InMemorySignatureRepository
            implements SignatureRepository {

        private final List<SignatureRecord> signatures =
            new ArrayList<>();

        @Override
        public void save(SignatureRecord record) {
            signatures.add(record);
        }

        @Override
        public List<SignatureRecord> findByDocumentId(long documentId) {
            return signatures.stream()
                .filter(record -> record.documentId() == documentId)
                .toList();
        }

        @Override
        public List<SignatureRecord> findAll() {
            return signatures.stream()
                .sorted((first, second) ->
                    second.signedAt().compareTo(first.signedAt())
                )
                .toList();
        }

        @Override
        public boolean existsByDocumentIdAndAlias(
                long documentId,
                String keyAlias) {

            return signatures.stream()
                .anyMatch(record ->
                    record.documentId() == documentId
                    && record.keyAlias().equals(keyAlias)
                );
        }

        @Override
        public boolean deleteByDocumentId(long documentId) {

            return signatures.removeIf(
                record -> record.documentId() == documentId
            );
        }
    }
}

