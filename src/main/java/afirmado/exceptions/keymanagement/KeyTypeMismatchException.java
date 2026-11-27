package afirmado.exceptions.keymanagement;

import java.security.GeneralSecurityException;

public class KeyTypeMismatchException extends GeneralSecurityException {
    public KeyTypeMismatchException() {
        super("Operation uses a different provider from the key.");
    }

    public KeyTypeMismatchException(String expected, String actual) {
        super("Expected a " + expected + " key but got " + actual);
    }
}