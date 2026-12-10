package afirmado.core.signing;

/**
 * concrete factory for RSA signing service
 *
 * Creates RSA signature services as a concrete factory in the Factory Method pattern.
 */
public class RSASignatureFactory extends SignatureFactory {
    @Override
    // creates and returns a signing service
    public SignatureService createSignatureService() {
        // creates the actual RSA implementation
        return new RSASignatureService();
    }
}
