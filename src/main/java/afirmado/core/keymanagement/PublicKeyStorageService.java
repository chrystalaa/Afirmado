package afirmado.core.keymanagement;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.spec.X509EncodedKeySpec;

public class PublicKeyStorageService {
    private static final String[] SUPPORTED_ALGORITHMS = {"RSA", "EC"};

    public static byte[] storeKey(PublicKey publicKey) {
        return publicKey.getEncoded();
    }

    public static PublicKey loadKey(byte[] blob) throws GeneralSecurityException {
        X509EncodedKeySpec spec = new X509EncodedKeySpec(blob);
        for (String algorithm : SUPPORTED_ALGORITHMS) {
            try {
                return KeyFactory.getInstance(algorithm).generatePublic(spec);
            } catch (InvalidKeySpecException e) {
                // wrong key type, try the next one
            }
        }
        throw new InvalidKeySpecException("Unsupported or malformed public key (expected RSA or EC).");
    }
}
