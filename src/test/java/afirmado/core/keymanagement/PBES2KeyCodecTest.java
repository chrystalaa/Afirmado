package afirmado.core.keymanagement;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.security.GeneralSecurityException;
import java.security.SecureRandom;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Tests encrypted key encoding and decoding, round-trip behavior and
 * rejection of invalid encoded data.
 */
class PBES2KeyCodecTest {

    private static final SecureRandom RNG = new SecureRandom();
    private static final char[] PASSWORD = "ilovecats".toCharArray();
    private static final int SALT_LEN = 16;
    private static final int ITERATIONS = 1_000; // low for fast tests

    private PBES2KeyCodec codec;
    private PBKDF2KeyDeriver deriver;
    private AESCBCCipher cipher;

    private byte[] privKey;
    private byte[] salt;
    private byte[] iv;
    private byte[] encrypted;

    @BeforeEach
    void setUp() throws GeneralSecurityException {
        codec = new PBES2KeyCodec();
        deriver = new PBKDF2KeyDeriver();
        cipher = new AESCBCCipher();

        privKey = KeyPairFactory.generateKeyPair("RSA").getPrivate().getEncoded();
        salt = randomBytes(SALT_LEN);
        iv = randomBytes(cipher.ivLength());

        byte[] aesKey = deriver.derive(PASSWORD, salt, ITERATIONS);
        encrypted = cipher.encrypt(aesKey, iv, privKey);
    }

    private static byte[] randomBytes(int n) {
        byte[] b = new byte[n];
        RNG.nextBytes(b);
        return b;
    }

    @Test
    void testNonEmptyBlob() throws GeneralSecurityException {
        byte[] blob = codec.encode(new EncryptedKeyData(salt, ITERATIONS, iv, encrypted));

        assertTrue(blob.length > 0);
    }

    @Test
    void testBlobRedundancy() throws GeneralSecurityException {
        EncryptedKeyData data = new EncryptedKeyData(salt, ITERATIONS, iv, encrypted);

        assertArrayEquals(codec.encode(data), codec.encode(data));
    }

    @Test
    void testEncryptionDecryptionRedundancy() throws GeneralSecurityException {
        byte[] blob = codec.encode(new EncryptedKeyData(salt, ITERATIONS, iv, encrypted));

        EncryptedKeyData decoded = codec.decode(blob);

        assertArrayEquals(salt, decoded.salt());
        assertEquals(ITERATIONS, decoded.iterations());
        assertArrayEquals(iv, decoded.iv());
        assertArrayEquals(encrypted, decoded.encrypted());
    }

    @Test
    void testInvalidDecodingRandomBytes() {
        assertThrows(GeneralSecurityException.class,
                () -> codec.decode(randomBytes(123)));
    }

    @Test
    void testInvalidDecodingZeroBytes() {
        assertThrows(GeneralSecurityException.class,
                () -> codec.decode(new byte[0]));
    }

    @Test
    void testInvalidDecodingNullBlob() {
        assertThrows(NullPointerException.class, () -> codec.decode(null));
    }

    @Test
    void testPipeline() throws GeneralSecurityException {
        byte[] blob = codec.encode(new EncryptedKeyData(salt, ITERATIONS, iv, encrypted));

        EncryptedKeyData decoded = codec.decode(blob);
        byte[] aesKey = deriver.derive(PASSWORD, decoded.salt(), decoded.iterations());
        byte[] recovered = cipher.decrypt(aesKey, decoded.iv(), decoded.encrypted());

        assertArrayEquals(privKey, recovered);
    }
}