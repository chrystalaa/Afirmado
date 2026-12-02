
package afirmado.events;

/**
 * AppEventType: Defines the application events that
 * can be published to registered event listeners.
 *
 * Supports the Observer design pattern.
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
    PRIVATE_KEY_UNLOCKED,
    PRIVATE_KEY_ACCESS_DENIED,
    PUBLIC_KEY_IMPORTED,
    PUBLIC_KEY_EXPORTED,

    // Verification
    SIGNATURE_IMPORTED,
    VERIFICATION_COMPLETED,
    VERIFICATION_FAILED,

    // Reporting
    REPORT_GENERATED,
    REPORT_EXPORTED
}
