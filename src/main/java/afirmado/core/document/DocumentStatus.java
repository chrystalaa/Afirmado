// used by the document
package afirmado.core.document;

// enum makes the status either be READY_FOR_SIGNING or READY_FOR_VERIFICATION
public enum DocumentStatus {
    READY_FOR_SIGNING,        // no signature yet
    READY_FOR_VERIFICATION    // has a signature
}