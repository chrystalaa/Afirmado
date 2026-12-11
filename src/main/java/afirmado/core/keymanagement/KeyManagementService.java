package afirmado.core.keymanagement;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Objects;
import java.util.regex.Pattern;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.PublicKey;
import java.security.PrivateKey;

import afirmado.events.AppEvent;
import afirmado.events.AppEventType;
import afirmado.events.EventPublisher;


/**
 * Handles creation, deletion, and administrative actions for each key.
 * Administrative actions include changing key alias, password, deletion.
 */
public class KeyManagementService {

    private static final Pattern VALID_ALIAS_PATTERN = Pattern.compile("^[a-zA-Z0-9_-]{1,64}$");


    // Directory of keystore
    static String directory = "src/main/java/afirmado/persistence/keystore/";
    
    // Initialization of respective key storage services
    private static final PublicKeyStorageService pubStorage = new PublicKeyStorageService();
    private static final PrivateKeyStorageService privStorage = new PrivateKeyStorageService();
    private final EventPublisher eventPublisher;

    public KeyManagementService() {
        this(new EventPublisher());
    }

    /**
     * Creates a key management service using the supplied event publisher.
     *
     * @param eventPublisher the publisher for application events
     */
    public KeyManagementService(EventPublisher eventPublisher) {
        this.eventPublisher = Objects.requireNonNull(eventPublisher);
    }

    private void publishKeyEvent(AppEventType type, String alias, String description) {
        // Only record valid alias text, never passwords, key bytes or exception details.
        String subject = alias != null && VALID_ALIAS_PATTERN.matcher(alias).matches()
                ? alias : null;
        eventPublisher.publish(new AppEvent(type, description, null, subject, description));
    }

    /**
     * Initiates asymmetric key creation by creating a key pair using
     * the indicated algorithm. Receives an alias for keystore and password
     * for encryption.
     *
     * {@link KeyPairFactory} handles algorithm-specific
     * key pair creation. {@link PublicKeyStorageService} and {@link PrivateKeyStorageService} handle
     * plaintext and PBES2 encryption based on their given key types.
     *
     * @param alias the key alias in the local keystore
     * @param password the private-key password
     * @param algo the key generation algorithm name
     * @throws GeneralSecurityException if key generation or encryption fails
     * @throws IOException if the key files cannot be written
     */
    public void createPersistentKey(String alias, char[] password, String algo) throws GeneralSecurityException, IOException {
        try {
            createPersistentKeyInternal(alias, password, algo);
        } catch (GeneralSecurityException | IOException | RuntimeException e) {
            publishKeyEvent(AppEventType.KEY_PAIR_GENERATION_FAILED, alias, "Key pair generation failed.");
            throw e;
        }
        publishKeyEvent(AppEventType.KEY_PAIR_GENERATED, alias, "Local key pair generated.");
    }

    private void createPersistentKeyInternal(String alias, char[] password, String algo) throws GeneralSecurityException, IOException {

        validateAlias(alias);
        if (password == null || password.length == 0) { throw new IllegalArgumentException("Password cannot be empty."); }


        // Generates random asymmetric keypair
        KeyPair pair = KeyPairFactory.generateKeyPair(algo);

        // Separates keypairs for specific operations
        PrivateKey privateKey = pair.getPrivate();
        PublicKey publicKey = pair.getPublic();

        byte[] privBlob = privStorage.storeKey(privateKey, password);
        
        // Stores key directly as .pub bytecode for referencing
        byte[] pubBlob  = pubStorage.storeKey(publicKey);

        Path privTarget = Path.of(directory, "private", alias + ".key");
        Path pubTarget  = Path.of(directory, "public",  alias + ".pub");
        
        // Checks if directories are created before writing
        Files.createDirectories(privTarget.getParent());
        Files.createDirectories(pubTarget.getParent());

        // Write public first, then private
        Files.write(pubTarget, pubBlob, StandardOpenOption.CREATE_NEW);
        try {
            // Delete both at unsuccessful write of private 
            Files.write(privTarget, privBlob, StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            Files.deleteIfExists(pubTarget);
            throw e;
        } finally {
            // Empty private key
            Arrays.fill(privBlob, (byte) 0);
        }

    }

    /**
     * Gets the {@link java.security.PublicKey} based on a given key alias.
     *
     * @param alias the key alias in the local keystore
     * @return the reconstructed public key
     * @throws GeneralSecurityException if the public key cannot be reconstructed
     * @throws IOException if the public key file cannot be read
     */
    public PublicKey getPublicKey(String alias) throws GeneralSecurityException, IOException {
        byte[] blob = getByAlias(alias, "public");
        return pubStorage.loadKey(blob);
        // Query key using alias
    }

    /**
     * Gets the {@link java.security.PrivateKey} based on a given key alias.
     *
     * @param alias the key alias in the local keystore
     * @param password the private-key password
     * @return the decrypted private key
     * @throws GeneralSecurityException if private-key decryption or reconstruction fails
     * @throws IOException if the private key file cannot be read
     */
    public PrivateKey getPrivateKey(String alias, char[] password) throws GeneralSecurityException, IOException {
        PrivateKey key;
        try {
            byte[] blob = getByAlias(alias, "private");
            key = privStorage.loadKey(blob, password);
        } catch (GeneralSecurityException | IOException | RuntimeException e) {
            publishKeyEvent(AppEventType.PRIVATE_KEY_ACCESS_DENIED, alias,
                    "Private key could not be unlocked.");
            throw e;
        }

        publishKeyEvent(AppEventType.PRIVATE_KEY_UNLOCKED, alias,
                "Private key unlocked.");
        return key;
    }

    /**
     * Authorized deletion of the keypair using alias and password.
     *
     * @param alias the key alias in the local keystore
     * @param password the private-key password
     * @throws GeneralSecurityException if the private key cannot be unlocked
     * @throws IOException if the key files cannot be read or deleted
     */
    public void deleteKey(String alias, char[] password) throws GeneralSecurityException, IOException {
        try {
            deleteKeyInternal(alias, password);
        } catch (GeneralSecurityException | IOException | RuntimeException e) {
            publishKeyEvent(AppEventType.KEY_PAIR_DELETION_FAILED, alias, "Key pair deletion failed.");
            throw e;
        }
        publishKeyEvent(AppEventType.KEY_PAIR_DELETED, alias, "Local key pair deleted.");
    }

    private void deleteKeyInternal(String alias, char[] password) throws GeneralSecurityException, IOException {
        Path priv = privPath(alias), pub = pubPath(alias);

        if (!Files.exists(priv)) throw new IOException("Key not found: " + alias);

        getPrivateKey(alias, password); 

        Files.delete(priv);
        Files.deleteIfExists(pub);
    }

    /**
     * Changes names of the stored files given a new alias.
     *
     * @param alias the key alias in the local keystore
     * @param newAlias the new unused key alias
     * @param password the current private-key password
     * @throws GeneralSecurityException if the private key cannot be unlocked
     * @throws IOException if the key files cannot be renamed
     */
    public void changeAlias(String alias, String newAlias, char[] password) throws GeneralSecurityException, IOException {
        try {
            changeAliasInternal(alias, newAlias, password);
        } catch (GeneralSecurityException | IOException | RuntimeException e) {
            publishKeyEvent(AppEventType.KEY_ALIAS_CHANGE_FAILED, alias, "Key alias change failed.");
            throw e;
        }
        publishKeyEvent(AppEventType.KEY_ALIAS_CHANGED, alias, "Key alias changed to: " + newAlias + ".");
    }

    private void changeAliasInternal(String alias, String newAlias, char[] password) throws GeneralSecurityException, IOException {
        validateAlias(newAlias);
        if (alias.equals(newAlias)) throw new IllegalArgumentException("New name is the same as the old one.");

        // Set directories 
        Path oldPriv = privPath(alias),  newPriv = privPath(newAlias);
        Path oldPub  = pubPath(alias),   newPub  = pubPath(newAlias);

        // Throw when no privkey of same alias  
        if (!Files.exists(oldPriv)) throw new IOException("Key not found: " + alias);
        
        // Throw when no such keypair exists
        if (Files.exists(newPriv) || Files.exists(newPub)) {
            throw new IOException("A key named '" + newAlias + "' already exists.");
        }

        // Authorize the rename before modifying the stored key files.
        getPrivateKey(alias, password);

        // Move overwrrites if same directory
        Files.move(oldPriv, newPriv);
        try {
            if (Files.exists(oldPub)) Files.move(oldPub, newPub);
        } catch (IOException e) {
            try { Files.move(newPriv, oldPriv); } catch (IOException ignored) { }
            throw e;
        }
    }

    /**
     * Authorized change of password for a key.
     *
     * @param alias the key alias in the local keystore
     * @param oldPass the current private-key password
     * @param newPass the new private-key password
     * @throws GeneralSecurityException if private-key decryption or re-encryption fails
     * @throws IOException if the private key file cannot be read or replaced
     */
    public void changePassword(String alias, char[] oldPass, char[] newPass) throws GeneralSecurityException, IOException {
        try {
            changePasswordInternal(alias, oldPass, newPass);
        } catch (GeneralSecurityException | IOException | RuntimeException e) {
            publishKeyEvent(AppEventType.KEY_PASSWORD_CHANGE_FAILED, alias, "Private-key password change failed.");
            throw e;
        }
        publishKeyEvent(AppEventType.KEY_PASSWORD_CHANGED, alias, "Private-key password changed.");
    }

    private void changePasswordInternal(String alias, char[] oldPass, char[] newPass) throws GeneralSecurityException, IOException {
        if (newPass == null || newPass.length == 0) throw new IllegalArgumentException("Invalid password!");

        Path priv = privPath(alias);
        
        // Authorization here
        PrivateKey key = getPrivateKey(alias, oldPass);
        byte[] blob = privStorage.storeKey(key, newPass);

        // Creates temp file to store re-encrypted priv key
        Path tmp = Files.createTempFile(priv.getParent(), alias + "-", ".tmp");
        try {
            Files.write(tmp, blob);
            try {
                Files.move(tmp, priv, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (java.nio.file.AtomicMoveNotSupportedException e) {
                Files.move(tmp, priv, StandardCopyOption.REPLACE_EXISTING);
            }
        } finally {
            Files.deleteIfExists(tmp);  
            Arrays.fill(blob, (byte) 0);
        }
    }

    // HELPER METHODS FOR STANDARD OPERATIONS

    /** Query a key by alias. Returns the encrypted/processed key */
    private byte[] getByAlias(String alias, String keyType) throws IOException {
        String dir, ext;
        dir = keyType.equals("public") ? "public" : "private";
        ext = keyType.equals("public") ? ".pub" : ".key";

        Path file = Path.of(directory, dir, alias + ext);
        return Files.readAllBytes(file);
    }

    /** Create a private path using given alias */
    private Path privPath(String alias) { return Path.of(directory, "private", alias + ".key"); }
    
    /** Create a public path using given alias */
    private Path pubPath(String alias)  { return Path.of(directory, "public",  alias + ".pub"); }

    private void validateAlias(String alias) {
        if (!VALID_ALIAS_PATTERN.matcher(alias).matches()) {
            throw new IllegalArgumentException("Invalid characters in provided alias.");
        }

        if (alias == null || alias.isBlank()) {
            throw new IllegalArgumentException("Alias is blank or empty.");
        }

        if (Files.exists(pubPath(alias)) || Files.exists(privPath(alias))) {
            throw new IllegalArgumentException("Key already exists with same alias");
        }
    }
}