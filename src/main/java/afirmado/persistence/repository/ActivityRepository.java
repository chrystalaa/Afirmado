
package afirmado.persistence.repository;

import afirmado.core.signature.ActivityRecord;

import java.util.List;

public interface ActivityRepository {

    // Store a new activity record
    void save(ActivityRecord record);

    // Retrieve all activity records, newest first
    List<ActivityRecord> findAll();

    // Retrieve activity records associated with a document
    List<ActivityRecord> findByDocumentId(long documentId);
}
