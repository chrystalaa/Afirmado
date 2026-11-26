package afirmado.exceptions.document;

// Thrown when the storage layer fails.
// Carries a message (what failed) and a cause (the original error).
public class DocumentStorageException extends RuntimeException {

    public DocumentStorageException(String message) {
        super(message);
    }

    public DocumentStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}
