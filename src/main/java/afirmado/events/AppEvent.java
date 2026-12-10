
package afirmado.events;

import java.time.Instant;
import java.util.Objects;

/**
 * Carries an application event type, description, timestamp and optional contextual
 * information for listeners.
 */
public class AppEvent {

    private final AppEventType type;
    private final String description;
    private final Instant timestamp;

    private final Long documentId;
    private final String subject;
    private final String detail;

    // Keeps existing callers working.
    /**
     * Creates an event with its creation timestamp.
     *
     * @param type the application event type
     * @param description the event description
     */
    public AppEvent(AppEventType type, String description) {
        this(type, description, null, null, description);
    }

    // Extended constructor for audit information.
    /**
     * Creates an event with its creation timestamp and optional audit context.
     *
     * @param type the application event type
     * @param description the event description
     * @param documentId the stored document identifier, or null when the event is not associated with a document
     * @param subject the optional event subject
     * @param detail the optional event details
     */
    public AppEvent(
            AppEventType type,
            String description,
            Long documentId,
            String subject,
            String detail) {

        this.type = Objects.requireNonNull(type);
        this.description = Objects.requireNonNull(description);
        this.timestamp = Instant.now();

        this.documentId = documentId;
        this.subject = subject;
        this.detail = detail;
    }

    public AppEventType getType() {
        return type;
    }

    public String getDescription() {
        return description;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public Long getDocumentId() {
        return documentId;
    }

    public String getSubject() {
        return subject;
    }

    public String getDetail() {
        return detail;
    }
}
