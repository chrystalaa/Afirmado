// the audit logger
package afirmado.audit;

import afirmado.persistence.repository.ActivityRepository;

import java.time.LocalDateTime;
import java.util.List;

public class ActivityManagement {

    private final ActivityRepository repository;

    public ActivityManagement(ActivityRepository repository) {
        this.repository = repository;
    }

    // For existing callers
    public void recordActivity(
            long documentId,
            ActivityType activity,
            ActivityStatus status) {

        recordActivity(Long.valueOf(documentId), activity, status, null, null);
    }

    // documentId, subject and detail may be null
    public void recordActivity(
            Long documentId,
            ActivityType activity,
            ActivityStatus status,
            String subject,
            String detail) {

        repository.save(new ActivityRecord(
            0, // Database generates the actual ID
            documentId,
            activity,
            status,
            LocalDateTime.now(),
            subject,
            detail
        ));
    }

    // Retrieves all activity records, newest first
    public List<ActivityRecord> listActivities() {
        return repository.findAll();
    }

    // Retrieves activity records for a specific document
    public List<ActivityRecord> listActivitiesByDocument(long documentId) {
        return repository.findByDocumentId(documentId);
    }
}