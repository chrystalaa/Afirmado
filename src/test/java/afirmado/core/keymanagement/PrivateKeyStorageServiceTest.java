package afirmado.core.keymanagement;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.spec.ECGenParameterSpec;

import org.junit.jupiter.api.Test;

/**
 * Tests RSA private key reconstruction and rejection of incorrect passwords
 * for RSA and EC keys.
 */
public class PrivateKeyStorageServiceTest {
 
    private static final int RSA_BITS = 2048;
    private static final String EC_SPEC = "secp256r1";
    private static final String RSA = "RSA";
    private static final String ECDSA = "EC";
    private static final PrivateKeyStorageService privStorage = new PrivateKeyStorageService();
    
    private static char[] pw() {
        return "ilovecats".toCharArray();
    }
    
    @Test
    void testPrivateKeyGetterRSA() throws GeneralSecurityException, IOException {
        KeyPairGenerator g = KeyPairGenerator.getInstance(RSA);
        g.initialize(RSA_BITS);
        PrivateKey original = g.generateKeyPair().getPrivate();

        byte[] blob = privStorage.storeKey(original, pw());
        PrivateKey loaded = privStorage.loadKey(blob, pw());

        assertArrayEquals(original.getEncoded(), loaded.getEncoded());
    }

    @Test
    void testPrivateKeyWrongPassRSA() throws GeneralSecurityException, IOException {
        
        char[] wrongPass = "lol".toCharArray();

        KeyPairGenerator g = KeyPairGenerator.getInstance(RSA);
        g.initialize(RSA_BITS);
        PrivateKey original = g.generateKeyPair().getPrivate();

        byte[] blob = privStorage.storeKey(original, pw());

        assertThrows(afirmado.exceptions.keymanagement.KeyDecryptionException.class, () -> privStorage.loadKey(blob, wrongPass));
    }

    @Test
    void testPrivateKeyWrongPassEC() throws GeneralSecurityException, IOException {
        
        char[] wrongPass = "lol".toCharArray();

        KeyPairGenerator g = KeyPairGenerator.getInstance(ECDSA);
        g.initialize(new ECGenParameterSpec(EC_SPEC));
        PrivateKey original = g.generateKeyPair().getPrivate();

        byte[] blob = privStorage.storeKey(original, pw());

        assertThrows(afirmado.exceptions.keymanagement.KeyDecryptionException.class, () -> privStorage.loadKey(blob, wrongPass));
    }
}
