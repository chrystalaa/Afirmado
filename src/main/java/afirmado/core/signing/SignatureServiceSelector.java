
package afirmado.core.signing;

public class SignatureServiceSelector {

    public SignatureService createService(String algorithm) {
        if (algorithm == null) {
            throw new IllegalArgumentException(
                "Signature algorithm is required."
            );
        }

        if (algorithm.equalsIgnoreCase("RSA")
                || algorithm.equalsIgnoreCase("SHA256withRSA")) {
            SignatureFactory factory = new RSASignatureFactory();
            return factory.createSignatureService();
        }

        if (algorithm.equalsIgnoreCase("ECDSA")
                || algorithm.equalsIgnoreCase("SHA256withECDSA")) {
            SignatureFactory factory = new ECDSASignatureFactory();
            return factory.createSignatureService();
        }

        throw new IllegalArgumentException(
            "Unsupported signature algorithm: " + algorithm
        );
    }
}
