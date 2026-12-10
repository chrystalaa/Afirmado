package afirmado.audit;

import java.time.LocalDateTime;

/**
 * Represents a recorded application activity, including its outcome, subject and
 * timestamp.
 */
public record ActivityRecord(
    long id,
    Long documentId,   // null when there is no document
    ActivityType activity,
    ActivityStatus status,
    LocalDateTime timestamp,
    String subject,    // optional: file name or key alias
    String detail      // optional: safe result or failure reason
) {
    public ActivityRecord {
        if (activity == null)
            throw new IllegalArgumentException("Activity type is required");

        if (status == null)
            throw new IllegalArgumentException("Activity status is required");

        if (timestamp == null)
            throw new IllegalArgumentException("Activity timestamp is required");
    }

    // Keeps existing callers working
    public ActivityRecord(long id, long documentId, ActivityType activity,
                          ActivityStatus status, LocalDateTime timestamp) {
        this(id, Long.valueOf(documentId), activity, status, timestamp, null, null);
    }
}