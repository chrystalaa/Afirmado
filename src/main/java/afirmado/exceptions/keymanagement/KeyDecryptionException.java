package afirmado.exceptions.keymanagement;

import java.security.GeneralSecurityException;

/**
 * Indicates that encrypted private-key bytes could not be decrypted.
 */
public class KeyDecryptionException extends GeneralSecurityException {
    public KeyDecryptionException() {
        super("Decryption failed due to password or file integrity.");
    }

    public KeyDecryptionException(String message, Throwable cause) {
        super(message, cause);
    }
}