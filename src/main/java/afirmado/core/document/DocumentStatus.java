package afirmado.core.document;

// Represents the document's current state
public enum DocumentStatus {

    READY_FOR_SIGNING,        // No signature yet
    READY_FOR_VERIFICATION    // Has a signature
}