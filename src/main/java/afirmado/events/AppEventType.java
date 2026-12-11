
package afirmado.events;

/**
 * Defines the application event categories used by the Observer pattern.
 */
public enum AppEventType {

    // Document Management
    DOCUMENT_ADDED,
    DOCUMENT_IMPORTED,
    DOCUMENT_REMOVED,
    SIGNED_DOCUMENT_STORED,

    // Digital Signing
    DOCUMENT_SIGNED,
    SIGNING_FAILED,
    SIGNATURE_EXPORTED,

    // Key Management and Security
    KEY_PAIR_GENERATED,
    KEY_PAIR_GENERATION_FAILED,
    KEY_ALIAS_CHANGED,
    KEY_ALIAS_CHANGE_FAILED,
    KEY_PASSWORD_CHANGED,
    KEY_PASSWORD_CHANGE_FAILED,
    KEY_PAIR_DELETED,
    KEY_PAIR_DELETION_FAILED,
    PRIVATE_KEY_UNLOCKED,
    PRIVATE_KEY_ACCESS_DENIED,

    // Verification
    SIGNATURE_IMPORTED,
    VERIFICATION_COMPLETED,
    VERIFICATION_FAILED,

    // Reporting
    REPORT_GENERATED,
    REPORT_EXPORTED
}
