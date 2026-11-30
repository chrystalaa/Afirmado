package afirmado.core.signature;

import java.time.LocalDateTime;

public record ActivityRecord(
    long id,
    long documentId,
    ActivityType activity,
    ActivityStatus status,
    LocalDateTime timestamp
) {
    public ActivityRecord {
        if (activity == null)
            throw new IllegalArgumentException("Activity type is required");

        if (status == null)
            throw new IllegalArgumentException("Activity status is required");

        if (timestamp == null)
            throw new IllegalArgumentException("Activity timestamp is required");
    }
}