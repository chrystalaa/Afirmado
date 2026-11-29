package afirmado.core.keymanagement;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.*;
import java.io.IOException;

public class KeyManagementService {
    private final static int BIT_SIZE = 2048; 
    private final static String directory = "src/main/java/afirmado/persistence/keystore/";

    public static void createPersistentKey(String sigType, String alias, char[] password) throws GeneralSecurityException, IOException {
        KeyPairGenerator generator = KeyPairGenerator.getInstance(sigType);
        generator.initialize(BIT_SIZE);
        KeyPair pair = generator.generateKeyPair();

        PrivateKey privateKey = pair.getPrivate();
        PublicKey publicKey = pair.getPublic();

        // Write private key, store in private subdir
        byte[] blob = PrivateKeyStorageService.storeKey(alias, privateKey, password);
        Files.write(Path.of(directory + "private//" + alias + ".key"), blob);
    }

    public void getPublicKey(String alias){
        // Query key using alias
    }

    public void getPrivateKey(String alias, char[] password){
        // Check if password yields same hash,
    }

    public void rotateKey(String alias, char[] password){
        // If authorized, overwrites curr private key, gen new key, add to list of public keys for alias
        getPrivateKey(alias, password);
    }
}