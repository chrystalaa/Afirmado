package afirmado.core.keymanagement;

import java.security.GeneralSecurityException;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.InvalidKeySpecException;
import java.security.NoSuchAlgorithmException;
import java.security.spec.X509EncodedKeySpec;

import afirmado.exceptions.keymanagement.KeyTypeMismatchException;

/**
 * Encodes public keys in X.509 SubjectPublicKeyInfo format and reconstructs them using
 * registered key algorithms.
 */
public class PublicKeyStorageService {

    /**
     * Returns the encoded public-key bytes.
     *
     * @param publicKey the public key to encode
     * @return the public key's encoded bytes
     */
    public byte[] storeKey(PublicKey publicKey) {
        return publicKey.getEncoded();
    }

    /**
     * Reconstructs a public key by trying the registered key algorithms.
     *
     * @param blob the X.509 SubjectPublicKeyInfo bytes
     * @return the reconstructed public key
     * @throws GeneralSecurityException if no registered algorithm can reconstruct the key
     */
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
