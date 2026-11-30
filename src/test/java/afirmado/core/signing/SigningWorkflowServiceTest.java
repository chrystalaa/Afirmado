
package afirmado.core.signing;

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

import afirmado.core.document.Document;
import afirmado.core.document.DocumentManagement;
import afirmado.core.document.DocumentStatus;
import afirmado.core.document.StoredDocument;
import afirmado.persistence.repository.DocumentRepository;

public class SigningWorkflowServiceTest {

    // variables represent the objects that will reuse in tests
    private SigningWorkflowService workflowService;
    private InMemoryDocumentRepository repository;
    private DocumentManagement documentManagement;

    private KeyPair rsaKeyPair;
    private KeyPair ecdsaKeyPair;

    private long documentId;

    // sets up the services and temporary keys before each test
    @BeforeEach   
    public void setUp() throws Exception {
        // creating temporary repository
        repository = new InMemoryDocumentRepository();

        documentManagement = new DocumentManagement(repository);

        workflowService = new SigningWorkflowService(
            documentManagement,
            new HashingService(),
            new SignatureServiceSelector()
        );

        // generating temporary cryptographic keys (RSA)
        KeyPairGenerator rsaGenerator =
            KeyPairGenerator.getInstance("RSA");        // creates a key pair generator configured for RSA

        rsaGenerator.initialize(2048);      // sets size to 2048
        rsaKeyPair = rsaGenerator.generateKeyPair();        // generates a pair

        // generating temporary cryptographic keys (ECDSA)
        KeyPairGenerator ecGenerator =
            KeyPairGenerator.getInstance("EC");

        ecGenerator.initialize(256);
        ecdsaKeyPair = ecGenerator.generateKeyPair();

        // adding a sample document to the repository
        byte[] content =
            "Afirmado signing workflow test"
                .getBytes(StandardCharsets.UTF_8);      // create a document content, convert the test into a byte array

        StoredDocument stored = documentManagement.addDocument(content);        // stores the document and returns a StoredDocument

        documentId = stored.id();       // saves its generated ID so our tests can retrieve it later
    }

    // tests whether a document can be signed using RSA
    @Test
    public void testRSASigning() throws Exception {
        // checks whether the workflow successfully signs a document using RSA
        SigningResult result = workflowService.signDocument(
            documentId,
            "RSA",
            rsaKeyPair.getPrivate()
        );

        assertNotNull(result);      // a result was returned
        assertEquals(documentId, result.documentId());      // correct document ID
        assertEquals("RSA", result.algorithm());        // RSA was selected
        assertNotNull(result.signature());                  // a signature exists
        assertTrue(result.signature().length > 0);      // signature isnt empty
    }

    // tests whether a document can be signed using ECDSA
    @Test
    public void testECDSASigning() throws Exception {
        // checks whether the workflow successfully signs a document using ECDSA
        SigningResult result = workflowService.signDocument(
            documentId,
            "ECDSA",
            ecdsaKeyPair.getPrivate()
        );

        assertNotNull(result);      // a result was returned
        assertEquals(documentId, result.documentId());      // correct document ID
        assertEquals("ECDSA", result.algorithm());      // ECDSA was selected
        assertNotNull(result.signature());                      // a signature exists
        assertTrue(result.signature().length > 0);      // signature isnt empty
    }

    // tests whether the generated document hash has 32 bytes
    @Test
    public void testDocumentHashGeneration() throws Exception {

        SigningResult result = workflowService.signDocument(
            documentId,
            "RSA",
            rsaKeyPair.getPrivate()
        );

        // confirms that the workflow returns a SHA-256 hash of expected length
        assertEquals(32, result.documentHash().length);    
    }

    // tests whether the signature is saved in the repository
    @Test
    public void testSignedDocumentIsSaved() throws Exception {

        workflowService.signDocument(
            documentId,
            "RSA",
            rsaKeyPair.getPrivate()
        );

        Optional<StoredDocument> stored =
            documentManagement.getDocument(documentId);

        assertTrue(stored.isPresent());     // the document still exists
        assertTrue(stored.get().document().isSigned());     // its signed status is true
        assertTrue(stored.get().document().getSignature().isPresent());     // its actually contains a signature
    }

    // tests whether signing a nonexistent document is rejected
    //if a user tries to sign a document that doesn't exist, the workflow should reject the request
    @Test
    public void testNonexistentDocument() {
        // checks whether the expected exception is thrown
        assertThrows(
            IllegalArgumentException.class,
            () -> workflowService.signDocument(
                9999L,
                "RSA",
                rsaKeyPair.getPrivate()
            )
        );
    }

    // tests whether an already-signed document is rejected
    @Test
    public void testAlreadySignedDocument() throws Exception {
        // sign the document
        workflowService.signDocument(
            documentId,
            "RSA",
            rsaKeyPair.getPrivate()
        );

        // then if we attempt to sign again
        assertThrows(
            IllegalStateException.class,
            () -> workflowService.signDocument(
                documentId,
                "RSA",
                rsaKeyPair.getPrivate()
            )
        );
    }

    // tests whether an unsupported algorithm is rejected
    @Test
    public void testUnsupportedAlgorithm() {

        assertThrows(
            IllegalArgumentException.class,
            () -> workflowService.signDocument(
                documentId,
                "DSA",
                rsaKeyPair.getPrivate()
            )
        );
    }

    // temporary repository used only for unit testing
    private static class InMemoryDocumentRepository implements DocumentRepository {

        // use the HashMap to store documents
        private final Map<Long, StoredDocument> documents =
            new HashMap<>();

        private long nextId = 1;

        @Override
        // creates a new ID, stores the documents, and returns the ID
        public long save(Document document) {

            long id = nextId++;

            documents.put(
                id,
                new StoredDocument(id, document)
            );

            return id;
        }

        @Override
        public List<StoredDocument> findByStatus(DocumentStatus status) {
            return documents.values().stream()
                .filter(stored -> stored.document().getStatus() == status)
                .toList();
        }

        @Override
        // replaces existing stored document with its updated version
        public boolean update(long id, Document document) {

            if (!documents.containsKey(id)) {
                return false;
            }

            documents.put(
                id,
                new StoredDocument(id, document)
            );

            return true;
        }

        @Override
        // retrieves a document by ID
        public Optional<StoredDocument> findById(long id) {
            return Optional.ofNullable(documents.get(id));
        }

        @Override
        // returns all stored documents as a list
        public List<StoredDocument> findAll() {
            return new ArrayList<>(documents.values());
        }

        @Override
        // removes a document and returns whether it existed
        public boolean delete(long id) {
            return documents.remove(id) != null;
        }
    }
}
