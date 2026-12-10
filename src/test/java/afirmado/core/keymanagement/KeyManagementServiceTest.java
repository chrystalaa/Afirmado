package afirmado.core.keymanagement;

import static org.junit.jupiter.api.Assertions.*;

import java.io.IOException;
import java.nio.file.Path;
import java.nio.file.Files;
import java.security.Signature;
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
    @Test
    void testPersistentKeyPairStorage() throws Exception {

        String alias = "local_test";

        keyMang.createPersistentKey(alias, pw(), RSA);

        Path privateFile = Path.of(
            KeyManagementService.directory,
            "private",
            alias + ".key"
        );

        Path publicFile = Path.of(
            KeyManagementService.directory,
            "public",
            alias + ".pub"
        );

        assertTrue(Files.exists(privateFile));
        assertTrue(Files.exists(publicFile));

        PrivateKey privateKey = keyMang.getPrivateKey(alias, pw());
        PublicKey publicKey = keyMang.getPublicKey(alias);

        // Ensure the stored private key is not raw PKCS#8 data.
        assertFalse(java.util.Arrays.equals(
            privateKey.getEncoded(),
            Files.readAllBytes(privateFile)
        ));

        assertArrayEquals(
            publicKey.getEncoded(),
            Files.readAllBytes(publicFile)
        );
    }

    @Test
    void testRejectUnauthorizedKeyDeletion() throws Exception {

        String alias = "protected_key";

        keyMang.createPersistentKey(alias, pw(), RSA);

        Exception exception = assertThrows(
            Exception.class,
            () -> keyMang.deleteKey(
                alias,
                "wrongPassword".toCharArray()
            )
        );

        assertTrue(
            exception instanceof BadPaddingException
            || exception instanceof KeyTypeMismatchException
        );

        // Both keys must remain accessible using authorized operations.
        assertNotNull(keyMang.getPrivateKey(alias, pw()));
        assertNotNull(keyMang.getPublicKey(alias));
    }

    @Test
    void testPasswordChangePreservesKeyPair() throws Exception {

        String alias = "password_change";

        keyMang.createPersistentKey(alias, pw(), RSA);

        PublicKey originalPublicKey = keyMang.getPublicKey(alias);

        keyMang.changePassword(
            alias,
            pw(),
            "newPassword123".toCharArray()
        );

        PrivateKey privateKey = keyMang.getPrivateKey(
            alias,
            "newPassword123".toCharArray()
        );

        PublicKey publicKey = keyMang.getPublicKey(alias);

        assertArrayEquals(
            originalPublicKey.getEncoded(),
            publicKey.getEncoded()
        );

        // Confirm that the recovered private key still matches
        // the original public key.
        byte[] data = "Password change test".getBytes(
            java.nio.charset.StandardCharsets.UTF_8
        );

        Signature signer = Signature.getInstance("SHA256withRSA");
        signer.initSign(privateKey);
        signer.update(data);
        byte[] signature = signer.sign();

        Signature verifier = Signature.getInstance("SHA256withRSA");
        verifier.initVerify(publicKey);
        verifier.update(data);

        assertTrue(verifier.verify(signature));
    }

    @Test
    void testRejectInvalidAliasGeneration() {

        assertThrows(
            IllegalArgumentException.class,
            () -> keyMang.createPersistentKey(
                "../invalid",
                pw(),
                RSA
            )
        );
    }

    @Test
    void testRejectInvalidAliasRetrieval() {

        assertThrows(
            IllegalArgumentException.class,
            () -> keyMang.getPublicKey("../invalid")
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> keyMang.getPrivateKey("../invalid", pw())
        );
    }

    @Test
    void testRejectInvalidAliasModification() throws Exception {

        String alias = "valid_key";

        keyMang.createPersistentKey(alias, pw(), RSA);

        assertThrows(
            IllegalArgumentException.class,
            () -> keyMang.changeAlias(alias, "../invalid")
        );

        // Ensure the original key pair remains intact.
        assertNotNull(keyMang.getPublicKey(alias));
        assertNotNull(keyMang.getPrivateKey(alias, pw()));
    }

    @Test
    void testRejectEmptyAndNullAliases() {

        assertThrows(
            IllegalArgumentException.class,
            () -> keyMang.createPersistentKey("", pw(), RSA)
        );

        assertThrows(
            IllegalArgumentException.class,
            () -> keyMang.createPersistentKey(null, pw(), RSA)
        );
    }
    
}
