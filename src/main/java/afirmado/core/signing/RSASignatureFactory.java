package afirmado.core.signing;

// concrete factory for RSA signing service
public class RSASignatureFactory extends SignatureFactory {
    @Override
    // creates and returns a signing service
    public SignatureService createSignatureService() {
        // creates the actual RSA implementation
        return new RSASignatureService();
    }
}
