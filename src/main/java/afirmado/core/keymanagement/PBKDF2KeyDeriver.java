package afirmado.core.keymanagement;

import java.security.GeneralSecurityException;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class PBKDF2KeyDeriver {
    private static final String KDF_ALGO = "PBKDF2WithHmacSHA256";
    private static final int KEY_LEN_BITS = 256;

    public byte[] derive(char[] password, byte[] salt, int iterations) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_LEN_BITS);
        try {
            return SecretKeyFactory.getInstance(KDF_ALGO).generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }
}
