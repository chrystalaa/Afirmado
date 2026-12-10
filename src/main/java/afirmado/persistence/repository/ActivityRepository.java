package afirmado.persistence.repository;

import afirmado.audit.ActivityRecord;

import java.util.List;

/**
 * Defines storage and retrieval operations for audit activities.
 */
public interface ActivityRepository {

    /**
     * Store a new activity record.
     *
     * @param record the activity record to store
     */
    void save(ActivityRecord record);

    /**
     * Retrieve all activity records, newest first.
     *
     * @return activity records, newest first
     */
    List<ActivityRecord> findAll();

    /**
     * Retrieve activity records associated with a document.
     *
     * @param documentId the stored document identifier
     * @return activity records associated with the document
     */
    List<ActivityRecord> findByDocumentId(long documentId);
}