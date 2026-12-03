package afirmado.core.keymanagement;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.PublicKey;
import java.security.PrivateKey;


public class KeyManagementService {
    static String directory = "src/main/java/afirmado/persistence/keystore/";

    public static void createPersistentKey(String alias, char[] password, String algo, boolean rotate) 
        throws GeneralSecurityException, IOException {

        KeyPair pair = KeyPairFactory.generateKeyPair(algo);

        // Load keys
        PrivateKey privateKey = pair.getPrivate();
        PublicKey publicKey = pair.getPublic();

        byte[] privBlob = PrivateKeyStorageService.storeKey(alias, privateKey, password);
        byte[] pubBlob  = PublicKeyStorageService.storeKey(alias, publicKey);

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

    public static PublicKey getPublicKey(String alias, String algo) throws GeneralSecurityException, IOException {
        byte[] blob = queryFile(alias, "public");
        return PublicKeyStorageService.loadKey(blob, algo);
        // Query key using alias
    }

    public static PrivateKey getPrivateKey(String alias, char[] password, String algo) throws GeneralSecurityException, IOException {
        byte[] blob = queryFile(alias, "private");
        return PrivateKeyStorageService.loadKey(blob, password, algo);
    }

    private static byte[] queryFile(String alias, String keyType) throws IOException{
        String dir, ext;
        dir = keyType.equals("public") ? "public" : "private";
        ext = keyType.equals("public") ? ".pub" : ".key";

        Path file = Path.of(directory, dir, alias + ext);
        return Files.readAllBytes(file);
    }
}