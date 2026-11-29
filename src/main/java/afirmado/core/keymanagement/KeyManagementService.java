package afirmado.core.keymanagement;
import java.nio.file.Files;
import java.nio.file.Path;
import java.io.File;
import java.io.FileNotFoundException;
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

    public PrivateKey getPrivateKey(String alias, char[] password, String algo) throws GeneralSecurityException, IOException {
        byte[] blob = queryFile(alias, "private");
        return PrivateKeyStorageService.loadKey(blob, password, algo);
    }

    public void rotateKey(String alias, char[] password, String algo) throws IOException, GeneralSecurityException {
        // If authorized, overwrites curr private key, gen new key, add to list of public keys for alias
        getPrivateKey(alias, password, algo);
    }

    private byte[] queryFile(String alias, String keyType) throws IOException{
        String extension = keyType.equals("public") ? ".pub" : ".key";
        File f = new File(directory, alias + extension);
        if (f.isFile()) {
            return Files.readAllBytes(f.toPath());
        }

        throw new FileNotFoundException("a");
    }
}