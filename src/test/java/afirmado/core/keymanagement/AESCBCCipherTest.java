package afirmado.core.keymanagement;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.SecureRandom;
import java.util.Arrays;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

class AESCBCCipherTest {

    private static final SecureRandom RNG = new SecureRandom();
    private static final PBKDF2KeyDeriver aesKeyGen = new PBKDF2KeyDeriver();

    private static int SALT_LEN = 16;
    private static int ITERATIONS = 600_000;

    private AESCBCCipher cipher;
    private byte[] aesKey;
    private byte[] privKey;
    private byte[] iv;

    @BeforeEach
    void setUp() throws GeneralSecurityException {
        cipher = new AESCBCCipher();
        iv = randomBytes(cipher.ivLength());
        aesKey = makeAesKey(aesKeyGen);
    }

    private static byte[] randomBytes(int n) {
        byte[] b = new byte[n];
        RNG.nextBytes(b);
        return b;
    }

    private static byte[] makeAesKey(PBKDF2KeyDeriver aesKeyGen) throws GeneralSecurityException{
        return aesKeyGen.derive("ilovecats".toCharArray(), randomBytes(SALT_LEN), ITERATIONS);
    }

    @Test
    void testEncryptDecryptRSA() throws GeneralSecurityException {

        privKey = KeyPairFactory.generateKeyPair("RSA").getPrivate().getEncoded();

        byte[] encrypted = cipher.encrypt(aesKey, iv, privKey);

        assertArrayEquals(privKey, cipher.decrypt(aesKey, iv, encrypted));
    }

    @Test
    void testEncryptDecryptEC() throws GeneralSecurityException {

        privKey = KeyPairFactory.generateKeyPair("EC").getPrivate().getEncoded();

        byte[] encrypted = cipher.encrypt(aesKey, iv, privKey);

        assertArrayEquals(privKey, cipher.decrypt(aesKey, iv, encrypted));
    }

    @Test
    void testCompareEncryptedToPlaintext() throws GeneralSecurityException {
        privKey = KeyPairFactory.generateKeyPair("EC").getPrivate().getEncoded();

        byte[] encrypted = cipher.encrypt(aesKey, iv, privKey);

        assertFalse(Arrays.equals(privKey, encrypted));
        assertArrayEquals(privKey, cipher.decrypt(aesKey, iv, encrypted));
    }
}