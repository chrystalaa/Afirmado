package afirmado.core.signing;

import afirmado.core.document.Document;
import afirmado.core.document.DocumentManagement;
import afirmado.events.AppEventType;
import afirmado.events.EventPublisher;
import afirmado.exceptions.document.DocumentStorageException;
import afirmado.persistence.repository.SqlDocumentRepository;
import afirmado.persistence.repository.SqlSignatureRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.Signature;
import java.sql.DriverManager;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests deferred document persistence, atomic signing and filename metadata,
 * including rollback when detached signature storage fails.
 */
class SigningPersistenceIntegrationTest {
    @TempDir Path tempDir;
    private String database;
    private SqlDocumentRepository documents;
    private SqlSignatureRepository signatures;
    private DocumentManagement management;
    private SigningWorkflowService workflow;
    private final List<AppEventType> events = new ArrayList<>();
    private KeyPair keys;
    private Path file;

    @BeforeEach
    void setUp() throws Exception {
        database = tempDir.resolve("signing.db").toString();
        documents = new SqlDocumentRepository(database);
        signatures = new SqlSignatureRepository(database);
        EventPublisher publisher = new EventPublisher();
        publisher.addListener(event -> events.add(event.getType()));
        management = new DocumentManagement(documents, signatures, publisher);
        workflow = new SigningWorkflowService(management, new HashingService(),
                new SignatureServiceSelector(), publisher);
        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
        generator.initialize(2048);
        keys = generator.generateKeyPair();
        file = Files.writeString(tempDir.resolve("approval.txt"), "Approved amount: 25000");
    }

    @Test
    void selectingWithoutSigningDoesNotPersist() throws Exception {
        Document draft = management.prepareFile(file);
        assertEquals("approval.txt", draft.getOriginalName().orElseThrow());
        assertTrue(documents.findAll().isEmpty());
        assertTrue(signatures.findAll().isEmpty());
        assertTrue(events.isEmpty());
    }

    @Test
    void successfulSigningPersistsOriginalNameAndSignatureTogether() throws Exception {
        Document draft = management.prepareFile(file);
        SigningResult result = workflow.signNewDocument(draft, "finance", keys.getPrivate());
        SqlDocumentRepository reopened = new SqlDocumentRepository(database);
        Document saved = reopened.findById(result.documentId()).orElseThrow().document();
        assertEquals("approval.txt", saved.getOriginalName().orElseThrow());
        assertArrayEquals(draft.getContent(), saved.getContent());
        assertEquals(1, signatures.findAll().size());
        byte[] persisted = signatures.findByDocumentId(result.documentId()).get(0).signature();
        assertArrayEquals(result.signature(), persisted);
        Signature verifier = Signature.getInstance("SHA256withRSA");
        verifier.initVerify(keys.getPublic());
        verifier.update(saved.getContent());
        assertTrue(verifier.verify(persisted));
        assertEquals(List.of(AppEventType.DOCUMENT_IMPORTED, AppEventType.DOCUMENT_SIGNED), events);
    }

    @Test
    void failedSignatureWriteRollsBackDocumentAndEmitsFailure() throws Exception {
        Document draft = management.prepareFile(file);
        try (var connection = DriverManager.getConnection("jdbc:sqlite:" + database);
             var statement = connection.createStatement()) {
            statement.execute("""
                    CREATE TRIGGER reject_signature BEFORE INSERT ON signatures
                    BEGIN SELECT RAISE(ABORT, 'test failure'); END
                    """);
        }
        assertThrows(DocumentStorageException.class,
                () -> workflow.signNewDocument(draft, "finance", keys.getPrivate()));
        assertTrue(documents.findAll().isEmpty());
        assertTrue(signatures.findAll().isEmpty());
        assertEquals(List.of(AppEventType.SIGNING_FAILED), events);
    }

    @Test
    void duplicateSigningDoesNotLeaveAnotherDocument() throws Exception {
        Document draft = management.prepareFile(file);
        workflow.signNewDocument(draft, "finance", keys.getPrivate());
        assertThrows(IllegalArgumentException.class,
                () -> workflow.signNewDocument(draft, "finance", keys.getPrivate()));
        assertEquals(1, documents.findAll().size());
        assertEquals(1, signatures.findAll().size());
    }

}
