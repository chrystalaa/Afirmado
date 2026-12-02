package afirmado.core.keymanagement;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.X509EncodedKeySpec;

public class PublicKeyStorageService {

    public static byte[] storeKey(String alias, PublicKey publicKey) {
        String algo = publicKey.getAlgorithm();
        // TODO: Add algorithm to header for metadata processing.
        byte[] blob = publicKey.getEncoded();
        return blob;
    }
    
    public static PublicKey loadKey(byte[] blob, String keyAlgorithm) throws GeneralSecurityException {
        return KeyFactory.getInstance(keyAlgorithm)
                         .generatePublic(new X509EncodedKeySpec(blob));
    }
}
