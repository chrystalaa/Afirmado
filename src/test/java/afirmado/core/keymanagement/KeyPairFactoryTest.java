package afirmado.core.keymanagement;

import java.security.KeyPair;
import java.security.NoSuchAlgorithmException;
import java.security.PrivateKey;
import java.security.interfaces.RSAPublicKey;
import java.security.interfaces.ECPublicKey;
import java.security.interfaces.EdECPublicKey;
import java.security.spec.NamedParameterSpec;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests RSA and EC key generation, algorithm lookup, registration and
 * reconstruction with an additional algorithm.
 */
public class KeyPairFactoryTest {

    @Test
    void testGenerateRSA() throws Exception {

        KeyPair pair = KeyPairFactory.generateKeyPair("RSA");

        RSAPublicKey key =
                assertInstanceOf(RSAPublicKey.class, pair.getPublic());

        assertEquals(2048, key.getModulus().bitLength());
        assertNotNull(pair.getPrivate());
    }

    @Test
    void testGenerateEC() throws Exception {

        KeyPair pair = KeyPairFactory.generateKeyPair("EC");

        ECPublicKey key =
                assertInstanceOf(ECPublicKey.class, pair.getPublic());

        assertEquals(256,
                key.getParams().getCurve().getField().getFieldSize());

        assertNotNull(pair.getPrivate());
    }

    @Test
    void testUnsupportedAlgorithm() {

        assertThrows(
                NoSuchAlgorithmException.class,
                () -> KeyPairFactory.generateKeyPair("Unsupported")
        );
    }

    @Test
    void testCaseInsensitiveAlgorithm() throws Exception {

        KeyPair pair = KeyPairFactory.generateKeyPair("rsa");

        assertEquals("RSA", pair.getPublic().getAlgorithm());
    }

    @Test
    void testRegisterAdditionalAlgorithm() throws Exception {
        
        KeyPairFactory.registerAlgorithm(
                "Ed25519",
                generator -> generator.initialize(
                        new NamedParameterSpec("Ed25519")
                )
        );

        KeyPair pair = KeyPairFactory.generateKeyPair("Ed25519");
        EdECPublicKey key = assertInstanceOf(EdECPublicKey.class, pair.getPublic());

        assertEquals("Ed25519", key.getParams().getName());
        assertNotNull(pair.getPrivate());
        

        // verify that the newly registered algorithm
        // supports public key storage and reconstruction
        PublicKeyStorageService storage = new PublicKeyStorageService();
        byte[] blob = storage.storeKey(pair.getPublic());
        assertArrayEquals(
                pair.getPublic().getEncoded(),
                storage.loadKey(blob).getEncoded()
        );

        // verify that the newly registered algorithm
        // supports private key storage and reconstruction
        PrivateKeyStorageService privateStorage = new PrivateKeyStorageService();
        byte[] encryptedBlob = privateStorage.storeKey(
                pair.getPrivate(),
                "TestPassword123".toCharArray()
        );
        PrivateKey loadedPrivateKey = privateStorage.loadKey(
                encryptedBlob,
                "TestPassword123".toCharArray()
        );
        assertArrayEquals(
                pair.getPrivate().getEncoded(),
                loadedPrivateKey.getEncoded()
        );
    }

    @Test
    void testDuplicateRegistration() {

        assertThrows(
                IllegalArgumentException.class,
                () -> KeyPairFactory.registerAlgorithm(
                        "RSA",
                        generator -> generator.initialize(2048)
                )
        );
    }
}