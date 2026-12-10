package afirmado.exceptions.verification;

/**
 * Indicates a failure in verification report persistence.
 */
public class ReportStorageException extends RuntimeException {

    public ReportStorageException(String message) {
        super(message);
    }

    public ReportStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}