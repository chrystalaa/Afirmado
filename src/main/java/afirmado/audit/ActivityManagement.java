
package afirmado.audit;

import afirmado.persistence.repository.ActivityRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * ActivityManagement:
 * Handles the creation, storage, and retrieval of activity records.
 */
public class ActivityManagement {

    private final ActivityRepository repository;

    public ActivityManagement(ActivityRepository repository) {
        this.repository = repository;
    }

    /**
     * Records an activity associated with a document.
     * Maintains compatibility with existing callers.
     */
    public void recordActivity(
            long documentId,
            ActivityType activity,
            ActivityStatus status) {

        recordActivity(
            Long.valueOf(documentId),
            activity,
            status,
            null,
            null
        );
    }

    /**
     * Records an activity using the current timestamp.
     */
    public void recordActivity(
            Long documentId,
            ActivityType activity,
            ActivityStatus status,
            String subject,
            String detail) {

        recordActivity(
            documentId,
            activity,
            status,
            LocalDateTime.now(),
            subject,
            detail
        );
    }

    /**
     * Records an activity using the supplied timestamp.
     * Used by AuditLogger to preserve the original event time.
     */
    public void recordActivity(
            Long documentId,
            ActivityType activity,
            ActivityStatus status,
            LocalDateTime timestamp,
            String subject,
            String detail) {

        repository.save(new ActivityRecord(
            0,
            documentId,
            activity,
            status,
            timestamp,
            subject,
            detail
        ));
    }

    /**
     * Retrieves all activity records, newest first.
     */
    public List<ActivityRecord> listActivities() {
        return repository.findAll();
    }

    /**
     * Retrieves activity records for a specific document.
     */
    public List<ActivityRecord> listActivitiesByDocument(long documentId) {
        return repository.findByDocumentId(documentId);
    }
}
