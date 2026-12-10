package afirmado.exceptions.document;

/**
 * Indicates that a document has no content.
 */
public class EmptyDocumentException extends RuntimeException {

    public EmptyDocumentException() {
        super("Document is empty");
    }

    public EmptyDocumentException(String message) {
        super(message);
    }
}