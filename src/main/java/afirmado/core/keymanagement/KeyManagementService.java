package afirmado.core.keymanagement;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Arrays;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PublicKey;
import java.security.PrivateKey;
import java.security.SecureRandom;
import java.security.spec.ECGenParameterSpec;


public class KeyManagementService {
    private final static int RSA_SIZE = 2048;
    static String directory = "src/main/java/afirmado/persistence/keystore/";

    public static void createPersistentKey(String alias, char[] password, String algo, boolean rotate) 
        throws GeneralSecurityException, IOException {
        
        KeyPairGenerator generator = KeyPairGenerator.getInstance(algo);
        
        switch (algo) {
            case "EC":
                // elliptic curve for 256bit EC
                ECGenParameterSpec ECSpec = new ECGenParameterSpec("secp256r1");
                generator.initialize(ECSpec, new SecureRandom());
                break;
            case "RSA":
                // init 2048 bit RSA
                generator.initialize(RSA_SIZE);
                break;
            default:
                throw new IllegalArgumentException("No such algorithm " + algo + " is implemented.");
        }

        KeyPair pair = generator.generateKeyPair();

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

    public static void rotateKey(String alias, char[] password, String algo) throws IOException, GeneralSecurityException {
        // TODO: Oerwrites curr private key, gen new key, add to list of public keys for alias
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