package afirmado.core.keymanagement;

import java.security.NoSuchAlgorithmException;
import java.security.spec.InvalidKeySpecException;
import java.util.Arrays;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

public class SecretKeyDerivation {
    private final static int KEY_BITS = 256; // AES key size

    protected static byte[] getPassDerivedAES(char[] password, byte[] salt, int iterations) throws NoSuchAlgorithmException, InvalidKeySpecException {
        // Specifications for secret key to create
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_BITS);

        // Create salted secret key
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                                    .generateSecret(spec)
                                    .getEncoded();
        } finally {
            spec.clearPassword();
            Arrays.fill(password, '\0');
        }
    }
    
    // TODO: Create MAC for public keys
}
