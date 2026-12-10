package afirmado.core.keymanagement;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.spec.ECGenParameterSpec;

import javax.crypto.BadPaddingException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import afirmado.exceptions.keymanagement.KeyTypeMismatchException;

public class KeyManagementServiceTest {
    private String originalDirectory;
    private static final int RSA_BITS = 2048;
    private static final String EC_SPEC = "secp256r1";
    private static final String RSA = "RSA";
    private static final String ECDSA = "EC";

    private static final KeyManagementService keyMang = new KeyManagementService();
    private static final PublicKeyStorageService pubStorage = new PublicKeyStorageService();
    private static final PrivateKeyStorageService privStorage = new PrivateKeyStorageService();

    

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

        byte[] blob = pubStorage.storeKey(original);
        PublicKey loaded = pubStorage.loadKey(blob);

        assertArrayEquals(original.getEncoded(), loaded.getEncoded());
    }

    @Test
    void publicKey_getter_RSA() throws GeneralSecurityException, IOException {
        KeyPairGenerator g = KeyPairGenerator.getInstance(RSA);
        g.initialize(RSA_BITS);
        PublicKey original = g.generateKeyPair().getPublic();

        byte[] blob = pubStorage.storeKey(original);
        PublicKey loaded = pubStorage.loadKey(blob);

        assertArrayEquals(original.getEncoded(), loaded.getEncoded());
    }

    @Test
    void privateKey_getter_RSA() throws GeneralSecurityException, IOException {
        KeyPairGenerator g = KeyPairGenerator.getInstance(RSA);
        g.initialize(RSA_BITS);
        PrivateKey original = g.generateKeyPair().getPrivate();

        byte[] blob = privStorage.storeKey(original, pw());
        PrivateKey loaded = privStorage.loadKey(blob, pw());

        assertArrayEquals(original.getEncoded(), loaded.getEncoded());
    }

    @Test
    void privateKey_wrongPassGetter_RSA()
            throws GeneralSecurityException, IOException {

        char[] wrongPass = "lol".toCharArray();

        KeyPairGenerator g = KeyPairGenerator.getInstance(RSA);
        g.initialize(RSA_BITS);
        PrivateKey original = g.generateKeyPair().getPrivate();

        byte[] blob = privStorage.storeKey(original, pw());

        // Reject incorrect passwords regardless of whether
        // decryption or private key reconstruction fails.
        Exception exception = assertThrows(
            Exception.class,
            () -> privStorage.loadKey(blob, wrongPass)
        );

        assertTrue(
            exception instanceof BadPaddingException
            || exception instanceof KeyTypeMismatchException,
            "Private key retrieval must reject an incorrect password."
        );
    }
}
