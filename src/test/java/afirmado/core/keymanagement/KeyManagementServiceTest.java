package afirmado.core.keymanagement;

import static org.junit.jupiter.api.Assertions.*;


import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.GeneralSecurityException;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import afirmado.audit.ActivityManagement;
import afirmado.audit.ActivityRecord;
import afirmado.audit.ActivityStatus;
import afirmado.audit.ActivityType;
import afirmado.audit.AuditLogger;
import afirmado.events.EventPublisher;
import afirmado.persistence.repository.SqlActivityRepository;

/**
 * Tests key management using temporary keystore paths, including key
 * creation validation, audit records for generation and private-key access,
 * RSA and EC key-pair deletion, password validation, unknown aliases, and
 * invalid alias changes.
 */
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
    void testKeyManagementAuditRecords() throws Exception {
        ActivityManagement activities = new ActivityManagement(new SqlActivityRepository(
                Path.of(KeyManagementService.directory, "audit.db").toString()));
        EventPublisher publisher = new EventPublisher();
        publisher.addListener(new AuditLogger(activities));
        KeyManagementService service = new KeyManagementService(publisher);
        String alias = "audit-key";

        service.createPersistentKey(alias, pw(), RSA);
        assertNotNull(service.getPrivateKey(alias, pw()));
        assertThrows(GeneralSecurityException.class,
                () -> service.getPrivateKey(alias, "wrong-password".toCharArray()));

        List<ActivityRecord> records = activities.listActivities();
        assertEquals(3, records.size());
        assertTrue(records.stream().allMatch(record -> record.documentId() == null));
        assertTrue(records.stream().allMatch(record -> alias.equals(record.subject())));
        assertEquals(1L, records.stream().filter(record -> record.activity() == ActivityType.KEY_GENERATION
                && record.status() == ActivityStatus.SUCCESS).count());
        assertEquals(1L, records.stream().filter(record -> record.activity() == ActivityType.KEY_ACCESS
                && record.status() == ActivityStatus.SUCCESS).count());
        assertEquals(1L, records.stream().filter(record -> record.activity() == ActivityType.KEY_ACCESS
                && record.status() == ActivityStatus.FAILURE).count());
    }

    @Test
    void testKeyAdministrationAuditAndRenameAuthorization() throws Exception {
        List<afirmado.events.AppEventType> events = new java.util.ArrayList<>();
        EventPublisher publisher = new EventPublisher();
        publisher.addListener(event -> events.add(event.getType()));
        KeyManagementService service = new KeyManagementService(publisher);
        service.createPersistentKey("admin", pw(), RSA);
        assertThrows(GeneralSecurityException.class,
                () -> service.changeAlias("admin", "renamed", "wrong".toCharArray()));
        assertNotNull(service.getPublicKey("admin"));
        service.changeAlias("admin", "renamed", pw());
        service.changePassword("renamed", pw(), "new-password".toCharArray());
        service.deleteKey("renamed", "new-password".toCharArray());
        assertTrue(events.containsAll(List.of(
                afirmado.events.AppEventType.PRIVATE_KEY_ACCESS_DENIED,
                afirmado.events.AppEventType.KEY_ALIAS_CHANGE_FAILED,
                afirmado.events.AppEventType.KEY_ALIAS_CHANGED,
                afirmado.events.AppEventType.KEY_PASSWORD_CHANGED,
                afirmado.events.AppEventType.KEY_PAIR_DELETED)));
        assertFalse(Files.exists(Path.of(KeyManagementService.directory, "private", "renamed.key")));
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
        assertThrows(java.lang.IllegalArgumentException.class, () -> keyMang.changeAlias("bob", "", pw()));
    } 

    @Test
    void testChangeAliasInvalidCharacters() throws GeneralSecurityException, IOException {
        makeKey(keyMang, RSA);
        assertThrows(java.lang.IllegalArgumentException.class, () -> keyMang.changeAlias("bob", "!@#$/+=", pw()));
    } 
}

