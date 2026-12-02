
package afirmado.core.document;

import afirmado.persistence.repository.DocumentRepository;
import afirmado.events.AppEvent;
import afirmado.events.AppEventType;
import afirmado.events.EventPublisher;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

// Add Documents
// Determines by status (Verification / Signing)
// Get, List, Remove

public class DocumentManagement {

    private final DocumentRepository repository;
    private final EventPublisher eventPublisher;

    // Keeps compatibility with existing callers.
    public DocumentManagement(DocumentRepository repository) {
        this(repository, null);
    }

    // Constructor with event publisher.
    public DocumentManagement(
            DocumentRepository repository,
            EventPublisher eventPublisher) {

        this.repository = repository;
        this.eventPublisher = eventPublisher;
    }

    // Stores a document with no signature: ready for signing.
    public StoredDocument addDocument(byte[] content) {
        return addDocument(content, null);
    }

    // Stores a document as given.
    // With a signature, it is ready for verification.
    public StoredDocument addDocument(byte[] content, byte[] signature) {

        Document document = new Document(
            content,
            signature,
            LocalDateTime.now()
        );

        long id = repository.save(document);

        if (signature == null) {

            publishEvent(
                AppEventType.DOCUMENT_ADDED,
                "Unsigned document added",
                id,
                null,
                "Document stored and ready for signing"
            );

        } else {

            publishEvent(
                AppEventType.DOCUMENT_ADDED,
                "Signed document added",
                id,
                null,
                "Document stored and ready for verification"
            );
        }

        return new StoredDocument(id, document);
    }

    // Imports and stores a document from a file.
    public StoredDocument importFile(Path path) throws IOException {

        byte[] content = Files.readAllBytes(path);

        Document document = new Document(
            content,
            null,
            LocalDateTime.now()
        );

        long id = repository.save(document);

        publishEvent(
            AppEventType.DOCUMENT_IMPORTED,
            "Document imported",
            id,
            path.getFileName().toString(),
            "Document successfully imported"
        );

        return new StoredDocument(id, document);
    }

    // Records the signed version of an existing document.
    // Returns false if no document has that ID.
    public boolean storeSigned(long id, Document signed) {

        if (!signed.isSigned()) {
            throw new IllegalArgumentException("Document is not signed");
        }

        Optional<StoredDocument> existing = repository.findById(id);

        if (existing.isEmpty()) {
            return false;
        }

        if (!Arrays.equals(
                existing.get().document().getContent(),
                signed.getContent())) {

            throw new IllegalArgumentException(
                "Signed document does not match the stored content"
            );
        }

        boolean updated = repository.update(id, signed);

        if (updated) {
            publishEvent(
                AppEventType.SIGNED_DOCUMENT_STORED,
                "Signed document stored",
                id,
                null,
                "Signed version successfully stored"
            );
        }

        return updated;
    }

    // Retrieves a document by ID.
    public Optional<StoredDocument> getDocument(long id) {
        return repository.findById(id);
    }

    // Retrieves all documents.
    public List<StoredDocument> listDocuments() {
        return repository.findAll();
    }

    // Removes a document.
    public boolean removeDocument(long id) {

        boolean removed = repository.delete(id);

        if (removed) {
            publishEvent(
                AppEventType.DOCUMENT_REMOVED,
                "Document removed",
                id,
                null,
                "Document successfully removed"
            );
        }

        return removed;
    }

    // Retrieves documents without signatures.
    public List<StoredDocument> listReadyForSigning() {
        return repository.findByStatus(
            DocumentStatus.READY_FOR_SIGNING
        );
    }

    // Retrieves documents with signatures.
    public List<StoredDocument> listReadyForVerification() {
        return repository.findByStatus(
            DocumentStatus.READY_FOR_VERIFICATION
        );
    }

    // Sends an event to all registered listeners.
    private void publishEvent(
            AppEventType type,
            String description,
            Long documentId,
            String subject,
            String detail) {

        if (eventPublisher != null) {

            eventPublisher.publish(
                new AppEvent(
                    type,
                    description,
                    documentId,
                    subject,
                    detail
                )
            );
        }
    }
}
