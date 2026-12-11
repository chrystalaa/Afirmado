package afirmado.core.document;

import afirmado.core.signature.SignatureRecord;
import afirmado.persistence.repository.DocumentRepository;
import afirmado.persistence.repository.SignatureRepository;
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

/**
 * Coordinates document storage, import, removal and signature records through
 * repositories.
 *
 * Publishes document lifecycle events when an event publisher is configured.
 */
public class DocumentManagement {

    private final DocumentRepository repository;
    private final SignatureRepository signatureRepository;
    private final EventPublisher eventPublisher;

    /**
     * Creates a document management service with the supplied collaborators.
     *
     * @param repository the document repository
     */
    public DocumentManagement(DocumentRepository repository) {
        this(repository, null, null);
    }

    /**
     * Creates a document management service with the supplied collaborators.
     *
     * @param repository the document repository
     * @param signatureRepository the optional repository for detached signature records
     */
    public DocumentManagement(
            DocumentRepository repository,
            SignatureRepository signatureRepository) {
        this(repository, signatureRepository, null);
    }

    /**
     * Creates a document management service with the supplied collaborators.
     *
     * @param repository the document repository
     * @param eventPublisher the optional publisher for document events
     */
    public DocumentManagement(
            DocumentRepository repository,
            EventPublisher eventPublisher) {
        this(repository, null, eventPublisher);
    }

    /**
     * Creates a document management service with the supplied collaborators.
     *
     * @param repository the document repository
     * @param signatureRepository the optional repository for detached signature records
     * @param eventPublisher the optional publisher for document events
     */
    public DocumentManagement(
            DocumentRepository repository,
            SignatureRepository signatureRepository,
            EventPublisher eventPublisher) {

        this.repository = repository;
        this.signatureRepository = signatureRepository;
        this.eventPublisher = eventPublisher;
    }

    /**
     * Stores unsigned content and returns the assigned document ID with the document.
     *
     * @param content the original document bytes
     * @return the stored document and its assigned identifier
     */
    public StoredDocument addDocument(byte[] content) {
        return addDocument(content, null);
    }

    /**
     * Stores content with an optional legacy signature.
     *
     * @param content the original document bytes
     * @param signature the legacy signature bytes, or null for an unsigned document
     * @return the stored document and its assigned identifier
     */
    public StoredDocument addDocument(byte[] content, byte[] signature) {

        Document document = new Document(
            content,
            signature,
            LocalDateTime.now()
        );

        long id = repository.save(document);

        publishEvent(
            AppEventType.DOCUMENT_ADDED,
            signature == null
                ? "Unsigned document added"
                : "Signed document added",
            id,
            null,
            signature == null
                ? "Document stored and ready for signing"
                : "Document stored and ready for verification"
        );

        return new StoredDocument(id, document);
    }

    /**
     * Imports a file as an unsigned document and publishes its import event.
     *
     * @param path the source file path
     * @return the imported document and its assigned identifier
     * @throws IOException if the source file cannot be read
     */
    public StoredDocument importFile(Path path) throws IOException {

        Document document = prepareFile(path);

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

    /** Reads a document for signing without adding a database record. */
    public Document prepareFile(Path path) throws IOException {
        return new Document(Files.readAllBytes(path), null, LocalDateTime.now(),
                path.getFileName().toString());
    }

    /** Persists the original document and its first signature in one transaction. */
    public long storeNewSignedDocument(Document document, byte[] signature,
            String keyAlias, String algorithm, LocalDateTime signedAt) {
        if (signatureRepository == null) {
            throw new IllegalStateException("Signature repository is not configured");
        }
        long id = repository.saveWithSignature(document, signature, keyAlias, algorithm, signedAt);
        publishEvent(AppEventType.DOCUMENT_IMPORTED, "Document imported", id,
                document.getOriginalName().orElse(null), "Signed document stored successfully");
        return id;
    }

    /**
     * Updates the legacy signed representation only when the original bytes match the
     * stored document.
     *
     * @param id the stored document identifier
     * @param signed the signed document with the original content
     * @return true if the stored document was updated; false if it was not found
     * @throws IllegalArgumentException if the supplied document is unsigned, null or differs from the stored content
     */
    public boolean storeSigned(long id, Document signed) {

        if (signed == null || !signed.isSigned()) {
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

    /**
     * Stores a detached signature and rejects duplicate signatures by the same alias
     * for identical document content.
     *
     * @param record the detached signature record to store
     * @throws IllegalStateException if signature storage is not configured
     * @throws IllegalArgumentException if the document is missing or the alias has already signed identical content
     */
    public void addSignature(SignatureRecord record) {

        if (signatureRepository == null) {
            throw new IllegalStateException(
                "Signature repository is not configured"
            );
        }

        Optional<StoredDocument> target =
            repository.findById(record.documentId());

        if (target.isEmpty()) {
            throw new IllegalArgumentException("Document does not exist");
        }

        byte[] targetContent = target.get().document().getContent();

        boolean alreadySigned = repository.findAll().stream()
            .filter(doc -> Arrays.equals(
                doc.document().getContent(), targetContent
            ))
            .anyMatch(doc -> signatureRepository
                .findByDocumentId(doc.id())
                .stream()
                .anyMatch(signature ->
                    signature.keyAlias().equals(record.keyAlias())
                )
            );

        if (alreadySigned) {
            throw new IllegalArgumentException(
                "This key alias has already signed this document"
            );
        }

        signatureRepository.save(record);
    }
    /**
     * Retrieves detached signatures associated with a stored document.
     *
     * @param documentId the stored document identifier
     * @return detached signatures for the document, or an empty list if none exist
     * @throws IllegalStateException if signature storage is not configured
     */
    public List<SignatureRecord> getSignatures(long documentId) {

        if (signatureRepository == null) {
            throw new IllegalStateException(
                "Signature repository is not configured"
            );
        }

        return signatureRepository.findByDocumentId(documentId);
    }

    /**
     * Checks whether the document contains a legacy embedded signature.
     *
     * @param documentId the stored document identifier
     * @return true if a legacy signature exists for the document
     */
    public boolean hasLegacySignature(long documentId) {
        Optional<StoredDocument> stored = repository.findById(documentId);

        if (stored.isEmpty()) {
            return false;
        }

        return stored.get().document().isSigned();
    }

    /**
     * Checks whether the alias has a detached signature for the specified document ID.
     *
     * @param documentId the stored document identifier
     * @param keyAlias the alias of the signing or verification key
     * @return true if the alias already has a detached signature for the document
     * @throws IllegalStateException if signature storage is not configured
     */
    public boolean hasAliasSigned(long documentId, String keyAlias) {

        if (signatureRepository == null) {
            throw new IllegalStateException(
                "Signature repository is not configured"
            );
        }

        return signatureRepository.existsByDocumentIdAndAlias(
            documentId, keyAlias
        );
    }

    /**
     * Looks up a document in persistent storage.
     *
     * @param id the stored document identifier
     * @return the stored document, or an empty optional if not found
     */
    public Optional<StoredDocument> getDocument(long id) {
        return repository.findById(id);
    }

    /**
     * Retrieves stored documents.
     *
     * @return all stored documents
     */
    public List<StoredDocument> listDocuments() {
        return repository.findAll();
    }

    /**
     * Removes the document and, when configured, its associated signature records.
     *
     * @param id the stored document identifier
     * @return true if the document was removed
     */
    public boolean removeDocument(long id) {

        boolean removed = repository.delete(id);

        if (removed && signatureRepository != null) {
            signatureRepository.deleteByDocumentId(id);
        }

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

    /**
     * Lists documents without detached signatures, or uses legacy status when no
     * signature repository is configured.
     *
     * @return documents selected as ready for signing
     */
    public List<StoredDocument> listReadyForSigning() {

        if (signatureRepository == null) {
            return repository.findByStatus(
                DocumentStatus.READY_FOR_SIGNING
            );
        }

        return repository.findAll().stream()
            .filter(doc -> signatureRepository
                .findByDocumentId(doc.id()).isEmpty())
            .toList();
    }

    /**
     * Lists documents with detached signatures, or uses legacy status when no signature
     * repository is configured.
     *
     * @return documents selected as ready for verification
     */
    public List<StoredDocument> listReadyForVerification() {

        if (signatureRepository == null) {
            return repository.findByStatus(
                DocumentStatus.READY_FOR_VERIFICATION
            );
        }

        return repository.findAll().stream()
            .filter(doc -> !signatureRepository
                .findByDocumentId(doc.id()).isEmpty())
            .toList();
    }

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

