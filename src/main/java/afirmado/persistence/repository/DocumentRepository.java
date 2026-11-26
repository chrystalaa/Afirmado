package afirmado.persistence.repository;

import afirmado.core.document.Document;
import afirmado.core.document.StoredDocument;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository {
    long save(Document document);                    // returns the database-generated ID
    boolean update(long id, Document document);      // stores the signature after signing
    Optional<StoredDocument> findById(long id);
    List<StoredDocument> findAll();
    boolean delete(long id);
}