package afirmado.core.signing;      // tells which package the interface belongs to

// import java.security - built in library package for cryptographic operations

import java.security.GeneralSecurityException;      // parent exception class for all crypto related errors
import java.security.PrivateKey;        // interface representing a private cryptographic key
import java.security.PublicKey;         // interface representing a public cryptographic key

// defines the common operations that concrete signing services (RSA and ECDSA) must implement.
public interface SignatureService {
    // creates a digital signature using document data and private key
    byte[] sign(byte[] documentData, PrivateKey privateKey)
        throws GeneralSecurityException;

    // checks whether the signature is valid for the given document and public key
    boolean verify(byte[] documentData, byte[] signature, PublicKey publicKey)
        throws GeneralSecurityException;        
}
