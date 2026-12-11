package afirmado.core.signing;

import java.security.GeneralSecurityException;
import java.security.PrivateKey;
import java.security.PublicKey;
import java.security.Signature;

/**
 * Implements the SignatureService strategy using SHA256withRSA for signing and
 * verification.
 */
public class RSASignatureService implements SignatureService{
    // algorithm used for RSA digital signing and verification
    private static final String SIGNATURE_ALGORITHM = "SHA256withRSA";

    @Override
    public byte[] sign(byte[] documentData, PrivateKey privateKey) throws GeneralSecurityException{
        // creates Signature object using implementation of SHA256withRSA
        Signature signature = Signature.getInstance(SIGNATURE_ALGORITHM);
        signature.initSign(privateKey);         // prepares the Signature object to sign using provided private key
        signature.update(documentData);         // supplies the document data to Signature object for digital signing
        return signature.sign();        // generates and returns digital signature
    }

    @Override
    public boolean verify(byte[] documentData, byte[] signatureBytes, PublicKey publicKey) throws GeneralSecurityException{
        // creates Signature object using implementation of SHA256withRSA
        // verification must use the same signature algorithm that was used when signing
        Signature signature = Signature.getInstance(SIGNATURE_ALGORITHM);
        signature.initVerify(publicKey);        // prepares the Signature object to verify using provided public key
        signature.update(documentData);         // provide the document data again, help us check whether a document has been changed
        return signature.verify(signatureBytes);        // checks whether the supplied signature is valid
    }
}