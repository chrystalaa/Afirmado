package afirmado.core.keymanagement;

import java.security.GeneralSecurityException;

import javax.crypto.Cipher;
import javax.crypto.spec.SecretKeySpec;
import javax.crypto.spec.IvParameterSpec;

public class AESCBCCipher {
    private static final String TRANSFORMATION = "AES/CBC/PKCS5Padding";
    private static final int IV_LEN = 16;

    public int ivLength() { 
        return IV_LEN; 
    }

    public byte[] encrypt(byte[] key, byte[] iv, byte[] plain) throws GeneralSecurityException {
        return run(Cipher.ENCRYPT_MODE, key, iv, plain);
    }

    public byte[] decrypt(byte[] key, byte[] iv, byte[] encrypted) throws GeneralSecurityException {
        return run(Cipher.DECRYPT_MODE, key, iv, encrypted);
    }

    private byte[] run(int mode, byte[] key, byte[] iv, byte[] input) throws GeneralSecurityException {
        Cipher c = Cipher.getInstance(TRANSFORMATION);
        c.init(mode, new SecretKeySpec(key, "AES"), new IvParameterSpec(iv));
        return c.doFinal(input);
    }
}
