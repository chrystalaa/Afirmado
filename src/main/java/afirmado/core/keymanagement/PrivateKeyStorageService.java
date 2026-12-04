package afirmado.core.keymanagement;

import java.io.IOException;
import java.security.AlgorithmParameters;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Arrays;

import javax.crypto.Cipher;
import javax.crypto.EncryptedPrivateKeyInfo;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEParameterSpec;
import javax.crypto.spec.SecretKeySpec;

public class PrivateKeyStorageService {

    // PBES2: PBKDF2-HMAC-SHA256 + AES-256-CBC
    private static final String PBES2_ALGO = "PBEWithHmacSHA256AndAES_256";
    private static final String TRANSFORMATION = "AES/CBC/PKCS5Padding";
    private static final int SALT_LEN = 16;               // bytes
    private static final int IV_LEN = 16;                 // AES block size
    private static final int ITERATION_COUNT = 600_000;   // PBKDF2-HMAC-SHA256

    private static final SecureRandom RNG = new SecureRandom();

    /** Returns DER-encoded EncryptedPrivateKeyInfo ("ENCRYPTED PRIVATE KEY" when PEM-wrapped). */
    public static byte[] storeKey(PrivateKey privateKey, char[] password)
            throws GeneralSecurityException {
        byte[] salt = randomBytes(SALT_LEN);
        byte[] iv = randomBytes(IV_LEN);
        byte[] pkcs8 = privateKey.getEncoded();

        try {
            byte[] encrypted = crypt(Cipher.ENCRYPT_MODE, password, salt, ITERATION_COUNT, iv, pkcs8);

            AlgorithmParameters params = AlgorithmParameters.getInstance(PBES2_ALGO);
            params.init(new PBEParameterSpec(salt, ITERATION_COUNT, new IvParameterSpec(iv)));

            return new EncryptedPrivateKeyInfo(params, encrypted).getEncoded();
        } catch (IOException e) {
            throw new GeneralSecurityException("Failed to encode EncryptedPrivateKeyInfo", e);
        } finally {
            Arrays.fill(pkcs8, (byte) 0);
        }
    }

    public static PrivateKey loadKey(byte[] blob, char[] password, String algo)
            throws GeneralSecurityException {
        if (blob == null || blob.length == 0) {
            throw new IllegalArgumentException("Blob is empty.");
        }

        EncryptedPrivateKeyInfo epki;
        try {
            epki = new EncryptedPrivateKeyInfo(blob);
        } catch (IOException e) {
            throw new GeneralSecurityException("Malformed or tampered keyfile.", e);
        }

        if (!PBES2_ALGO.equalsIgnoreCase(epki.getAlgName())) {
            throw new GeneralSecurityException("Unsupported encryption scheme: " + epki.getAlgName());
        }

        PBEParameterSpec spec = epki.getAlgParameters().getParameterSpec(PBEParameterSpec.class);
        byte[] iv = ((IvParameterSpec) spec.getParameterSpec()).getIV();

        byte[] pkcs8 = crypt(Cipher.DECRYPT_MODE, password, spec.getSalt(),
                             spec.getIterationCount(), iv, epki.getEncryptedData());
        try {
            return KeyFactory.getInstance(algo)
                             .generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
        } finally {
            Arrays.fill(pkcs8, (byte) 0);
        }
    }

    // Derives the AES key via SecretKeyService, runs AES-CBC, wipes the key
    private static byte[] crypt(int mode, char[] password, byte[] salt, int iterations,
                                byte[] iv, byte[] input)
            throws GeneralSecurityException {
        byte[] aesKey = SecretKeyService.derivePasswordAES(password, salt, iterations);
        try {
            Cipher cipher = Cipher.getInstance(TRANSFORMATION);
            cipher.init(mode, new SecretKeySpec(aesKey, "AES"), new IvParameterSpec(iv));
            return cipher.doFinal(input);
        } finally {
            Arrays.fill(aesKey, (byte) 0);
        }
    }

    private static byte[] randomBytes(int n) {
        byte[] b = new byte[n];
        RNG.nextBytes(b);
        return b;
    }
}