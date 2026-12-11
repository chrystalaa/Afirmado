
package afirmado.persistence.repository;

import afirmado.core.signature.SignatureRecord;

import java.util.List;

/**
 * Defines persistence operations for detached signatures associated with documents.
 */
public interface SignatureRepository {

    /**
     * stores one signature record
     *
     * @param record the detached signature record to store
     */
    void save(SignatureRecord record);

    /**
     * returns all signatures belonging to one document
     *
     * @param documentId the stored document identifier
     * @return the detached signatures for the specified document
     */
    List<SignatureRecord> findByDocumentId(long documentId);

    /**
     * returns all signature records, newest first
     *
     * @return all detached signatures, newest first
     */
    List<SignatureRecord> findAll();

    /**
     * checks whether an alias already signed a document
     *
     * @param documentId the stored document identifier
     * @param keyAlias the alias of the signing or verification key
     * @return true if a matching signature exists
     */
    boolean existsByDocumentIdAndAlias(long documentId, String keyAlias);

    /**
     * deletes all signatures belonging to one document
     *
     * @param documentId the stored document identifier
     * @return true if at least one signature was deleted
     */
    boolean deleteByDocumentId(long documentId);
}
