package afirmado.exceptions.document;

// Thrown when a document has no content (null or zero bytes).
public class EmptyDocumentException extends RuntimeException {

    public EmptyDocumentException() {
        super("Document is empty");
    }

    public EmptyDocumentException(String message) {
        super(message);
    }
}