package afirmado.core.document;

import afirmado.persistence.repository.DocumentRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;

public class DocumentManagement {
    private final DocumentRepository repository;

    public DocumentManagement(DocumentRepository repository) {
        this.repository = repository;
    }

    // Adds a document with no signature: ready for signing.
    public StoredDocument addDocument(byte[] content) {
        return addDocument(content, null);
    }

    // Adds a document with a signature: ready for verification.
    public StoredDocument addDocument(byte[] content, byte[] signature) {
        Document document = new Document(content, signature, LocalDateTime.now());
        long id = repository.save(document);
        return new StoredDocument(id, document);
    }

    public StoredDocument importFile(Path path) throws IOException {
        return addDocument(Files.readAllBytes(path));
    }

    // Saves the signed version of an existing document.
    // Returns false if no document has that ID.
    public boolean storeSigned(long id, Document signed) {
        if (!signed.isSigned())
            throw new IllegalArgumentException("Document is not signed");

        Optional<StoredDocument> existing = repository.findById(id);
        if (existing.isEmpty())
            return false;

        if (!Arrays.equals(existing.get().document().getContent(), signed.getContent()))
            throw new IllegalArgumentException("Signed document does not match the stored content");

        return repository.update(id, signed);
    }

    public Optional<StoredDocument> getDocument(long id) { return repository.findById(id); }
    public List<StoredDocument> listDocuments()          { return repository.findAll(); }
    public boolean removeDocument(long id)               { return repository.delete(id); }

    // Optional: lists filtered by status, using the status on Document.
    public List<StoredDocument> listReadyForSigning() {
        return listByStatus(DocumentStatus.READY_FOR_SIGNING);
    }

    public List<StoredDocument> listReadyForVerification() {
        return listByStatus(DocumentStatus.READY_FOR_VERIFICATION);
    }

    private List<StoredDocument> listByStatus(DocumentStatus status) {
        return repository.findAll().stream()
            .filter(stored -> stored.document().getStatus() == status)
            .toList();
    }
}