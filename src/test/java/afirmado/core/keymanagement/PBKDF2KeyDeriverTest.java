package afirmado.core.keymanagement;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.security.GeneralSecurityException;
import java.security.SecureRandom;
import java.util.Arrays;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests derived key length, repeatability, sensitivity to derivation inputs,
 * invalid parameters, password-array preservation and compatibility with AES
 * encryption.
 */
class PBKDF2KeyDeriverTest {

    private static final SecureRandom RNG = new SecureRandom();
    private static final int SALT_LEN = 16;
    private static final int ITERATIONS = 1_000; // speeds up test

    private PBKDF2KeyDeriver deriver;
    private char[] password;
    private byte[] salt;

    @BeforeEach
    void setUp() {
        deriver = new PBKDF2KeyDeriver();
        password = "ilovecats".toCharArray();
        salt = randomBytes(SALT_LEN);
    }

    private static byte[] randomBytes(int n) {
        byte[] b = new byte[n];
        RNG.nextBytes(b);
        return b;
    }

    @Test
    void testKeyLength() throws GeneralSecurityException {
        byte[] key = deriver.derive(password, salt, ITERATIONS);

        assertEquals(32, key.length);
    }

    @Test
    void testSameKeySamePassword() throws GeneralSecurityException {
        byte[] key1 = deriver.derive(password, salt, ITERATIONS);
        byte[] key2 = deriver.derive(password, salt, ITERATIONS);

        assertArrayEquals(key1, key2);
    }

    @Test
    void testDifferentKeyDifferentPassword() throws GeneralSecurityException {
        byte[] key1 = deriver.derive("ilovecats".toCharArray(), salt, ITERATIONS);
        byte[] key2 = deriver.derive("ilovedogs".toCharArray(), salt, ITERATIONS);

        assertFalse(Arrays.equals(key1, key2));
    }

    @Test
    void testDifferentSaltDifferentPassword() throws GeneralSecurityException {
        byte[] otherSalt = salt.clone();
        otherSalt[0] ^= 0x01;

        byte[] key1 = deriver.derive(password, salt, ITERATIONS);
        byte[] key2 = deriver.derive(password, otherSalt, ITERATIONS);

        assertFalse(Arrays.equals(key1, key2));
    }

    @Test
    void testDifferentIterationsDifferentPassword() throws GeneralSecurityException {
        byte[] key1 = deriver.derive(password, salt, ITERATIONS);
        byte[] key2 = deriver.derive(password, salt, ITERATIONS + 1);

        assertFalse(Arrays.equals(key1, key2));
    }

    @Test
    void testDerivationRedundancy() throws GeneralSecurityException {
        char[] original = password.clone();

        deriver.derive(password, salt, ITERATIONS);

        assertArrayEquals(original, password);
    }

    @Test
    void testZeroIterations() {
        assertThrows(IllegalArgumentException.class,
                () -> deriver.derive(password, salt, 0));
    }

    @Test
    void testEmptySalt() {
        assertThrows(IllegalArgumentException.class,
                () -> deriver.derive(password, new byte[0], ITERATIONS));
    }

    @Test
    void testKeyDeriveAndCipherPairing() throws GeneralSecurityException {
        AESCBCCipher cipher = new AESCBCCipher();
        byte[] iv = randomBytes(cipher.ivLength());
        byte[] plain = randomBytes(64);
        byte[] key = deriver.derive(password, salt, ITERATIONS);

        byte[] encrypted = cipher.encrypt(key, iv, plain);

        assertArrayEquals(plain, cipher.decrypt(key, iv, encrypted));
    }
}