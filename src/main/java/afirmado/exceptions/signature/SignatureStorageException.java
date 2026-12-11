package afirmado.exceptions.signature;

/**
 * Thrown when the signature storage fails (database error, no space left, etc.).
 */
public class SignatureStorageException extends RuntimeException {
    public SignatureStorageException(String message) {
        super(message);
    }

    public SignatureStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}