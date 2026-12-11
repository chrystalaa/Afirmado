package afirmado.exceptions.verification;

/**
 * Indicates a failure while preparing or performing document verification.
 */
public class VerificationException extends Exception {
    public VerificationException(String message) {
        super(message);
    }

    public VerificationException(String message, Throwable cause) {
        super(message, cause);
    }
}
