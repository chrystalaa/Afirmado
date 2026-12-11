package afirmado.core.keymanagement;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.security.NoSuchAlgorithmException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Arrays;

import afirmado.exceptions.keymanagement.KeyDecryptionException;
import afirmado.exceptions.keymanagement.KeyTypeMismatchException;

/** Orchestrates password-based protection of private keys. */
public class PrivateKeyStorageService {

    private static final int SALT_LEN = 16;
    private static final int DEFAULT_ITERATION_COUNT = 600_000;

    private final PBKDF2KeyDeriver keyDeriver;
    private final AESCBCCipher cipher;
    private final PBES2KeyCodec codec;
    private final SecureRandom rng;
    private final int iterations;
    
    // Default constructor
    public PrivateKeyStorageService() {
        this(new PBKDF2KeyDeriver(), new AESCBCCipher(), new PBES2KeyCodec(),
             new SecureRandom(), DEFAULT_ITERATION_COUNT);
    }

    /**
     * Configures the private-key encryption and storage services.
     *
     * @param keyDeriver the password-based key derivation service
     * @param cipher the cipher for encrypting private-key bytes
     * @param codec the PBES2 container codec
     * @param rng the secure random source for salts and initialization vectors
     * @param iterations the PBKDF2 iteration count
     */
    public PrivateKeyStorageService(PBKDF2KeyDeriver keyDeriver, AESCBCCipher cipher, PBES2KeyCodec codec, SecureRandom rng, int iterations) {
        this.keyDeriver = keyDeriver;
        this.cipher = cipher;
        this.codec = codec;
        this.rng = rng;
        this.iterations = iterations;
    }

    /**
     * Encrypts private key according to PBES2 format.
     *
     * @param privateKey the private key to encrypt
     * @param password the private-key password
     * @return the encoded encrypted private-key container
     * @throws GeneralSecurityException if key encryption or encoding fails
     */
    public byte[] storeKey(PrivateKey privateKey, char[] password) throws GeneralSecurityException {
        byte[] pkcs8 = privateKey.getEncoded();
        try {
            return encryptPkcs8(pkcs8, password);
        } finally {
            Arrays.fill(pkcs8, (byte) 0);
        }
    }

    /**
     * Decrypts a stored container and reconstructs the private key using a registered
     * algorithm.
     *
     * @param blob the encoded key container
     * @param password the private-key password
     * @return the reconstructed private key
     * @throws GeneralSecurityException if decryption or key reconstruction fails
     */
    public PrivateKey loadKey(byte[] blob, char[] password) throws GeneralSecurityException {
        byte[] pkcs8 = decryptPkcs8(blob, password);
        try {
            PKCS8EncodedKeySpec spec = new PKCS8EncodedKeySpec(pkcs8);
            for (String algorithm : KeyPairFactory.getSupportedAlgorithms()) {
                try {
                    return KeyFactory.getInstance(algorithm).generatePrivate(spec);
                } catch (InvalidKeySpecException | NoSuchAlgorithmException ignored) {
                    // Continue iterating
                }
            }
            throw new KeyTypeMismatchException();
        } finally {
            Arrays.fill(pkcs8, (byte) 0);
        }
    }

    // HELPER FUNCTIONS FOR ENCRYPTION AND DECRYPTION OF PRIV KEY

    /** Takes encoded private key and password, encrypts using AES */
    private byte[] encryptPkcs8(byte[] pkcs8, char[] password) throws GeneralSecurityException {
        byte[] salt = randomBytes(SALT_LEN);
        byte[] iv = randomBytes(cipher.ivLength());

        byte[] aesKey = keyDeriver.derive(password, salt, iterations);
        try {
            byte[] encrypted = cipher.encrypt(aesKey, iv, pkcs8);
            return codec.encode(new EncryptedKeyData(salt, iterations, iv, encrypted));
        } finally {
            Arrays.fill(aesKey, (byte) 0);
        }
    }

    private byte[] decryptPkcs8(byte[] blob, char[] password) throws GeneralSecurityException {
        if (blob == null || blob.length == 0) {
            throw new IllegalArgumentException("Blob is empty.");
        }

        EncryptedKeyData data = codec.decode(blob);

        byte[] aesKey = keyDeriver.derive(password, data.salt(), data.iterations());
        try {
            return cipher.decrypt(aesKey, data.iv(), data.encrypted());
        } catch (GeneralSecurityException e){
            throw new KeyDecryptionException(); 
        } finally {
            Arrays.fill(aesKey, (byte) 0);
        }
    }

    private byte[] randomBytes(int length) {
        byte[] bytes = new byte[length];
        rng.nextBytes(bytes);
        return bytes;
    }
}