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

public class DocumentManagement {

    private final DocumentRepository repository;
    private final SignatureRepository signatureRepository;
    private final EventPublisher eventPublisher;

    public DocumentManagement(DocumentRepository repository) {
        this(repository, null, null);
    }

    public DocumentManagement(
            DocumentRepository repository,
            SignatureRepository signatureRepository) {
        this(repository, signatureRepository, null);
    }

    public DocumentManagement(
            DocumentRepository repository,
            EventPublisher eventPublisher) {
        this(repository, null, eventPublisher);
    }

    public DocumentManagement(
            DocumentRepository repository,
            SignatureRepository signatureRepository,
            EventPublisher eventPublisher) {

        this.repository = repository;
        this.signatureRepository = signatureRepository;
        this.eventPublisher = eventPublisher;
    }

    public StoredDocument addDocument(byte[] content) {
        return addDocument(content, null);
    }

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
    public List<SignatureRecord> getSignatures(long documentId) {

        if (signatureRepository == null) {
            throw new IllegalStateException(
                "Signature repository is not configured"
            );
        }

        return signatureRepository.findByDocumentId(documentId);
    }

    public boolean hasLegacySignature(long documentId) {
        Optional<StoredDocument> stored = repository.findById(documentId);

        if (stored.isEmpty()) {
            return false;
        }

        return stored.get().document().isSigned();
    }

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

    public Optional<StoredDocument> getDocument(long id) {
        return repository.findById(id);
    }

    public List<StoredDocument> listDocuments() {
        return repository.findAll();
    }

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

