
package afirmado.core.signature;

import afirmado.persistence.repository.ActivityRepository;

import java.time.LocalDateTime;
import java.util.List;

public class ActivityManagement {

    private final ActivityRepository repository;

    public ActivityManagement(ActivityRepository repository) {
        this.repository = repository;
    }

    // Records a new signing or verification activity
    public void recordActivity(
            long documentId,
            ActivityType activity,
            ActivityStatus status) {

        ActivityRecord record = new ActivityRecord(
            0, // Database generates the actual ID
            documentId,
            activity,
            status,
            LocalDateTime.now()
        );

        repository.save(record);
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
