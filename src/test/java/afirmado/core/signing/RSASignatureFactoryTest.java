package afirmado.core.signing;

import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import org.junit.jupiter.api.Test;

/**
 * Tests creation of the RSA signature service through its concrete factory.
 */
public class RSASignatureFactoryTest {
    // tests whether the RSA factory creates an RSA signature service
    @Test 
    public void testCreateSignatureService(){
        RSASignatureFactory factory = new RSASignatureFactory();        // creates the RSA factory
        SignatureService service = factory.createSignatureService();        // asks the factory to create a signature service

        assertNotNull(service);     // checks if the factory actually returned an object
        assertInstanceOf(RSASignatureService.class, service);       // checks that the returned object is an RSASignatureService
    }
    
}
