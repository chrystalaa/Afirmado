package afirmado.exceptions.audit;

/**
 * Indicates a failure while storing or retrieving audit activities.
 */
public class ActivityStorageException extends RuntimeException {

    public ActivityStorageException(String message) {
        super(message);
    }

    public ActivityStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}