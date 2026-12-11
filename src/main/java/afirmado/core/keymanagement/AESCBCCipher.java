package afirmado.core.keymanagement;

import java.security.GeneralSecurityException;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import javax.crypto.spec.IvParameterSpec;

/**
 * Uses encoded bytes of 256-bit key, initialization vector, and keys to create an AES cipher.
 *
 * Uses CBC mode with PKCS5 padding; ciphertext is not authenticated.
 */

public class AESCBCCipher {
    private static final String TRANSFORMATION = "AES/CBC/PKCS5Padding";
    private static final int IV_LEN = 16;

    public int ivLength() { 
        return IV_LEN; 
    }

    /**
     * Encrypts key using {@link javax.crypto.Cipher} encryption mode.
     *
     * @param key the AES key bytes
     * @param iv the initialization vector
     * @param plain the plaintext bytes
     * @return the encrypted bytes
     * @throws GeneralSecurityException if cipher initialization or encryption fails
     */
    public byte[] encrypt(byte[] key, byte[] iv, byte[] plain) throws GeneralSecurityException {
        return run(Cipher.ENCRYPT_MODE, key, iv, plain);
    }

    /**
     * Encrypts key using {@link javax.crypto.Cipher} decryption mode.
     *
     * This method performs decryption, not encryption.
     *
     * @param key the AES key bytes
     * @param iv the initialization vector
     * @param encrypted the ciphertext bytes
     * @return the decrypted bytes
     * @throws GeneralSecurityException if cipher initialization or decryption fails
     */
    public byte[] decrypt(byte[] key, byte[] iv, byte[] encrypted) throws GeneralSecurityException {
        return run(Cipher.DECRYPT_MODE, key, iv, encrypted);
    }

    /** Initializes {@link javax.crypto.Cipher} using given parameters in AES-256 with PKCS5 (basis of PKCS8) storage */
    private byte[] run(int mode, byte[] key, byte[] iv, byte[] input) throws GeneralSecurityException {
        Cipher c = Cipher.getInstance(TRANSFORMATION);
        c.init(mode, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
        return c.doFinal(input);
    }
}
