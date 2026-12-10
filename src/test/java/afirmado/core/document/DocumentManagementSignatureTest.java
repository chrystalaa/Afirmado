
package afirmado.core.document;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import afirmado.core.signature.SignatureRecord;
import afirmado.persistence.repository.DocumentRepository;
import afirmado.persistence.repository.SignatureRepository;

/**
 * Tests signature management for stored documents, including signature
 * storage, lookup, alias matching, duplicate-signing rules for aliases and
 * document content, validation, and missing repository handling.
 */
class DocumentManagementSignatureTest {

    private DocumentManagement management;
    private FakeDocumentRepository documentRepository;
    private FakeSignatureRepository signatureRepository;

    private final byte[] content =
        "Test document".getBytes();

    private final byte[] signature =
        "Test signature".getBytes();

    private final LocalDateTime signedAt =
        LocalDateTime.of(2026, 12, 10, 10, 30);

    @BeforeEach
    void setUp() {

        documentRepository = new FakeDocumentRepository();
        signatureRepository = new FakeSignatureRepository();

        management = new DocumentManagement(
            documentRepository,
            signatureRepository
        );
    }

    private SignatureRecord createSignature(
            long documentId,
            String keyAlias) {

        return new SignatureRecord(
            documentId,
            signature,
            keyAlias,
            "SHA256withRSA",
            signedAt
        );
    }

    @Test
    void shouldAddSignatureRecord() {

        StoredDocument stored =
            management.addDocument(content);

        SignatureRecord record =
            createSignature(stored.id(), "key-1");

        management.addSignature(record);

        List<SignatureRecord> signatures =
            management.getSignatures(stored.id());

        assertEquals(1, signatures.size());
        assertEquals("key-1", signatures.get(0).keyAlias());
    }

    @Test
    void shouldRejectSignatureForUnknownDocument() {

        SignatureRecord record =
            createSignature(999L, "key-1");

        assertThrows(
            IllegalArgumentException.class,
            () -> management.addSignature(record)
        );
    }

    @Test
    void shouldRejectDuplicateKeyAliasForMatchingDocumentContent() {

        StoredDocument first =
            management.addDocument(content);

        StoredDocument second =
            management.addDocument(content);

        management.addSignature(
            createSignature(first.id(), "key-1")
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> management.addSignature(
                createSignature(second.id(), "key-1")
            )
        );
    }

    @Test
    void shouldAllowDifferentKeyAliasForMatchingDocumentContent() {

        StoredDocument first =
            management.addDocument(content);

        StoredDocument second =
            management.addDocument(content);

        management.addSignature(
            createSignature(first.id(), "key-1")
        );

        assertDoesNotThrow(
            () -> management.addSignature(
                createSignature(second.id(), "key-2")
            )
        );
    }

    @Test
    void shouldAllowSameKeyAliasForDifferentDocumentContent() {

        StoredDocument first =
            management.addDocument(content);

        StoredDocument second =
            management.addDocument(
                "Different document".getBytes()
            );

        management.addSignature(
            createSignature(first.id(), "key-1")
        );

        assertDoesNotThrow(
            () -> management.addSignature(
                createSignature(second.id(), "key-1")
            )
        );
    }

    @Test
    void shouldRetrieveSignaturesByDocumentId() {

        StoredDocument stored =
            management.addDocument(content);

        management.addSignature(
            createSignature(stored.id(), "key-1")
        );

        List<SignatureRecord> signatures =
            management.getSignatures(stored.id());

        assertEquals(1, signatures.size());
        assertEquals(stored.id(), signatures.get(0).documentId());
    }

    @Test
    void shouldReturnEmptyListWhenDocumentHasNoSignatures() {

        StoredDocument stored =
            management.addDocument(content);

        assertTrue(
            management.getSignatures(stored.id()).isEmpty()
        );
    }

    @Test
    void shouldReturnTrueWhenAliasHasSignedDocument() {

        StoredDocument stored =
            management.addDocument(content);

        management.addSignature(
            createSignature(stored.id(), "key-1")
        );

        assertTrue(
            management.hasAliasSigned(stored.id(), "key-1")
        );
    }

    @Test
    void shouldReturnFalseWhenAliasHasNotSignedDocument() {

        StoredDocument stored =
            management.addDocument(content);

        assertFalse(
            management.hasAliasSigned(stored.id(), "key-2")
        );
    }

    @Test
    void shouldThrowWhenAddingSignatureWithoutSignatureRepository() {

        DocumentManagement managementWithoutSignatures =
            new DocumentManagement(documentRepository);

        StoredDocument stored =
            managementWithoutSignatures.addDocument(content);

        SignatureRecord record =
            createSignature(stored.id(), "key-1");

        assertThrows(
            IllegalStateException.class,
            () -> managementWithoutSignatures.addSignature(record)
        );
    }

    @Test
    void shouldThrowWhenGettingSignaturesWithoutSignatureRepository() {

        DocumentManagement managementWithoutSignatures =
            new DocumentManagement(documentRepository);

        assertThrows(
            IllegalStateException.class,
            () -> managementWithoutSignatures.getSignatures(1L)
        );
    }

    @Test
    void shouldThrowWhenCheckingAliasWithoutSignatureRepository() {

        DocumentManagement managementWithoutSignatures =
            new DocumentManagement(documentRepository);

        assertThrows(
            IllegalStateException.class,
            () -> managementWithoutSignatures.hasAliasSigned(
                1L,
                "key-1"
            )
        );
    }

    // In-memory document repository.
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
        public java.util.Optional<StoredDocument> findById(long id) {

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

    // In-memory signature repository.
    private static class FakeSignatureRepository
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
                .filter(record ->
                    record.documentId() == documentId
                )
                .toList();
        }

        @Override
        public List<SignatureRecord> findAll() {
            return new ArrayList<>(signatures);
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
