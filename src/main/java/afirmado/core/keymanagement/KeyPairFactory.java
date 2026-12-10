package afirmado.core.keymanagement;

import java.security.InvalidAlgorithmParameterException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.ECGenParameterSpec;

public class KeyPairFactory {

    private final static int RSA_SIZE = 2048;
    
    /**
     * A factory model that generates a key pair based on the implemented algorithms.
     */
    public static KeyPair generateKeyPair(String algo) throws NoSuchAlgorithmException, InvalidAlgorithmParameterException {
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
                throw new NoSuchAlgorithmException("Algorithm '" + algo + "' is not supported.");
        }

        return generator.generateKeyPair();
    }
}
