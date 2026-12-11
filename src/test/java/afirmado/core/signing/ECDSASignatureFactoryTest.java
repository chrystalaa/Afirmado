package afirmado.core.signing;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests creation of the ECDSA signature service through its concrete
 * factory.
 */
public class ECDSASignatureFactoryTest {
    @Test 
    public void testCreateSignatureService(){
        ECDSASignatureFactory factory = new ECDSASignatureFactory();        // creates the factory
        SignatureService service = factory.createSignatureService();        // asks the factory to create a signature service

        assertNotNull(service);         // checks that the factory actually returned an object
        assertInstanceOf(ECDSASignatureService.class, service);     // checks that the returned object is an ECDSASignatureService
    }
}
