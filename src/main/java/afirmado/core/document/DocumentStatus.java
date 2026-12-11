package afirmado.core.document;

/**
 * Defines whether a document is ready for signing or verification.
 */
public enum DocumentStatus {

    READY_FOR_SIGNING,        // No signature yet
    READY_FOR_VERIFICATION    // Has a signature
}