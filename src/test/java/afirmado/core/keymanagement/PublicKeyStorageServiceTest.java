package afirmado.core.keymanagement;

import java.security.KeyPair;
import java.security.PublicKey;

import afirmado.exceptions.keymanagement.KeyTypeMismatchException;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests RSA and EC public key reconstruction and rejection of invalid key
 * encodings.
 */
public class PublicKeyStorageServiceTest {

    private final PublicKeyStorageService storage =
            new PublicKeyStorageService();

    @Test
    // tests encoding and reconstruction of an RSA public key
    void testLoadRSA() throws Exception {

        KeyPair pair = KeyPairFactory.generateKeyPair("RSA");

        byte[] blob = storage.storeKey(pair.getPublic());

        PublicKey loaded = storage.loadKey(blob);

        assertEquals("RSA", loaded.getAlgorithm());

        assertArrayEquals(
                pair.getPublic().getEncoded(),
                loaded.getEncoded()
        );
    }

    @Test
    // tests automatic identification of an EC public key
    void testLoadEC() throws Exception {

        KeyPair pair = KeyPairFactory.generateKeyPair("EC");

        byte[] blob = storage.storeKey(pair.getPublic());

        PublicKey loaded = storage.loadKey(blob);

        assertEquals("EC", loaded.getAlgorithm());

        assertArrayEquals(
                pair.getPublic().getEncoded(),
                loaded.getEncoded()
        );
    }

    @Test
    // tests rejection of invalid public key encoding
    void testInvalidPublicKey() {

        byte[] invalidBlob = {1, 2, 3, 4};

        assertThrows(
                KeyTypeMismatchException.class,
                () -> storage.loadKey(invalidBlob)
        );
    }
}