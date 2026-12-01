package afirmado.core.verification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.spec.ECGenParameterSpec;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import afirmado.events.EventPublisher;

public class VerificationServiceTest {
    
    private static final String DOCUMENT_NAME = "document.txt";
    private static final String KEY_ID = "test-key-001";

    private static final byte[] DOCUMENT = "Original document content"
        .getBytes(StandardCharsets.UTF_8);

    private VerificationService verificationService;

    private KeyPair rsaKeys;
    private KeyPair ecKeys;

    private byte[] rsaSignature;
    private byte[] ecSignature;


    // initialize before each test to make sure each test runs independently
    @BeforeEach
    void setUp() throws GeneralSecurityException {
        verificationService = new VerificationService(new EventPublisher());
        
        // generate RSA key pair
        KeyPairGenerator rsaGenerator = KeyPairGenerator.getInstance("RSA");
        rsaGenerator.initialize(2048);
        rsaKeys = rsaGenerator.generateKeyPair();

        // generate EC key pair
        KeyPairGenerator ecGenerator = KeyPairGenerator.getInstance("EC");
        ecGenerator.initialize(new ECGenParameterSpec("secp256r1"));
        ecKeys = ecGenerator.generateKeyPair();

        // generate RSA digital signature
        rsaSignature = sign(
                DOCUMENT,
                rsaKeys.getPrivate(),
                "SHA256withRSA");

        // generate ECDSA digital signature
        ecSignature = sign(
                DOCUMENT,
                ecKeys.getPrivate(),
                "SHA256withECDSA");
    }
    
    
    /**
     * Generates a digital signature for testing
     * independently of the production signing service.
     */
    private static byte[] sign(
            byte[] document,
            PrivateKey privateKey,
            String algorithm) throws GeneralSecurityException {

        Signature signer = Signature.getInstance(algorithm);
        signer.initSign(privateKey);
        signer.update(document);

        return signer.sign();
    }
    
    @Test // 01
    void testRejectNullEventPublisher() {   // must pass because constructor implements it
        assertThrows(NullPointerException.class,
                () -> new VerificationService(null));
    }

    @Test  // 02
    void testVerifyValidRsaSignature() {
        VerificationReport report = verificationService.verify(
                DOCUMENT_NAME,
                DOCUMENT,
                rsaSignature,
                rsaKeys.getPublic(),
                "RSa",
                KEY_ID
        );

        assertNotNull(report);

        assertEquals(
                VerificationResult.VALID,
                report.getResult());
    }

    @Test // 03
    void testVerifyValidEcdsaSignature() {
        VerificationReport report = verificationService.verify(
                DOCUMENT_NAME,
                DOCUMENT,
                ecSignature,
                ecKeys.getPublic(),
                "eCDSA",
                KEY_ID
        );

        assertEquals(
                VerificationResult.VALID,
                report.getResult());
    }

    @Test // 04
    void testRejectModifiedDocument() {
        byte[] modifiedDocument =
                "Modified document content".getBytes(
                        StandardCharsets.UTF_8);

        VerificationReport report = verificationService.verify(
                DOCUMENT_NAME,
                modifiedDocument,
                rsaSignature,
                rsaKeys.getPublic(),
                "rSA",
                KEY_ID
        );

        assertEquals(
                VerificationResult.INVALID,
                report.getResult());
                report.getDescription();
    }

    @Test // 05
    void testRejectIncorrectPublicKey() throws GeneralSecurityException {

        KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");

        generator.initialize(2048);
        KeyPair incorrectKeys = generator.generateKeyPair();

        VerificationReport report = verificationService.verify(
                DOCUMENT_NAME,
                DOCUMENT,
                rsaSignature,
                incorrectKeys.getPublic(),
                "rSA",
                KEY_ID
        );

        assertEquals(
                VerificationResult.INVALID,
                report.getResult());
                report.getDescription();
    }

    @Test // 06
    void testRejectModifiedSignature() {

        byte[] modifiedSignature = rsaSignature.clone();   // ensures original remains unchanged

        modifiedSignature[modifiedSignature.length - 1] ^= 1;

        VerificationReport report = verificationService.verify(
                DOCUMENT_NAME,
                DOCUMENT,
                modifiedSignature,
                rsaKeys.getPublic(),
                "rSA",
                KEY_ID
        );

        assertEquals(
                VerificationResult.INVALID,
                report.getResult());
                report.getDescription();
    }

    @Test // 07
    void testDocumentNameInReport() {

        VerificationReport report = verificationService.verify(
                DOCUMENT_NAME,
                DOCUMENT,
                rsaSignature,
                rsaKeys.getPublic(),
                "rSA",
                KEY_ID
        );

        assertEquals(
                DOCUMENT_NAME,
                report.getDocumentName());
    }

}
