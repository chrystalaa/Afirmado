package afirmado.persistence.repository;

import afirmado.core.signature.SignatureRecord;

import java.util.List;
import java.util.Optional;

public interface SignatureRepository {
    void save(SignatureRecord record);                          // inserts, or replaces the document's signature
    Optional<SignatureRecord> findByDocumentId(long documentId);
    List<SignatureRecord> findAll();                            // newest first
    boolean delete(long documentId);
}