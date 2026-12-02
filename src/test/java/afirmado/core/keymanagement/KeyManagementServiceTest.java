package afirmado.core.keymanagement;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.ECGenParameterSpec;

import javax.crypto.AEADBadTagException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

public class KeyManagementServiceTest {
    private String originalDirectory;
    private static final int RSA_BITS = 2048;
    private static final String EC_SPEC = "secp256r1";
    private static final String RSA = "RSA";
    private static final String ECDSA = "EC";

    // Preliminaries
    @BeforeEach
    void setUp(@TempDir Path tmp) {
        originalDirectory = KeyManagementService.directory;
        // point dir to temp dir
        KeyManagementService.directory = tmp.toString();
    }

    @AfterEach
    void delTempDir() {
        // restore old value of variable
        KeyManagementService.directory = originalDirectory; 
    }

    private static char[] pw() {
        return "ilovecats".toCharArray();
    }

    @Test
    void publicKey_getter_EC() throws GeneralSecurityException, IOException {
        KeyPairGenerator g = KeyPairGenerator.getInstance(ECDSA);
        g.initialize(new ECGenParameterSpec(EC_SPEC));
        PublicKey original = g.generateKeyPair().getPublic();

        byte[] blob = PublicKeyStorageService.storeKey("bob", original);
        PublicKey loaded = PublicKeyStorageService.loadKey(blob, ECDSA);

        assertArrayEquals(original.getEncoded(), loaded.getEncoded());
    }

    @Test
    void publicKey_getter_RSA() throws GeneralSecurityException, IOException {
        KeyPairGenerator g = KeyPairGenerator.getInstance(RSA);
        g.initialize(RSA_BITS);
        PublicKey original = g.generateKeyPair().getPublic();

        byte[] blob = PublicKeyStorageService.storeKey("bob", original);
        PublicKey loaded = PublicKeyStorageService.loadKey(blob, RSA);

        assertArrayEquals(original.getEncoded(), loaded.getEncoded());
    }

    @Test
    void privateKey_getter_RSA() throws GeneralSecurityException, IOException {
        KeyPairGenerator g = KeyPairGenerator.getInstance(RSA);
        g.initialize(RSA_BITS);
        PrivateKey original = g.generateKeyPair().getPrivate();

        byte[] blob = PrivateKeyStorageService.storeKey("bob", original, pw());
        PrivateKey loaded = PrivateKeyStorageService.loadKey(blob, pw(), RSA);

        assertArrayEquals(original.getEncoded(), loaded.getEncoded());
    }

    @Test
    void privateKey_wrongPassGetter_RSA() throws GeneralSecurityException, IOException {
        
        char[] wrongPass = "lol".toCharArray();

        KeyPairGenerator g = KeyPairGenerator.getInstance(RSA);
        g.initialize(RSA_BITS);
        PrivateKey original = g.generateKeyPair().getPrivate();

        byte[] blob = PrivateKeyStorageService.storeKey("bob", original, pw());

        assertThrows(AEADBadTagException.class, () -> PrivateKeyStorageService.loadKey(blob, wrongPass, RSA));
    }
}
