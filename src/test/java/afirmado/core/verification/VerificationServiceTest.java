package afirmado.core.verification;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.ECGenParameterSpec;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import afirmado.events.AppEvent;
import afirmado.events.AppEventType;
import afirmado.events.EventPublisher;

/**
 * VerificationServiceTest: Tests cryptographic verification,
 * verification report generation, and event publishing.
 *
 * Test Cases:
 * TC01 - Reject a null event publisher.
 * TC02 - Verify a valid RSA signature.
 * TC03 - Verify a valid ECDSA signature.
 * TC04 - Reject a modified document.
 * TC05 - Reject an incorrect public key.
 * TC06 - Reject a modified signature.
 * TC07 - Confirm the document name in the report.
 * TC08 - Publish an event for valid verification.
 * TC09 - Publish an event for invalid verification.
 * TC10 - Publish an event for a cryptographic error.
 * TC11 - Confirm verification event metadata.
 */

public class VerificationServiceTest {
    
    private static final String DOCUMENT_NAME = "document.txt";
    private static final String KEY_ID = "test-key-001";

    private static final byte[] DOCUMENT = "Original document content"
        .getBytes(StandardCharsets.UTF_8);

    private VerificationService verificationService;
    private EventPublisher eventPublisher;
    private List<AppEvent> receivedEvents;

    private KeyPair rsaKeys;
    private KeyPair ecKeys;

    private byte[] rsaSignature;
    private byte[] ecSignature;


    // initialize before each test to make sure each test runs independently
    @BeforeEach
    void setUp() throws GeneralSecurityException {
        // initialize the event publisher and test observer
        eventPublisher = new EventPublisher();
        receivedEvents = new ArrayList<>();

        eventPublisher.addListener(event -> receivedEvents.add(event));

        // initialize verification service with the shared publisher
        verificationService = new VerificationService(eventPublisher);
        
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

    @Test // 08
    void testPublishValidVerificationEvent() {
        verificationService.verify(
                DOCUMENT_NAME,
                DOCUMENT,
                rsaSignature,
                rsaKeys.getPublic(),
                "RSA",
                KEY_ID
        );
        
        assertEquals(1, receivedEvents.size());
        assertEquals(
                AppEventType.VERIFICATION_COMPLETED,
                receivedEvents.get(0).getType());
    }

    @Test // 09
    void testPublishInvalidVerificationEvent() {

        byte[] modifiedDocument = "Modified document content"
                .getBytes(StandardCharsets.UTF_8);

        verificationService.verify(
                DOCUMENT_NAME,
                modifiedDocument,
                rsaSignature,
                rsaKeys.getPublic(),
                "RSA",
                KEY_ID
        );

        assertEquals(1, receivedEvents.size());

        assertEquals(
                AppEventType.VERIFICATION_FAILED,
                receivedEvents.get(0).getType());

        assertEquals(
                "INVALID",
                receivedEvents.get(0).getDetail());
    }

    @Test // 10
    void testPublishVerificationErrorEvent() {

        // use an EC public key for an RSA signature
        VerificationReport report = verificationService.verify(
                DOCUMENT_NAME,
                DOCUMENT,
                rsaSignature,
                ecKeys.getPublic(),
                "RSA",
                KEY_ID
        );

        assertEquals(
                VerificationResult.ERROR,
                report.getResult());

        assertEquals(1, receivedEvents.size());

        assertEquals(
                AppEventType.VERIFICATION_FAILED,
                receivedEvents.get(0).getType());

        assertEquals(
                "ERROR",
                receivedEvents.get(0).getDetail());
    }

    @Test // 11
    void testVerificationEventMetadata() {

        Long documentId = 1L;

        verificationService.verify(
                documentId,
                DOCUMENT_NAME,
                DOCUMENT,
                rsaSignature,
                rsaKeys.getPublic(),
                "RSA",
                KEY_ID
        );

        assertEquals(1, receivedEvents.size());

        AppEvent event = receivedEvents.get(0);

        assertEquals(documentId, event.getDocumentId());
        assertEquals(KEY_ID, event.getSubject());
        assertEquals("VALID", event.getDetail());
        assertNotNull(event.getTimestamp());
    }

}
