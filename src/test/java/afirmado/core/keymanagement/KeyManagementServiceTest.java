package afirmado.core.keymanagement;

import static org.junit.jupiter.api.Assertions.*;


import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Files;
import java.security.Signature;
import java.security.GeneralSecurityException;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import afirmado.exceptions.keymanagement.KeyTypeMismatchException;

public class KeyManagementServiceTest {
    private String originalDirectory;
    private static final String RSA = "RSA";
    private static final String ECDSA = "EC";
    private static final KeyManagementService keyMang = new KeyManagementService();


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

    private static void makeKey(KeyManagementService keyMang, String algo) throws GeneralSecurityException, IOException{
        keyMang.createPersistentKey("bob", pw(), algo);
    }

    @Test 
    void testInvalidAliasCharsKeyCreation() throws GeneralSecurityException, IOException {
        assertThrows(java.lang.IllegalArgumentException.class, 
            () -> keyMang.createPersistentKey("!@#$%^&*(+=VERY INVALID NAME", pw(), RSA)
        );
    }

    @Test 
    void testEmptyAliasKeyCreation() throws GeneralSecurityException, IOException {
        assertThrows(java.lang.IllegalArgumentException.class, 
            () -> keyMang.createPersistentKey("!@#$%^&*(+=VERY INVALID NAME", pw(), RSA)
        );
    }
    
    @Test
    void testEmptyPasswordKeyCreation() throws GeneralSecurityException, IOException {
        char [] emptyPass = "".toCharArray();
        assertThrows(java.lang.IllegalArgumentException.class, 
            () -> keyMang.createPersistentKey("bob", emptyPass, RSA));
    }

    @Test
    void testDeletionStandardRSA() throws GeneralSecurityException, IOException {
        makeKey(keyMang, RSA);
        keyMang.deleteKey("bob", pw());

        Path pubPath = Path.of(KeyManagementService.directory, "private", "bob" + ".key");
        Path privPath = Path.of(KeyManagementService.directory, "public", "bob" + ".pub");

        assertEquals(false, Files.exists(pubPath) || Files.exists(privPath));
    } 

    @Test
    void testDeletionStandardEC() throws GeneralSecurityException, IOException {
        makeKey(keyMang, ECDSA);
        keyMang.deleteKey("bob", pw());

        Path pubPath = Path.of(KeyManagementService.directory, "private", "bob" + ".key");
        Path privPath = Path.of(KeyManagementService.directory, "public", "bob" + ".pub");

        assertEquals(false, Files.exists(pubPath) || Files.exists(privPath));
    } 

    @Test
    void testDeletionWrongPassword() throws GeneralSecurityException, IOException {
        makeKey(keyMang, RSA);
        assertThrows(afirmado.exceptions.keymanagement.KeyDecryptionException.class, 
            () -> keyMang.deleteKey("bob", "i am a wrong password yayaya".toCharArray()));
    } 

    @Test
    void testDeletionUnknownAlias() throws GeneralSecurityException, IOException {
        makeKey(keyMang, RSA);
        assertThrows(java.io.IOException.class, 
            () -> keyMang.deleteKey("i do not exist", "".toCharArray()));
    } 

    @Test
    void testDeletionBlankFields() throws GeneralSecurityException, IOException {
        makeKey(keyMang, RSA);
        assertThrows(java.io.IOException.class, () -> keyMang.deleteKey("", "".toCharArray()));
    } 

    @Test
    void testChangeAliasEmptyAlias() throws GeneralSecurityException, IOException {
        makeKey(keyMang, RSA);
        assertThrows(java.lang.IllegalArgumentException.class, () -> keyMang.changeAlias("bob", ""));
    } 

    @Test
    void testChangeAliasInvalidCharacters() throws GeneralSecurityException, IOException {
        makeKey(keyMang, RSA);
        assertThrows(java.lang.IllegalArgumentException.class, () -> keyMang.changeAlias("bob", "!@#$/+="));
    } 
}

