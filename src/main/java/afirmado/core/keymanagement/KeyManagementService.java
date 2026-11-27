package afirmado.core.keymanagement;
import java.security.*;

public class KeyManagementService {
    private final static int BIT_SIZE = 2048; 

    public void createPersistentKey(String sigType, String alias, char[] password) throws NoSuchAlgorithmException {
        KeyPairGenerator generator = KeyPairGenerator.getInstance(sigType);
        generator.initialize(BIT_SIZE);
        KeyPair pair = generator.generateKeyPair();

        PrivateKey privateKey = pair.getPrivate();
        PublicKey publicKey = pair.getPublic();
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