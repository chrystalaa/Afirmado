package afirmado.core.keymanagement;

import java.security.*;
import java.security.spec.InvalidKeySpecException;

import javax.crypto.spec.PBEKeySpec;
import javax.crypto.SecretKeyFactory;

public class PrivateKeyStorageService {

    // Constants for salting and encryption
    private static final int SALT_LEN = 16; // bytes 
    private static final int NONCE_LEN = 12; // bytes (96-bit)
    private static final int KEY_BITS = 256; // secret key size
    private static final int ITERATION_COUNT = 600_000; // hash n times 


    private static byte[] getSecretKey(char[] password, byte[] salt, int iterations) throws NoSuchAlgorithmException, InvalidKeySpecException{
        // Specifications for secret key to create
        PBEKeySpec spec = new PBEKeySpec(password, salt, ITERATION_COUNT, KEY_BITS);

        // Create salted secret key
        try {
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                                   .generateSecret(spec)
                                   .getEncoded();
        } finally {
            spec.clearPassword();
        }
    }

    public static void storeKey(String alias, PrivateKey privateKey, char[] password){
        
        // Uses password to create salt and peppered key
    }
}
