package afirmado.core.signing;

public class SignatureServiceSelector {

    public SignatureService createService(String algorithm){
        if (algorithm.equalsIgnoreCase("RSA")){
            SignatureFactory factory = new RSASignatureFactory();
            return factory.createSignatureService();
        }

        if(algorithm.equalsIgnoreCase("ECDSA")){
            SignatureFactory factory = new ECDSASignatureFactory();
            return factory.createSignatureService();
        }

        throw new IllegalArgumentException("Unsupported signature algorithm: " + algorithm);
    }
}
