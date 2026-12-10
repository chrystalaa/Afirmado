package afirmado.core.signing;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import org.junit.jupiter.api.Test;
import java.security.KeyPairGenerator;
import java.util.List;

// checks whether your SignatureServiceSelector correctly chooses the appropriate signature 
// service based on the algorithm provided
/**
 * Tests signature strategy selection and algorithm registration, including
 * RSA and ECDSA service selection, key-to-signature resolution, algorithm
 * aliases, supported key algorithms, metadata, and unsupported algorithm
 * handling.
 */
public class SignatureServiceSelectorTest {
    @Test 
    // tests whether the selector chooses the RSA signature service
    public void testSelectRSA(){
        SignatureServiceSelector selector = new SignatureServiceSelector();     // creates object of SignatureServiceSelector
        SignatureService service = selector.createService("RSA");       // request the RSA service

        assertNotNull(service);     // checks that the service exists
        assertInstanceOf(RSASignatureService.class, service);       // check the actual return type
    }

    @Test
    // tests the resolution of an RSA key to its signature algorithm
    void testResolveRSAAlgorithm() throws Exception {
        SignatureServiceSelector selector = new SignatureServiceSelector();

        var keyPair = KeyPairGenerator.getInstance("RSA")
                .generateKeyPair();

        assertEquals("RSA",
                selector.resolveSignatureAlgorithm(keyPair.getPublic()));

        assertEquals("RSA",
                selector.resolveSignatureAlgorithm(keyPair.getPrivate()));
    }

    @Test 
    // tests whether the selector chooses the ECDSA signature service
    public void testSelectECDSA(){
        SignatureServiceSelector selector = new SignatureServiceSelector();     // creates object of SignatureServiceSelector
        SignatureService service = selector.createService("ECDSA");     // request the ECDSA service

        assertNotNull(service);      // checks that the service exists
        assertInstanceOf(ECDSASignatureService.class, service);         // check the actual return type
    }

    @Test
    // tests the resolution of an EC key to the ECDSA signature algorithm
    void testResolveECDSAAlgorithm() throws Exception {
        SignatureServiceSelector selector = new SignatureServiceSelector();

        var keyPair = KeyPairGenerator.getInstance("EC")
                .generateKeyPair();

        assertEquals("ECDSA",
                selector.resolveSignatureAlgorithm(keyPair.getPublic()));

        assertEquals("ECDSA",
                selector.resolveSignatureAlgorithm(keyPair.getPrivate()));
    }

    @Test
    // tests whether the selector rejects unsupported algorithms
    // test is slightly different because we're expecting an error
    public void testUnsupportedAlgorithm(){
        SignatureServiceSelector selector = new SignatureServiceSelector();

        assertThrows(
            IllegalArgumentException.class, () -> selector.createService("DSA")
        );
    }

    @Test
    // tests when registers a new algorithm
    void testRegisterAdditionalAlgorithm() {
        SignatureServiceSelector selector = new SignatureServiceSelector();

        // use an existing factory as a test-only stand-in
        selector.registerAlgorithm(
                "TEST-KEY",
                "TEST-SIGNATURE",
                new RSASignatureFactory()
        );

        SignatureService service = selector.createService("TEST-SIGNATURE");

        assertInstanceOf(RSASignatureService.class, service);
        assertEquals(
                "TEST-KEY",
                selector.resolveKeyAlgorithm("TEST-SIGNATURE")
        );
        assertTrue(
            selector.getSupportedSignatureAlgorithms()
                    .contains("TEST-SIGNATURE")
        );
        assertTrue(selector.isSupportedKeyAlgorithm("TEST-KEY"));
    }

    @Test
    // tests signature-to-key algorithm mapping for RSA
    void testResolveRSAKeyAlgorithm() {
        SignatureServiceSelector selector =  new SignatureServiceSelector();

        assertEquals("RSA", selector.resolveKeyAlgorithm("RSA"));
    }

    @Test
    // tests signature-to-key algorithm mapping for ECDSA
    void testResolveECKeyAlgorithm() {
        SignatureServiceSelector selector = new SignatureServiceSelector();

        assertEquals("EC", selector.resolveKeyAlgorithm("ECDSA"));
    }

    @Test
    // tests mapping through registered algorithm aliases
    void testResolveKeyAlgorithmFromAlias() {
        SignatureServiceSelector selector = new SignatureServiceSelector();

        assertEquals("RSA",
                selector.resolveKeyAlgorithm("SHA256withRSA"));

        assertEquals("EC",
                selector.resolveKeyAlgorithm("SHA256withECDSA"));
    }

    @Test
    // tests rejection of unregistered signature algorithms
    void testResolveUnsupportedKeyAlgorithm() {
        SignatureServiceSelector selector = new SignatureServiceSelector();

        assertThrows(
                IllegalArgumentException.class,
                () -> selector.resolveKeyAlgorithm("Unsupported")
        );
    }

    @Test
    void testGetSupportedSignatureAlgorithms() {
        SignatureServiceSelector selector = new SignatureServiceSelector();

        assertEquals(
            List.of("RSA", "ECDSA"),
            selector.getSupportedSignatureAlgorithms()
        );
    }

    @Test
    void testGetAlgorithmInfo() {
        SignatureServiceSelector selector = new SignatureServiceSelector();

        assertEquals(
            "2048-bit",
            selector.getAlgorithmInfo("RSA").parameters()
        );
        assertEquals(
            "P-256 Curve",
            selector.getAlgorithmInfo("ECDSA").parameters()
        );
    }

    @Test
    void testGetAlgorithmInfoFromAlias() {

        SignatureServiceSelector selector =
                new SignatureServiceSelector();

        assertEquals(
            selector.getAlgorithmInfo("RSA"),
            selector.getAlgorithmInfo("SHA256withRSA")
        );
    }

    @Test
    void testSupportedKeyAlgorithms() {
        SignatureServiceSelector selector =
                new SignatureServiceSelector();

        assertTrue(selector.isSupportedKeyAlgorithm("RSA"));
        assertTrue(selector.isSupportedKeyAlgorithm("EC"));
        assertTrue(selector.isSupportedKeyAlgorithm("rsa"));
    }

    @Test
    void testUnsupportedKeyAlgorithms() {
        SignatureServiceSelector selector =
                new SignatureServiceSelector();

        assertFalse(selector.isSupportedKeyAlgorithm("Unknown"));
        assertFalse(selector.isSupportedKeyAlgorithm("Unsupported"));
        assertFalse(selector.isSupportedKeyAlgorithm(""));
        assertFalse(selector.isSupportedKeyAlgorithm(null));
    }
}
