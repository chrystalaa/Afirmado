
package afirmado.persistence.repository;

import afirmado.core.document.Document;
import afirmado.core.document.StoredDocument;

import java.util.List;
import java.util.Optional;

public interface DocumentRepository {

    // stores an original document
    long save(Document document);

    // retrieves one document by id
    Optional<StoredDocument> findById(long id);

    // retrieves all documents, newest first
    List<StoredDocument> findAll();

    // checks whether a document has a legacy signature
    boolean hasLegacySignature(long documentId);

    // deletes one document by id
    boolean delete(long id);

}
