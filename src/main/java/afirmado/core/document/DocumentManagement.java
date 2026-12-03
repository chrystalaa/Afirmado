
package afirmado.core.document;

import afirmado.core.signature.SignatureRecord;
import afirmado.persistence.repository.DocumentRepository;
import afirmado.persistence.repository.SignatureRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public class DocumentManagement {

    private final DocumentRepository documentRepository;
    private final SignatureRepository signatureRepository;

    // connects document and signature storage
    public DocumentManagement(
            DocumentRepository documentRepository,
            SignatureRepository signatureRepository) {

        this.documentRepository = documentRepository;
        this.signatureRepository = signatureRepository;
    }

    // stores an original document
    public StoredDocument addDocument(byte[] content) {
        Document document = new Document(content);
        long id = documentRepository.save(document);

        return new StoredDocument(id, document);
    }

    // imports a file as an original document
    public StoredDocument importFile(Path path) throws IOException {
        return addDocument(Files.readAllBytes(path));
    }

    // stores one signature for an existing document
    public void addSignature(SignatureRecord record) {
        if (documentRepository.findById(record.documentId()).isEmpty()) {
            throw new IllegalArgumentException("Document does not exist");
        }

        if (signatureRepository.existsByDocumentIdAndAlias(
                record.documentId(), record.keyAlias())) {
            throw new IllegalArgumentException(
                "This key alias has already signed this document"
            );
        }

        signatureRepository.save(record);
    }

    // retrieves all signatures belonging to a document
    public List<SignatureRecord> getSignatures(long documentId) {
        return signatureRepository.findByDocumentId(documentId);
    }

    // checks whether a document has a legacy signature
    public boolean hasLegacySignature(long documentId) {
        return documentRepository.hasLegacySignature(documentId);
    }

    // checks whether an alias already signed a document
    public boolean hasAliasSigned(long documentId, String keyAlias) {
        return signatureRepository.existsByDocumentIdAndAlias(
            documentId, keyAlias
        );
    }

    // retrieves one document
    public Optional<StoredDocument> getDocument(long id) {
        return documentRepository.findById(id);
    }

    // retrieves all documents
    public List<StoredDocument> listDocuments() {
        return documentRepository.findAll();
    }

    // removes a document and its signatures
    public boolean removeDocument(long id) {
        boolean deleted = documentRepository.delete(id);
        signatureRepository.deleteByDocumentId(id);
        return deleted;
    }

    // lists documents that have no signatures yet
    public List<StoredDocument> listReadyForSigning() {
        return documentRepository.findAll().stream()
            .filter(doc -> signatureRepository
                .findByDocumentId(doc.id()).isEmpty())
            .toList();
    }

    // lists documents that have at least one signature
    public List<StoredDocument> listReadyForVerification() {
        return documentRepository.findAll().stream()
            .filter(doc -> !signatureRepository
                .findByDocumentId(doc.id()).isEmpty())
            .toList();
    }
}
