package afirmado.exceptions.audit;

public class ActivityStorageException extends RuntimeException {

    public ActivityStorageException(String message) {
        super(message);
    }

    public ActivityStorageException(String message, Throwable cause) {
        super(message, cause);
    }
}