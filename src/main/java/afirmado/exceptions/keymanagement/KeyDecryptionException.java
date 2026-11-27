package afirmado.exceptions.keymanagement;

import java.security.GeneralSecurityException;

public class KeyDecryptionException extends GeneralSecurityException {
    public KeyDecryptionException() {
        super("Decryption failed due to password or file integrity.");
    }

    public KeyDecryptionException(String message, Throwable cause) {
        super(message, cause);
    }
}