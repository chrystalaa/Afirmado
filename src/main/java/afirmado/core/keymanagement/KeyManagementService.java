package afirmado.core.keymanagement;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.PublicKey;
import java.security.PrivateKey;



public class KeyManagementService {
    static String directory = "src/main/java/afirmado/persistence/keystore/";
    private static final PublicKeyStorageService pubStorage = new PublicKeyStorageService();
    private static final PrivateKeyStorageService privStorage = new PrivateKeyStorageService();


    public void createPersistentKey(String alias, char[] password, String algo) 
        throws GeneralSecurityException, IOException {
        
        validateAlias(alias);
        KeyPair pair = KeyPairFactory.generateKeyPair(algo);

        // Load keys
        PrivateKey privateKey = pair.getPrivate();
        PublicKey publicKey = pair.getPublic();

        byte[] privBlob = privStorage.storeKey(privateKey, password);
        byte[] pubBlob  = pubStorage.storeKey(publicKey);

        Path privTarget = Path.of(directory, "private", alias + ".key");
        Path pubTarget  = Path.of(directory, "public",  alias + ".pub");

        Files.createDirectories(privTarget.getParent());
        Files.createDirectories(pubTarget.getParent());

        // prevents unpaired keys
        Files.write(pubTarget, pubBlob, StandardOpenOption.CREATE_NEW);
        try {
            Files.write(privTarget, privBlob, StandardOpenOption.CREATE_NEW);
        } catch (IOException e) {
            Files.deleteIfExists(pubTarget);
            throw e;
        } finally {
            Arrays.fill(privBlob, (byte) 0);
        }
    }

    public PublicKey getPublicKey(String alias) throws GeneralSecurityException, IOException {
        validateAlias(alias);
        byte[] blob = getByAlias(alias, "public");
        return pubStorage.loadKey(blob);
        // Query key using alias
    }

    public PrivateKey getPrivateKey(String alias, char[] password) throws GeneralSecurityException, IOException {
        validateAlias(alias);
        byte[] blob = getByAlias(alias, "private");
        return privStorage.loadKey(blob, password);
    }

    private byte[] getByAlias(String alias, String keyType) throws IOException{
        String dir, ext;
        dir = keyType.equals("public") ? "public" : "private";
        ext = keyType.equals("public") ? ".pub" : ".key";

        Path file = Path.of(directory, dir, alias + ext);
        return Files.readAllBytes(file);
    }

    private Path privPath(String alias) { return Path.of(directory, "private", alias + ".key"); }
    private Path pubPath(String alias)  { return Path.of(directory, "public",  alias + ".pub"); }

    /** Deletes both halves of the pair. Password is verified first. */
    public void deleteKey(String alias, char[] password)
            throws GeneralSecurityException, IOException {
        
        validateAlias(alias);
        Path priv = privPath(alias), pub = pubPath(alias);

        if (!Files.exists(priv)) throw new IOException("Key not found: " + alias);

        getPrivateKey(alias, password);   // throws if the password is wrong

        // Private first: a failure midway leaves a harmless orphan .pub,
        // not a private key that's still sitting on disk.
        Files.delete(priv);
        Files.deleteIfExists(pub);
    }

    public void changeAlias(String alias, String newAlias) throws IOException {
        validateAlias(alias);
        validateAlias(newAlias);
        if (alias.equals(newAlias)) throw new IllegalArgumentException("New name is the same as the old one.");

        Path oldPriv = privPath(alias),  newPriv = privPath(newAlias);
        Path oldPub  = pubPath(alias),   newPub  = pubPath(newAlias);

        if (!Files.exists(oldPriv)) throw new IOException("Key not found: " + alias);
        if (Files.exists(newPriv) || Files.exists(newPub)) {
            throw new IOException("A key named '" + newAlias + "' already exists.");
        }

        Files.move(oldPriv, newPriv);
        try {
            if (Files.exists(oldPub)) Files.move(oldPub, newPub);
        } catch (IOException e) {
            try { Files.move(newPriv, oldPriv); } catch (IOException ignored) { }
            throw e;
        }
    }

    public void changePassword(String alias, char[] oldPass, char[] newPass)
            throws GeneralSecurityException, IOException {
        
        validateAlias(alias);
        if (newPass == null || newPass.length == 0) throw new IllegalArgumentException("Invalid password!");

        Path priv = privPath(alias);
        PrivateKey key = getPrivateKey(alias, oldPass);
        byte[] blob = privStorage.storeKey(key, newPass);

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

    /**Ensures that key aliases contain only permitted filename characters and cannot specify external paths. */
    private static void validateAlias(String alias) {
        if (alias == null || !alias.matches("[a-zA-Z0-9_-]+")) {
            throw new IllegalArgumentException(
                "Invalid key alias. Use only letters, numbers, "
                + "underscores, and hyphens."
            );
        }
    }
}