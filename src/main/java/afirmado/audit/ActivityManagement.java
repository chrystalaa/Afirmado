
package afirmado.audit;

import afirmado.persistence.repository.ActivityRepository;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Records and retrieves audit activities through the activity repository.
 */
public class ActivityManagement {

    private final ActivityRepository repository;

    /**
     * Creates an audit activity service backed by the supplied repository.
     *
     * @param repository the activity repository
     */
    public ActivityManagement(ActivityRepository repository) {
        this.repository = repository;
    }

    /**
     * Records an activity associated with a document.
     * Maintains compatibility with existing callers.
     *
     * @param documentId the stored document identifier
     * @param activity the type of audit activity
     * @param status the activity outcome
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
     *
     * @param documentId the stored document identifier, or null for an unassociated activity
     * @param activity the type of audit activity
     * @param status the activity outcome
     * @param subject the optional subject of the activity
     * @param detail the optional activity details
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
     *
     * @param documentId the stored document identifier, or null for an unassociated activity
     * @param activity the type of audit activity
     * @param status the activity outcome
     * @param timestamp the original event timestamp
     * @param subject the optional subject of the activity
     * @param detail the optional activity details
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
     *
     * @return activity records, newest first
     */
    public List<ActivityRecord> listActivities() {
        return repository.findAll();
    }

    /**
     * Retrieves activity records for a specific document.
     *
     * @param documentId the stored document identifier
     * @return activity records for the requested document
     */
    public List<ActivityRecord> listActivitiesByDocument(long documentId) {
        return repository.findByDocumentId(documentId);
    }
}
