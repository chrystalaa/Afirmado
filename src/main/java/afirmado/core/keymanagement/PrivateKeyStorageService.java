package afirmado.core.keymanagement;

import java.nio.ByteBuffer;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.spec.GCMParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public class PrivateKeyStorageService {

    // Constants for salting and encryption
    private static final int SALT_LEN = 16; // bytes 
    private static final int IV_LEN = 12; // bytes (96-bit)
    private static final int ITERATION_COUNT = 600000; // hash n times, std for PBKDF2-HMAC-SHA256
    private static final int TAG_BITS = 128; // GCM tag length
    private static final int HEADER_LEN = 4 + SALT_LEN;

    private static final SecureRandom RNG = new SecureRandom();

    public static byte[] storeKey(String alias, PrivateKey privateKey, char[] password)
            throws GeneralSecurityException {
        byte[] salt = randomBytes(SALT_LEN);
        byte[] iv = randomBytes(IV_LEN);

        // Create header for PKCS-8 file
        byte[] header = ByteBuffer.allocate(HEADER_LEN)
                                  .putInt(ITERATION_COUNT)
                                  .put(salt)
                                  .array();

        // byte-equiv of priv key
        byte[] priv = privateKey.getEncoded();

        try {
            byte[] cipherText = crypt(Cipher.ENCRYPT_MODE, password, salt, ITERATION_COUNT, iv, header, priv);
            return ByteBuffer.allocate(HEADER_LEN + IV_LEN + cipherText.length)
                             .put(header).put(iv).put(cipherText)
                             .array();
        } finally {
            Arrays.fill(priv, (byte) 0);
        }
    }

    public static PrivateKey loadKey(byte[] blob, char[] password, String algo)
            throws GeneralSecurityException {

        // Invalid blob check
        if (blob == null || blob.length < HEADER_LEN + IV_LEN + TAG_BITS / 8) {
            throw new IllegalArgumentException("Blob too short or empty.");
        }

        ByteBuffer buf = ByteBuffer.wrap(blob);

        // Parse header
        int iterations = buf.getInt();
        byte[] salt = new byte[SALT_LEN]; buf.get(salt);

        // Copy header
        byte[] header = Arrays.copyOfRange(blob, 0, HEADER_LEN);

        // Parse IV and encrypted
        byte[] iv = new byte[IV_LEN]; buf.get(iv);
        byte[] cipherText = new byte[buf.remaining()]; buf.get(cipherText);

        byte[] pkcs8 = crypt(Cipher.DECRYPT_MODE, password, salt, iterations, iv, header, cipherText);
        try {
            return KeyFactory.getInstance(algo)
                             .generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
        } finally {
            Arrays.fill(pkcs8, (byte) 0);
        }
    }

    // Orchestrator for load and store: derives AES key, run GCM with header as AAD, wipe key
    private static byte[] crypt(int mode, char[] password, byte[] salt, int iterations,
                                byte[] iv, byte[] header, byte[] input)
            throws GeneralSecurityException {
        // Generate AES key
        byte[] aesKey = SecretKeyService.derivePasswordAES(password, salt, iterations);
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(mode, new SecretKeySpec(aesKey, "AES"), new GCMParameterSpec(TAG_BITS, iv));
            cipher.updateAAD(header);
            return cipher.doFinal(input);
        } finally {
            Arrays.fill(aesKey, (byte) 0);
        }
    }

    private static byte[] randomBytes(int n) {
        // Allocate space
        byte[] b = new byte[n];

        // Create random bytes fit for space
        RNG.nextBytes(b);
        return b;
    }
}