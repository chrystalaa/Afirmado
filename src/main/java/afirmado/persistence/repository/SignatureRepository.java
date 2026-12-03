
package afirmado.persistence.repository;

import afirmado.core.signature.SignatureRecord;

import java.util.List;

public interface SignatureRepository {

    // stores one signature record
    void save(SignatureRecord record);

    // returns all signatures belonging to one document
    List<SignatureRecord> findByDocumentId(long documentId);

    // returns all signature records, newest first
    List<SignatureRecord> findAll();

    // checks whether an alias already signed a document
    boolean existsByDocumentIdAndAlias(long documentId, String keyAlias);

    // deletes all signatures belonging to one document
    boolean deleteByDocumentId(long documentId);
}
