package afirmado.exceptions.verification;

/**
 * Thrown when report storage or retrieval fails.
 */
public class ReportStorageException extends RuntimeException {

    public ReportStorageException(String message) {
        super(message);
    }

    public ReportStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}