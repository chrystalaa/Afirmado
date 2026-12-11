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
    KEY_ACCESS,
    KEY_ALIAS_CHANGE,
    KEY_PASSWORD_CHANGE,
    KEY_DELETION,
    SIGNATURE_EXPORT,
    SIGNATURE_IMPORT,
    REPORT_GENERATION,
    REPORT_EXPORT;

    /** Returns a human-readable label without changing the stored enum name. */
    public String displayName() {
        return switch (this) {
            case SIGNING -> "Signing";
            case VERIFICATION -> "Verification";
            case DOCUMENT_ADDITION -> "Document Addition";
            case DOCUMENT_IMPORT -> "Document Import";
            case DOCUMENT_REMOVAL -> "Document Removal";
            case SIGNED_DOCUMENT_STORAGE -> "Signed Document Storage";
            case KEY_GENERATION -> "Key Generation";
            case KEY_ACCESS -> "Key Access";
            case KEY_ALIAS_CHANGE -> "Key Alias Change";
            case KEY_PASSWORD_CHANGE -> "Key Password Change";
            case KEY_DELETION -> "Key Deletion";
            case SIGNATURE_EXPORT -> "Signature Export";
            case SIGNATURE_IMPORT -> "Signature Import";
            case REPORT_GENERATION -> "Report Generation";
            case REPORT_EXPORT -> "Report Export";
        };
    }
}