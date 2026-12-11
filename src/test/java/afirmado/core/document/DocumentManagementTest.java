
package afirmado.core.document;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import afirmado.persistence.repository.DocumentRepository;

/**
 * Tests the document management service, including document creation,
 * retrieval, removal, status filtering, signed-document storage, content
 * consistency, input validation, legacy signature checks, and missing
 * repository handling.
 */
class DocumentManagementTest {

    private DocumentManagement management;
    private FakeDocumentRepository repository;

    private final byte[] content =
        "Test document".getBytes();

    private final byte[] signature =
        "Test signature".getBytes();

    @BeforeEach
    void setUp() {
        repository = new FakeDocumentRepository();
        management = new DocumentManagement(repository);
    }

    @Test
    void shouldAddUnsignedDocument() {

        StoredDocument stored =
            management.addDocument(content);

        assertNotNull(stored);
        assertTrue(stored.id() > 0);
        assertFalse(stored.document().isSigned());

        assertEquals(
            DocumentStatus.READY_FOR_SIGNING,
            stored.document().getStatus()
        );
    }

    @Test
    void shouldAddSignedDocument() {

        StoredDocument stored =
            management.addDocument(content, signature);

        assertTrue(stored.document().isSigned());

        assertEquals(
            DocumentStatus.READY_FOR_VERIFICATION,
            stored.document().getStatus()
        );

        assertArrayEquals(
            signature,
            stored.document().getSignature().orElseThrow()
        );
    }

    @Test
    void shouldRetrieveDocumentById() {

        StoredDocument stored =
            management.addDocument(content);

        Optional<StoredDocument> retrieved =
            management.getDocument(stored.id());

        assertTrue(retrieved.isPresent());
        assertEquals(stored.id(), retrieved.get().id());
    }

    @Test
    void shouldReturnEmptyWhenDocumentDoesNotExist() {

        Optional<StoredDocument> retrieved =
            management.getDocument(999L);

        assertTrue(retrieved.isEmpty());
    }

    @Test
    void shouldListAllDocuments() {

        management.addDocument(content);
        management.addDocument(
            "Second document".getBytes()
        );

        List<StoredDocument> documents =
            management.listDocuments();

        assertEquals(2, documents.size());
    }

    @Test
    void shouldRemoveDocument() {

        StoredDocument stored =
            management.addDocument(content);

        boolean removed =
            management.removeDocument(stored.id());

        assertTrue(removed);
        assertTrue(management.listDocuments().isEmpty());
    }

    @Test
    void shouldReturnFalseWhenRemovingUnknownDocument() {

        boolean removed =
            management.removeDocument(999L);

        assertFalse(removed);
    }

    @Test
    void shouldListDocumentsReadyForSigning() {

        management.addDocument(content);

        management.addDocument(
            "Signed document".getBytes(),
            signature
        );

        List<StoredDocument> documents =
            management.listReadyForSigning();

        assertEquals(1, documents.size());

        assertEquals(
            DocumentStatus.READY_FOR_SIGNING,
            documents.get(0).document().getStatus()
        );
    }

    @Test
    void shouldListDocumentsReadyForVerification() {

        management.addDocument(content);

        management.addDocument(
            "Signed document".getBytes(),
            signature
        );

        List<StoredDocument> documents =
            management.listReadyForVerification();

        assertEquals(1, documents.size());

        assertEquals(
            DocumentStatus.READY_FOR_VERIFICATION,
            documents.get(0).document().getStatus()
        );
    }

    @Test
    void shouldRejectEmptyDocumentContent() {

        assertThrows(
            afirmado.exceptions.document.EmptyDocumentException.class,
            () -> management.addDocument(new byte[0])
        );
    }

    @Test
    void shouldRejectNullDocumentContent() {

        assertThrows(
            afirmado.exceptions.document.EmptyDocumentException.class,
            () -> management.addDocument(null)
        );
    }

    @Test
    void shouldStoreSignedDocument() {

        StoredDocument stored =
            management.addDocument(content);

        Document signed =
            stored.document().withSignature(signature);

        boolean updated =
            management.storeSigned(stored.id(), signed);

        assertTrue(updated);

        StoredDocument retrieved =
            management.getDocument(stored.id()).orElseThrow();

        assertTrue(retrieved.document().isSigned());

        assertEquals(
            DocumentStatus.READY_FOR_VERIFICATION,
            retrieved.document().getStatus()
        );
    }

    @Test
    void shouldRejectUnsignedDocumentWhenStoringSignedVersion() {

        StoredDocument stored =
            management.addDocument(content);

        assertThrows(
            IllegalArgumentException.class,
            () -> management.storeSigned(
                stored.id(),
                new Document(content)
            )
        );
    }

    @Test
    void shouldRejectNullSignedDocument() {

        assertThrows(
            IllegalArgumentException.class,
            () -> management.storeSigned(1L, null)
        );
    }

    @Test
    void shouldReturnFalseWhenStoringForUnknownDocument() {

        Document signed =
            new Document(content, signature, storedTimestamp());

        assertFalse(
            management.storeSigned(999L, signed)
        );
    }

    @Test
    void shouldRejectSignedDocumentWithDifferentContent() {

        StoredDocument stored =
            management.addDocument(content);

        Document signed =
            new Document(
                "Different content".getBytes(),
                signature,
                stored.document().getCreatedAt()
            );

        assertThrows(
            IllegalArgumentException.class,
            () -> management.storeSigned(stored.id(), signed)
        );
    }

    @Test
    void shouldReturnFalseWhenCheckingLegacySignatureOfUnknownDocument() {

        assertFalse(
            management.hasLegacySignature(999L)
        );
    }

    @Test
    void shouldReturnFalseWhenCheckingLegacySignatureOfUnsignedDocument() {

        StoredDocument stored =
            management.addDocument(content);

        assertFalse(
            management.hasLegacySignature(stored.id())
        );
    }

    @Test
    void shouldReturnTrueWhenCheckingLegacySignatureOfSignedDocument() {

        StoredDocument stored =
            management.addDocument(content, signature);

        assertTrue(
            management.hasLegacySignature(stored.id())
        );
    }

    @Test
    void shouldThrowWhenSignatureRepositoryIsNotConfigured() {

        assertThrows(
            IllegalStateException.class,
            () -> management.getSignatures(1L)
        );
    }

    private LocalDateTime storedTimestamp() {
        return LocalDateTime.now();
    }

    // In-memory repository for unit testing.
    private static class FakeDocumentRepository
            implements DocumentRepository {

        private final List<StoredDocument> documents =
            new ArrayList<>();

        private long nextId = 1;

        @Override
        public long save(Document document) {

            long id = nextId++;

            documents.add(
                new StoredDocument(id, document)
            );

            return id;
        }

        @Override
        public boolean update(long id, Document document) {

            for (int i = 0; i < documents.size(); i++) {

                if (documents.get(i).id() == id) {

                    documents.set(
                        i,
                        new StoredDocument(id, document)
                    );

                    return true;
                }
            }

            return false;
        }

        @Override
        public Optional<StoredDocument> findById(long id) {

            return documents.stream()
                .filter(document -> document.id() == id)
                .findFirst();
        }

        @Override
        public List<StoredDocument> findAll() {
            return new ArrayList<>(documents);
        }

        @Override
        public List<StoredDocument> findByStatus(
                DocumentStatus status) {

            return documents.stream()
                .filter(document ->
                    document.document().getStatus() == status
                )
                .toList();
        }

        @Override
        public boolean delete(long id) {

            return documents.removeIf(
                document -> document.id() == id
            );
        }
    }
}
