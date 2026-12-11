
package afirmado.persistence.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import afirmado.core.document.Document;
import afirmado.core.document.DocumentStatus;
import afirmado.core.document.StoredDocument;

/**
 * Tests SQLite persistence for managed documents, including storage,
 * retrieval, updates, deletion, status filtering, legacy signature creation,
 * removal and lookup, input validation, missing records, and persistence
 * after reopening.
 */
class SqlDocumentRepositoryTest {

    @TempDir
    Path tempDir;

    private SqlDocumentRepository repository;
    private String dbPath;

    private final LocalDateTime timestamp =
        LocalDateTime.of(2026, 12, 10, 10, 30);

    @BeforeEach
    void setUp() {
        dbPath = tempDir.resolve("documents.db").toString();
        repository = new SqlDocumentRepository(dbPath);
    }

    private Document createUnsignedDocument() {
        return new Document(
            "Test document".getBytes(),
            null,
            timestamp
        );
    }

    private Document createSignedDocument() {
        return new Document(
            "Test document".getBytes(),
            "test signature".getBytes(),
            timestamp
        );
    }

    @Test
    void shouldSaveUnsignedDocument() {
        long id = repository.save(createUnsignedDocument());

        Optional<StoredDocument> result =
            repository.findById(id);

        assertTrue(result.isPresent());
        assertEquals(id, result.get().id());
        assertFalse(result.get().document().isSigned());
    }

    @Test
    void shouldSaveSignedDocument() {
        long id = repository.save(createSignedDocument());

        Optional<StoredDocument> result =
            repository.findById(id);

        assertTrue(result.isPresent());
        assertTrue(result.get().document().isSigned());
        assertTrue(repository.hasLegacySignature(id));
    }

    @Test
    void shouldRejectNullDocumentWhenSaving() {
        assertThrows(
            IllegalArgumentException.class,
            () -> repository.save(null)
        );
    }

    @Test
    void shouldFindDocumentById() {
        long id = repository.save(createUnsignedDocument());

        Optional<StoredDocument> result =
            repository.findById(id);

        assertTrue(result.isPresent());
        assertEquals(id, result.get().id());
    }

    @Test
    void shouldReturnEmptyWhenDocumentDoesNotExist() {
        assertTrue(repository.findById(999L).isEmpty());
    }

    @Test
    void shouldFindAllDocumentsNewestFirst() {
        long firstId = repository.save(createUnsignedDocument());
        long secondId = repository.save(createSignedDocument());

        List<StoredDocument> documents = repository.findAll();

        assertEquals(2, documents.size());
        assertEquals(secondId, documents.get(0).id());
        assertEquals(firstId, documents.get(1).id());
    }

    @Test
    void shouldReturnEmptyListWhenNoDocumentsExist() {
        assertTrue(repository.findAll().isEmpty());
    }

    @Test
    void shouldUpdateExistingDocument() {
        long id = repository.save(createUnsignedDocument());

        Document updatedDocument = new Document(
            "Updated content".getBytes(),
            null,
            timestamp.plusDays(1)
        );

        boolean updated = repository.update(id, updatedDocument);

        assertTrue(updated);

        StoredDocument result =
            repository.findById(id).orElseThrow();

        assertArrayEquals(
            "Updated content".getBytes(),
            result.document().getContent()
        );

        assertEquals(
            timestamp.plusDays(1),
            result.document().getCreatedAt()
        );
    }

    @Test
    void shouldReturnFalseWhenUpdatingUnknownDocument() {
        assertFalse(
            repository.update(999L, createUnsignedDocument())
        );
    }

    @Test
    void shouldRejectNullDocumentWhenUpdating() {
        assertThrows(
            IllegalArgumentException.class,
            () -> repository.update(1L, null)
        );
    }

    @Test
    void shouldAddLegacySignatureWhenUpdatingWithSignedDocument() {
        long id = repository.save(createUnsignedDocument());

        boolean updated =
            repository.update(id, createSignedDocument());

        assertTrue(updated);
        assertTrue(repository.hasLegacySignature(id));

        StoredDocument result =
            repository.findById(id).orElseThrow();

        assertTrue(result.document().isSigned());
    }

    @Test
    void shouldRemoveLegacySignatureWhenUpdatingWithUnsignedDocument() {
        long id = repository.save(createSignedDocument());

        assertTrue(repository.hasLegacySignature(id));

        repository.update(id, createUnsignedDocument());

        assertFalse(repository.hasLegacySignature(id));

        StoredDocument result =
            repository.findById(id).orElseThrow();

        assertFalse(result.document().isSigned());
    }

    @Test
    void shouldFindDocumentsByStatus() {
        long unsignedId =
            repository.save(createUnsignedDocument());

        long signedId =
            repository.save(createSignedDocument());

        List<StoredDocument> unsignedDocuments =
            repository.findByStatus(
                DocumentStatus.READY_FOR_SIGNING
            );

        List<StoredDocument> signedDocuments =
            repository.findByStatus(
                DocumentStatus.READY_FOR_VERIFICATION
            );

        assertEquals(1, unsignedDocuments.size());
        assertEquals(unsignedId, unsignedDocuments.get(0).id());

        assertEquals(1, signedDocuments.size());
        assertEquals(signedId, signedDocuments.get(0).id());
    }

    @Test
    void shouldReturnEmptyListWhenNoDocumentsMatchStatus() {
        repository.save(createUnsignedDocument());

        List<StoredDocument> result =
            repository.findByStatus(
                DocumentStatus.READY_FOR_VERIFICATION
            );

        assertTrue(result.isEmpty());
    }

    @Test
    void shouldRejectNullStatus() {
        assertThrows(
            IllegalArgumentException.class,
            () -> repository.findByStatus(null)
        );
    }

    @Test
    void shouldDeleteExistingDocument() {
        long id = repository.save(createUnsignedDocument());

        assertTrue(repository.delete(id));
        assertTrue(repository.findById(id).isEmpty());
    }

    @Test
    void shouldDeleteDocumentAndItsLegacySignature() {
        long id = repository.save(createSignedDocument());

        assertTrue(repository.hasLegacySignature(id));

        assertTrue(repository.delete(id));

        assertFalse(repository.hasLegacySignature(id));
        assertTrue(repository.findById(id).isEmpty());
    }

    @Test
    void shouldReturnFalseWhenDeletingUnknownDocument() {
        assertFalse(repository.delete(999L));
    }

    @Test
    void shouldPreserveDocumentsAfterReopeningDatabase() {
        long id = repository.save(createSignedDocument());

        SqlDocumentRepository reopenedRepository =
            new SqlDocumentRepository(dbPath);

        Optional<StoredDocument> result =
            reopenedRepository.findById(id);

        assertTrue(result.isPresent());
        assertTrue(result.get().document().isSigned());

        assertArrayEquals(
            "Test document".getBytes(),
            result.get().document().getContent()
        );
    }

    @Test
    void shouldReturnFalseWhenCheckingSignatureOfUnknownDocument() {
        assertFalse(repository.hasLegacySignature(999L));
    }
}
