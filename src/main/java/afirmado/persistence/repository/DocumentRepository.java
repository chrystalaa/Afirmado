package afirmado.persistence.repository;

import afirmado.core.document.Document;
import afirmado.core.document.DocumentStatus;
import afirmado.core.document.StoredDocument;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository {
    long save(Document document);                       // goes to the table matching its signed state
    boolean update(long id, Document document);         // moves unsigned -> signed (or replaces the signature)
    Optional<StoredDocument> findById(long id);         // looks in both tables
    List<StoredDocument> findAll();                     // both tables, newest first
    List<StoredDocument> findByStatus(DocumentStatus status);
    boolean delete(long id);                            // removes from whichever table has it
}