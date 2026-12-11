package afirmado.core.signing;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;      // handles security-related errors, such as invalid algorithms or key generation problems 
import java.security.KeyPair;       // holds private and public key
import java.security.KeyPairGenerator;      // generates cryptographic key
import java.security.spec.ECGenParameterSpec;       // specifies which elliptic curve ecdsa will use

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import org.junit.jupiter.api.Test;

/**
 * Tests RSA and ECDSA signing and verification, including rejection of
 * modified document content and incorrect public keys.
 */
public class SignatureServiceTest {

    // sample document used for testing
    private static final byte[] DOCUMENT_DATA =
    "Afirmado test document".getBytes(StandardCharsets.UTF_8);

    // generates a key pair for the specified algorithm
    private KeyPair generateKeyPair(String algorithm)
            throws GeneralSecurityException {
        
        // provide a key pair generator for specified algorithm
        KeyPairGenerator generator =
            KeyPairGenerator.getInstance(algorithm);

        // if RSA, we configure the key size to 2048 bits, tells hoe large the RSA keys should be
        if (algorithm.equals("RSA")) {
            generator.initialize(2048);
        }

        // if generating EC keys, specify elliptic curve
        else if (algorithm.equals("EC")) {
            generator.initialize(
                new ECGenParameterSpec("secp256r1")
            );
        }

        // generate the key pair
        return generator.generateKeyPair();
    }

    // tests RSA signing and verification
    @Test
    public void testRSASigningAndVerification()
            throws GeneralSecurityException {

        // generates an RSA key pair
        KeyPair keyPair = generateKeyPair("RSA");

        // creates the RSA signature service
        SignatureService service = new RSASignatureService();

        // sign the document
        byte[] signature = service.sign(
            DOCUMENT_DATA,
            keyPair.getPrivate()
        );

        // verify the original document
        assertTrue(service.verify(
            DOCUMENT_DATA,
            signature,
            keyPair.getPublic()
        ));

        // modify the document
        byte[] modifiedDocument =
            "Modified Afirmado document".getBytes(StandardCharsets.UTF_8);

        // modified document should fail verification
        assertFalse(service.verify(
            modifiedDocument,
            signature,
            keyPair.getPublic()
        ));

        // generates another RSA key pair
        KeyPair anotherKeyPair = generateKeyPair("RSA");

        // verify using the wrong public key
        assertFalse(service.verify(
            DOCUMENT_DATA,
            signature,
            anotherKeyPair.getPublic()
        ));
    }

    // tests ECDSA signing and verification
    @Test
    public void testECDSASigningAndVerification()
            throws GeneralSecurityException {

        // generates an EC key pair
        KeyPair keyPair = generateKeyPair("EC");

        // creates the ECDSA signature service
        SignatureService service = new ECDSASignatureService();

        // signs the original document
        byte[] signature = service.sign(
            DOCUMENT_DATA,
            keyPair.getPrivate()
        );

        // checks if the original document has a valid signature
        assertTrue(service.verify(
            DOCUMENT_DATA,
            signature,
            keyPair.getPublic()
        ));

        // changes the document content
        byte[] modifiedDocument =
            "Modified Afirmado document".getBytes(StandardCharsets.UTF_8);

        // modified document should fail verification
        assertFalse(service.verify(
            modifiedDocument,
            signature,
            keyPair.getPublic()
        ));

        // generates another EC key pair
        KeyPair anotherKeyPair = generateKeyPair("EC");

        // wrong public key should fail verification
        assertFalse(service.verify(
            DOCUMENT_DATA,
            signature,
            anotherKeyPair.getPublic()
        ));
    }
}
