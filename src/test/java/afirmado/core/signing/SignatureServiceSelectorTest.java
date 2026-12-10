package afirmado.core.signing;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import org.junit.jupiter.api.Test;

// checks whether your SignatureServiceSelector correctly chooses the appropriate signature 
// service based on the algorithm provided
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
    // tests whether the selector chooses the ECDSA signature service
    public void testSelectECDSA(){
        SignatureServiceSelector selector = new SignatureServiceSelector();     // creates object of SignatureServiceSelector
        SignatureService service = selector.createService("ECDSA");     // request the ECDSA service

        assertNotNull(service);      // checks that the service exists
        assertInstanceOf(ECDSASignatureService.class, service);         // check the actual return type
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
        SignatureServiceSelector selector =
                new SignatureServiceSelector();

        // use an existing factory as a test-only stand-in
        selector.registerAlgorithm(
                "TEST-KEY",
                "TEST-SIGNATURE",
                new RSASignatureFactory()
        );

        SignatureService service = selector.createService("TEST-SIGNATURE");

        assertInstanceOf(RSASignatureService.class, service);
    }
}
