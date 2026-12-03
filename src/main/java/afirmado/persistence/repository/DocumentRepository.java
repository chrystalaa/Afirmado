package afirmado.persistence.repository;

import afirmado.core.document.Document;
import afirmado.core.document.DocumentStatus;
import afirmado.core.document.StoredDocument;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository {
    long save(Document document);
    boolean update(long id, Document document);
    Optional<StoredDocument> findById(long id);
    List<StoredDocument> findAll();
    List<StoredDocument> findByStatus(DocumentStatus status);
    boolean delete(long id);
}
