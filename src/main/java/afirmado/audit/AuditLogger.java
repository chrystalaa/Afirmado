
package afirmado.audit;

import afirmado.events.AppEvent;
import afirmado.events.AppEventListener;
import afirmado.events.AppEventType;

import java.time.LocalDateTime;
import java.time.ZoneId;

/**
 * Listens for application events and converts supported events into persisted audit
 * records.
 *
 * Acts as a concrete observer in the Observer design pattern.
 */
public class AuditLogger implements AppEventListener {

    private final ActivityManagement activityManagement;

    /**
     * Creates an observer that records audit activities.
     *
     * @param activityManagement the service for recording audit activities
     */
    public AuditLogger(ActivityManagement activityManagement) {
        this.activityManagement = activityManagement;
    }

    @Override
    public void onEvent(AppEvent event) {

        ActivityType activity = mapActivity(event.getType());

        ActivityStatus status = mapStatus(event.getType());

        // Preserve the timestamp when the event was created.
        LocalDateTime timestamp = LocalDateTime.ofInstant(
            event.getTimestamp(),
            ZoneId.systemDefault()
        );

        String detail = event.getDetail() != null
            ? event.getDetail()
            : event.getDescription();

        // Save the event as an activity record.
        activityManagement.recordActivity(
            event.getDocumentId(),
            activity,
            status,
            timestamp,
            event.getSubject(),
            detail
        );
    }

    // Converts application events into audit activity types.
    private ActivityType mapActivity(AppEventType type) {

        return switch (type) {

            // Document activities
            case DOCUMENT_ADDED ->
                ActivityType.DOCUMENT_ADDITION;

            case DOCUMENT_IMPORTED ->
                ActivityType.DOCUMENT_IMPORT;

            case DOCUMENT_REMOVED ->
                ActivityType.DOCUMENT_REMOVAL;

            case SIGNED_DOCUMENT_STORED ->
                ActivityType.SIGNED_DOCUMENT_STORAGE;

            // Signing activities
            case DOCUMENT_SIGNED, SIGNING_FAILED ->
                ActivityType.SIGNING;

            // Verification activities
            case VERIFICATION_COMPLETED, VERIFICATION_FAILED ->
                ActivityType.VERIFICATION;

            // Key management activities
            case KEY_PAIR_GENERATED, KEY_PAIR_GENERATION_FAILED ->
                ActivityType.KEY_GENERATION;

            case PRIVATE_KEY_UNLOCKED, PRIVATE_KEY_ACCESS_DENIED ->
                ActivityType.KEY_ACCESS;

            case KEY_ALIAS_CHANGED, KEY_ALIAS_CHANGE_FAILED -> ActivityType.KEY_ALIAS_CHANGE;
            case KEY_PASSWORD_CHANGED, KEY_PASSWORD_CHANGE_FAILED -> ActivityType.KEY_PASSWORD_CHANGE;
            case KEY_PAIR_DELETED, KEY_PAIR_DELETION_FAILED -> ActivityType.KEY_DELETION;

            case SIGNATURE_EXPORTED -> ActivityType.SIGNATURE_EXPORT;
            case SIGNATURE_IMPORTED -> ActivityType.SIGNATURE_IMPORT;
            case REPORT_GENERATED -> ActivityType.REPORT_GENERATION;
            case REPORT_EXPORTED -> ActivityType.REPORT_EXPORT;
        };
    }

    // Determines whether an activity succeeded or failed.
    private ActivityStatus mapStatus(AppEventType type) {

        return switch (type) {

            case SIGNING_FAILED, VERIFICATION_FAILED, PRIVATE_KEY_ACCESS_DENIED,
                 KEY_PAIR_GENERATION_FAILED, KEY_ALIAS_CHANGE_FAILED,
                 KEY_PASSWORD_CHANGE_FAILED, KEY_PAIR_DELETION_FAILED ->
                ActivityStatus.FAILURE;

            default ->
                ActivityStatus.SUCCESS;
        };
    }
}
