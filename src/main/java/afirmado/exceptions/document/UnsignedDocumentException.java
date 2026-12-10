package afirmado.exceptions.document;

/**
 * Indicates that an operation requires a signed document.
 */
public class UnsignedDocumentException extends RuntimeException {

    public UnsignedDocumentException() {
        super("Document has never been signed");
    }

    public UnsignedDocumentException(String message) {
        super(message);
    }
}