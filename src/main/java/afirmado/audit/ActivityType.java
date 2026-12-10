package afirmado.audit;

/**
 * Defines the categories of activities stored in the audit log.
 */
public enum ActivityType {
    SIGNING,
    VERIFICATION,
    DOCUMENT_ADDITION,
    DOCUMENT_IMPORT,
    DOCUMENT_REMOVAL,
    SIGNED_DOCUMENT_STORAGE,
    KEY_GENERATION,
    KEY_ACCESS
}