package afirmado.persistence.repository;

import afirmado.core.document.Document;
import afirmado.core.document.DocumentStatus;
import afirmado.core.document.StoredDocument;

import java.util.List;
import java.util.Optional;

/**
 * Defines storage, lookup, update and removal operations for documents.
 */
public interface DocumentRepository {
    /**
     * Stores a document and returns its assigned identifier.
     *
     * @param document the document to store
     * @return the assigned document identifier
     */
    long save(Document document);

    /** Stores a document and its first detached signature atomically. */
    default long saveWithSignature(Document document, byte[] signature,
            String keyAlias, String algorithm, java.time.LocalDateTime signedAt) {
        throw new UnsupportedOperationException("Atomic signed document storage is not supported");
    }
    /**
     * Updates the document associated with the supplied identifier.
     *
     * @param id the stored document identifier
     * @param document the document to store
     * @return true if the stored document was updated
     */
    boolean update(long id, Document document);
    /**
     * Looks up a stored document by identifier.
     *
     * @param id the stored document identifier
     * @return the stored document, or an empty optional if not found
     */
    Optional<StoredDocument> findById(long id);
    /**
     * Retrieves all stored documents.
     *
     * @return all stored documents
     */
    List<StoredDocument> findAll();
    /**
     * Retrieves documents matching the requested status.
     *
     * @param status the document status to match or display
     * @return documents matching the requested status
     */
    List<StoredDocument> findByStatus(DocumentStatus status);
    /**
     * Removes a document by identifier.
     *
     * @param id the stored document identifier
     * @return true if the document was removed
     */
    boolean delete(long id);
}
