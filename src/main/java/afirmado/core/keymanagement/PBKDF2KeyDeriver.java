package afirmado.core.keymanagement;

import java.security.GeneralSecurityException;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Uses PBKDF2 to create a 256-bit object to be used as the symmetric key in {@link AESCBCCipher}.
 */
public class PBKDF2KeyDeriver {
    // Define key derivation algorithm 
    private static final String KDF_ALGO = "PBKDF2WithHmacSHA256";
    
    // Define length of key to output (256 bits for AES-256)
    private static final int KEY_LEN_BITS = 256;

    /**
     * Generates a byte secret key based on Password-Based Encryption (PBE)
     *
     * @param password the private-key password
     * @param salt the key derivation salt
     * @param iterations the PBKDF2 iteration count
     * @return the 32-byte derived AES key
     * @throws GeneralSecurityException if key derivation fails
     */
    public byte[] derive(char[] password, byte[] salt, int iterations) throws GeneralSecurityException {
        PBEKeySpec spec = new PBEKeySpec(password, salt, iterations, KEY_LEN_BITS);
        try {
            return SecretKeyFactory.getInstance(KDF_ALGO).generateSecret(spec).getEncoded();
        } finally {
            spec.clearPassword();
        }
    }
}
