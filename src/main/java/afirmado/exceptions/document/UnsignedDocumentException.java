package afirmado.exceptions.document;

public class UnsignedDocumentException extends RuntimeException {

    public UnsignedDocumentException() {
        super("Document has never been signed");
    }

    public UnsignedDocumentException(String message) {
        super(message);
    }
}