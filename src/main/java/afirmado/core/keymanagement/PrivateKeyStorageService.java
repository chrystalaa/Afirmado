package afirmado.core.keymanagement;

import java.security.*;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.KeySpec;
import java.util.Arrays;

import javax.crypto.spec.*;
import javax.crypto.*;

import java.io.File;
import java.io.FileInputStream;
import java.nio.ByteBuffer;
import java.security.spec.PKCS8EncodedKeySpec;

public class PrivateKeyStorageService {

    // Constants for salting and encryption
    private static final int SALT_LEN = 16; // bytes 
    private static final int IV_LEN = 12; // bytes (96-bit)
    private static final int KEY_BITS = 256; // secret key size
    private static final int ITERATION_COUNT = 600000; // hash n times, std for PBKDF2-HMAC-SHA256
    private static final int TAG_BITS = 128; // GCM tag length
    private static final int HEADER_LEN = 4 + SALT_LEN;

    private static final SecureRandom RNG = new SecureRandom();

    private static byte[] getSecretKey(char[] password, byte[] salt, int iterations) throws NoSuchAlgorithmException, InvalidKeySpecException{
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

    public static byte[] storeKey(String alias, PrivateKey privateKey, char[] password) throws GeneralSecurityException {
        byte[] salt = new byte[SALT_LEN];
        byte[] IV = new byte[IV_LEN];
        RNG.nextBytes(salt);
        RNG.nextBytes(IV);
        
        // Create header for PKCS-8 file
        byte[] header = ByteBuffer.allocate(HEADER_LEN)
                                  .putInt(ITERATION_COUNT)
                                  .put(salt)
                                  .array();
        
        // Generate AES key and byte-equiv of priv key 
        byte[] aesKey = getSecretKey(password, salt, ITERATION_COUNT);
        byte[] priv = privateKey.getEncoded();
        
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.ENCRYPT_MODE, new SecretKeySpec(aesKey, "AES"), new GCMParameterSpec(TAG_BITS, IV));
            cipher.updateAAD(header);
            byte[] cipherText = cipher.doFinal(priv);
            
            return ByteBuffer.allocate(HEADER_LEN + IV_LEN + cipherText.length).put(header).put(IV).put(cipherText).array();
        } finally {
            Arrays.fill(aesKey, (byte) 0);
            Arrays.fill(priv, (byte) 0);
        }
    }

    public static PrivateKey loadKey(byte[] blob, char[] password, String algo) throws GeneralSecurityException {
        
        // Check if parsed file is empty or of same length
        if (blob == null || blob.length < HEADER_LEN + IV_LEN + TAG_BITS / 8) {
            throw new IllegalArgumentException("Blob too short or empty.");
        }

        ByteBuffer buf = ByteBuffer.wrap(blob);

        // Parse header
        int iterations = buf.getInt();
        byte[] salt = new byte[SALT_LEN];
        buf.get(salt);

        // Copy header
        byte[] header = Arrays.copyOfRange(blob, 0, HEADER_LEN);

        // Parse IV and encrypted
        byte[] iv = new byte[IV_LEN];
        buf.get(iv);
        byte[] cipherText = new byte[buf.remaining()];
        buf.get(cipherText);

        byte[] aesKey = getSecretKey(password, salt, iterations);
        byte[] pkcs8 = null;
        try {
            Cipher cipher = Cipher.getInstance("AES/GCM/NoPadding");
            cipher.init(Cipher.DECRYPT_MODE,
                        new SecretKeySpec(aesKey, "AES"),
                        new GCMParameterSpec(TAG_BITS, iv));
            cipher.updateAAD(header);
            pkcs8 = cipher.doFinal(cipherText); // throws AEADBadTagException on wrong password/tampering

            return KeyFactory.getInstance(algo)
                             .generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
        } finally {
            Arrays.fill(aesKey, (byte) 0);
            if (pkcs8 != null) Arrays.fill(pkcs8, (byte) 0);
        }
    }
}