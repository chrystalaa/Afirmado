package afirmado.core.signing;      // tells which package the interface belongs to

// import java.security - built in library package for cryptographic operations

import java.security.GeneralSecurityException;      // parent exception class for all crypto related errors
import java.security.PrivateKey;        // interface representing a private cryptographic key
import java.security.PublicKey;         // interface representing a public cryptographic key

/**
 * defines the common operations that concrete signing services (RSA and ECDSA) must implement.
 *
 * Defines the Strategy contract for signing document bytes and verifying digital
 * signatures with asymmetric keys.
 */
public interface SignatureService {
    /**
     * creates a digital signature using document data and private key
     *
     * @param documentData the original document bytes
     * @param privateKey the signing key
     * @return the detached signature bytes
     * @throws GeneralSecurityException if signing fails
     */
    byte[] sign(byte[] documentData, PrivateKey privateKey)
        throws GeneralSecurityException;

    /**
     * checks whether the signature is valid for the given document and public key
     *
     * @param documentData the original document bytes
     * @param signature the detached signature bytes
     * @param publicKey the verification key
     * @return true if the signature is valid
     * @throws GeneralSecurityException if verification cannot be performed
     */
    boolean verify(byte[] documentData, byte[] signature, PublicKey publicKey)
        throws GeneralSecurityException;        
}
