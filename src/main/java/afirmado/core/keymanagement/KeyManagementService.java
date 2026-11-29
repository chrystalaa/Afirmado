package afirmado.core.keymanagement;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.File;
import java.io.FileNotFoundException;
import java.security.*;
import java.util.Base64;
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

        Files.createDirectories(Path.of(directory + "/private"));

        Files.write(Path.of(directory + "private//" + alias + ".key"), blob);
    }

    public static void getPublicKey(String alias){
        // Query key using alias
    }

    public static PrivateKey getPrivateKey(String alias, char[] password, String algo) throws GeneralSecurityException, IOException {
        byte[] blob = queryFile(alias, "private");
        return PrivateKeyStorageService.loadKey(blob, password, algo);
    }

    public static void rotateKey(String alias, char[] password, String algo) throws IOException, GeneralSecurityException {
        // If authorized, overwrites curr private key, gen new key, add to list of public keys for alias
        getPrivateKey(alias, password, algo);
    }

    private static byte[] queryFile(String alias, String keyType) throws IOException{
        String dir, ext;
        dir = keyType.equals("public") ? "public" : "private";
        ext = keyType.equals("public") ? ".pub" : ".key";

        Path file = Path.of(directory, dir, alias + ext);
        return Files.readAllBytes(file);
    }
}