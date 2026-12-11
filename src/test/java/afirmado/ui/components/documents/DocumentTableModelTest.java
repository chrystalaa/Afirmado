
package afirmado.ui.components.documents;

import afirmado.core.document.DocumentStatus;

import afirmado.core.document.Document;
import afirmado.core.document.DocumentManagement;
import afirmado.core.document.StoredDocument;
import afirmado.core.signature.SignatureRecord;
import afirmado.persistence.repository.DocumentRepository;
import afirmado.persistence.repository.SignatureRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Tests document table rows, displayed attributes, model replacement and
 * document lookup by row.
 */
class DocumentTableModelTest {

    private static final LocalDateTime CREATED =
        LocalDateTime.of(2026, 11, 29, 10, 30);

    private DocumentTableModel model;
    private DocumentManagement documentManagement;
    private InMemoryDocumentRepository documentRepository;

    @BeforeEach
    void setUp() {
        documentRepository = new InMemoryDocumentRepository();

        SignatureRepository signatureRepository =
            new InMemorySignatureRepository();

        documentManagement = new DocumentManagement(
            documentRepository,
            signatureRepository
        );

        model = new DocumentTableModel(documentManagement);
    }

    private StoredDocument unsigned(long id) {
        Document document = new Document(new byte[]{1, 2, 3}, null, CREATED);

        StoredDocument stored = new StoredDocument(id, document);
        documentRepository.put(id, stored);

        return stored;
    }

    private StoredDocument signed(long id) {
        Document document = new Document(
            new byte[]{1, 2, 3, 4, 5},
            null,
            CREATED
        );

        StoredDocument stored = new StoredDocument(id, document);
        documentRepository.put(id, stored);

        documentManagement.addSignature(
            new SignatureRecord(
                id,
                new byte[]{9},
                "test-key-" + id,
                "RSA",
                CREATED
            )
        );

        return stored;
    }
    @Test
    void startsEmpty() {
        assertEquals(0, model.getRowCount());
        assertEquals(5, model.getColumnCount());
    }

    @Test
    void hasOneRowPerDocument() {
        model.setDocuments(List.of(unsigned(1), signed(2)));

        assertEquals(2, model.getRowCount());
    }

    @Test
    void showsIdStatusSizeAndCreatedTime() {
        model.setDocuments(List.of(unsigned(1), signed(2)));

        assertEquals(1L, (long) model.getValueAt(0, 1));
        assertEquals("Ready for signing", model.getValueAt(0, 2));
        assertEquals(3L, (long) model.getValueAt(0, 3));
        assertEquals("2026-11-29 10:30", model.getValueAt(0, 0));

        assertEquals("Ready for verification", model.getValueAt(1, 2));
        assertEquals(5L, (long) model.getValueAt(1, 3));
    }

    @Test
    void showsOriginalFileNameAndFallback() {
        Document named = new Document(new byte[]{1}, null, CREATED, "approval.txt");
        StoredDocument stored = new StoredDocument(21, named);
        documentRepository.put(21, stored);
        model.setDocuments(List.of(stored, unsigned(1)));
        assertEquals("Original File Name", model.getColumnName(4));
        assertEquals("approval.txt", model.getValueAt(0, 4));
        assertEquals("Name unavailable", model.getValueAt(1, 4));
    }

    @Test
    void replacesRowsWhenDocumentsChange() {
        model.setDocuments(List.of(unsigned(1), unsigned(2)));
        model.setDocuments(List.of(signed(3)));

        assertEquals(1, model.getRowCount());
        assertEquals(3L, (long) model.getValueAt(0, 1));
    }

    @Test
    void returnsTheDocumentAtARow() {
        StoredDocument second = signed(2);
        model.setDocuments(List.of(unsigned(1), second));

        assertSame(second, model.getDocumentAt(1));
    }

    // temporary document repository used only for unit testing
    private static class InMemoryDocumentRepository
            implements DocumentRepository {

        private final Map<Long, StoredDocument> documents =
            new HashMap<>();

        private long nextId = 1;

        void put(long id, StoredDocument stored) {
            documents.put(id, stored);
        }

        @Override
        public long save(Document document) {
            long id = nextId++;
            documents.put(id, new StoredDocument(id, document));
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



