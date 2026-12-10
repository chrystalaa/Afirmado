package afirmado.core.signing;

import java.security.MessageDigest;         // Java class that provides hashing functionality 
import java.security.NoSuchAlgorithmException;          // an exception that can occur if Java cannot find the requested hashing algorithm

/**
 * receives document data and produce SHA-256 hash
 */
public class HashingService {
    // stores the name of the hashing algorithm used by this service
    // SHA-256 produces a 256-bit (32-byte) hash
    private static final String HASH_ALGORITHM = "SHA-256";

    /**
     * converts the document into SHA-256 hash
     *
     * @param documentData the document bytes
     * @return the 32-byte SHA-256 digest
     * @throws NoSuchAlgorithmException if SHA-256 is unavailable
     */
    public byte[] hash(byte[] documentData) throws NoSuchAlgorithmException{
        MessageDigest digest = MessageDigest.getInstance(HASH_ALGORITHM);       // creates hashing object configured for SHA-256
        return digest.digest(documentData);         // computes the hash of the document data
    }
}
