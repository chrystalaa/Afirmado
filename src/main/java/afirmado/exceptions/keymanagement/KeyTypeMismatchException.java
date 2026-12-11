package afirmado.exceptions.keymanagement;

import java.security.spec.InvalidKeySpecException;

/**
 * Indicates that encoded key bytes cannot be reconstructed as a supported key type.
 */
public class KeyTypeMismatchException extends InvalidKeySpecException {
    public KeyTypeMismatchException() {
        super("Operation uses a different provider from the key.");
    }

    public KeyTypeMismatchException(String message) {
        super(message);
    }
}