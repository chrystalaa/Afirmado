package afirmado.core.keymanagement;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.NoSuchAlgorithmException;
import java.security.spec.X509EncodedKeySpec;

import afirmado.exceptions.keymanagement.KeyTypeMismatchException;

public class PublicKeyStorageService {

    public byte[] storeKey(PublicKey publicKey) {
        return publicKey.getEncoded();
    }

    public PublicKey loadKey(byte[] blob) throws GeneralSecurityException {
        X509EncodedKeySpec spec = new X509EncodedKeySpec(blob);
        for (String algorithm : KeyPairFactory.getSupportedAlgorithms()) {
            try {
                return KeyFactory.getInstance(algorithm).generatePublic(spec);
            } catch (InvalidKeySpecException | NoSuchAlgorithmException e) {
                // wrong key type, try the next one
            }
        }
        throw new KeyTypeMismatchException("Public key cannot be read by the supported algorithms.");
    }
}
