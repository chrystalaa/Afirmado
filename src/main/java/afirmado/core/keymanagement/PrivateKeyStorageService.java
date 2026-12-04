package afirmado.core.keymanagement;

import java.io.IOException;
import java.security.AlgorithmParameters;
import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.PKCS8EncodedKeySpec;
import java.util.Arrays;

import javax.crypto.BadPaddingException;
import javax.crypto.Cipher;
import javax.crypto.EncryptedPrivateKeyInfo;
import javax.crypto.IllegalBlockSizeException;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.IvParameterSpec;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.spec.PBEParameterSpec;
import javax.crypto.spec.SecretKeySpec;

import afirmado.exceptions.keymanagement.KeyDecryptionException;
import afirmado.exceptions.keymanagement.KeyTypeMismatchException;

public class PrivateKeyStorageService {

    private static final String PBES2_ALGO = "PBEWithHmacSHA256AndAES_256";
    private static final String KDF_ALGO = "PBKDF2WithHmacSHA256";
    private static final String CIPHER_ALGO = "AES/CBC/PKCS5Padding";
    private static final int KEY_LEN_BITS = 256;
    private static final int SALT_LEN = 16;
    private static final int IV_LEN = 16;
    private static final int ITERATION_COUNT = 600_000;

    private static final SecureRandom RNG = new SecureRandom();

    public static byte[] storeKey(PrivateKey privateKey, char[] password) throws GeneralSecurityException {
        byte[] salt = new byte[SALT_LEN];
        byte[] iv = new byte[IV_LEN];
        RNG.nextBytes(salt);
        RNG.nextBytes(iv);

        byte[] pkcs8 = privateKey.getEncoded();
        try {
            byte[] encrypted = aesCbc(Cipher.ENCRYPT_MODE, password, salt, ITERATION_COUNT, iv, pkcs8);

            // Build standard PBES2 metadata
            AlgorithmParameters pbeParams = AlgorithmParameters.getInstance(PBES2_ALGO);
            pbeParams.init(new PBEParameterSpec(salt, ITERATION_COUNT, new IvParameterSpec(iv)));

            AlgorithmParameters pbes2Params = AlgorithmParameters.getInstance("PBES2");
            pbes2Params.init(pbeParams.getEncoded());

            return new EncryptedPrivateKeyInfo(pbes2Params, encrypted).getEncoded();
        } catch (IOException e) {
            throw new GeneralSecurityException("Failed to encode EncryptedPrivateKeyInfo", e);
        } finally {
            Arrays.fill(pkcs8, (byte) 0);
        }
    }

    public static PrivateKey loadKey(byte[] blob, char[] password, String algo) throws GeneralSecurityException {
        if (blob == null || blob.length == 0) {
            throw new IllegalArgumentException("Blob is empty.");
        }

        EncryptedPrivateKeyInfo epki;
        try {
            epki = new EncryptedPrivateKeyInfo(blob);
        } catch (IOException e) {
            throw new GeneralSecurityException("Malformed key file.", e);
        }

        // Re-parse the ASN.1 parameters using PBES2_ALGO
        AlgorithmParameters pbeParams = AlgorithmParameters.getInstance(PBES2_ALGO);
        try {
            pbeParams.init(epki.getAlgParameters().getEncoded());
        } catch (IOException e) {
            throw new KeyDecryptionException();
        }

        PBEParameterSpec spec = pbeParams.getParameterSpec(PBEParameterSpec.class);
        byte[] iv = ((IvParameterSpec) spec.getParameterSpec()).getIV();

        byte[] pkcs8;
        try {
            pkcs8 = aesCbc(Cipher.DECRYPT_MODE, password, spec.getSalt(),
                        spec.getIterationCount(), iv, epki.getEncryptedData());
        } catch (BadPaddingException | IllegalBlockSizeException e) {
            throw new KeyDecryptionException();      // wrong password or corrupt data
        }

        try {
            return KeyFactory.getInstance(algo).generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
        } catch (InvalidKeySpecException e) {
            throw new KeyTypeMismatchException();    // wrong algo (or the rare garbage-after-wrong-password case)
        } finally {
            Arrays.fill(pkcs8, (byte) 0);
        }
    }

    // AES CBC Encryption Helper

    private static byte[] aesCbc(int mode, char[] password, byte[] salt, int iterations, byte[] iv, byte[] input) throws GeneralSecurityException {
        PBEKeySpec keySpec = new PBEKeySpec(password, salt, iterations, KEY_LEN_BITS);
        byte[] aesKey = null;
        try {
            aesKey = SecretKeyFactory.getInstance(KDF_ALGO).generateSecret(keySpec).getEncoded();
            Cipher cipher = Cipher.getInstance(CIPHER_ALGO);
            cipher.init(mode, new SecretKeySpec(aesKey, "AES"), new IvParameterSpec(iv));
            return cipher.doFinal(input);
        } finally {
            keySpec.clearPassword();
            if (aesKey != null) {
                Arrays.fill(aesKey, (byte) 0);
            }
        }
    }
}
