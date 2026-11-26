package afirmado.core.signing;

// concrete factory for ECDSA signing service
public class ECDSASignatureFactory extends SignatureFactory {
    @Override
    // creates and returns a signing service
    public SignatureService createSignatureService() {
        // creates the actual ECDSA implementation
        return new ECDSASignatureService();
    }
}