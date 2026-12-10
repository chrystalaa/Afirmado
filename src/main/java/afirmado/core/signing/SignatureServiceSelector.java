
package afirmado.core.signing;

import java.security.Key;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Selects registered signature factories and resolves
 * signature algorithms from cryptographic keys.
 *
 * Supports the Open-Closed Principle through
 * registration-based algorithm extension.
 */
public class SignatureServiceSelector {
    
    private final Map<String, SignatureFactory> factories = new HashMap<>();
    private final Map<String, String> keyAlgorithms = new HashMap<>();
    private final Map<String, String> signatureAlgorithms = new HashMap<>();

    /**
     * Registers the default algorithms supported by Afirmado.
     */
    public SignatureServiceSelector(){
        registerAlgorithm(
                "RSA",
                "RSA",
                new RSASignatureFactory(),
                "SHA256withRSA"
        );

        registerAlgorithm(
                "EC",
                "ECDSA",
                new ECDSASignatureFactory(),
                "SHA256withECDSA"
        );
    }

    /**
     * Registers a signature factory and its corresponding
     * key algorithm, signature algorithm, and optional aliases.
     */
    public void registerAlgorithm(
            String keyAlgorithm,
            String signatureAlgorithm,
            SignatureFactory factory,
            String... aliases) {

        Objects.requireNonNull(factory,"Signature factory is required.");

        String keyName = normalize(keyAlgorithm);
        String signatureName = normalize(signatureAlgorithm);

        Set<String> names = new HashSet<>();
        names.add(signatureName);

        for (String alias : aliases) {
            names.add(normalize(alias));
        }

        // prevent accidental replacement of registered algorithms
        if (keyAlgorithms.containsKey(keyName)|| names.stream().anyMatch(factories::containsKey)) {
            throw new IllegalArgumentException("Algorithm is already registered.");
        }

        for (String name : names) {
            factories.put(name, factory);
            signatureAlgorithms.put(name, keyName);
        }

        keyAlgorithms.put(keyName, signatureName);
    }

    /**
     * Creates a signature service through its registered factory.
     */
    public SignatureService createService(String algorithm) {

        SignatureFactory factory = factories.get(normalize(algorithm));
        
        if (factory == null) {
            throw new IllegalArgumentException(
                "Unsupported signature algorithm: " + algorithm
            );
        }
        return factory.createSignatureService();
    }

    /**
     * Resolves the registered signature algorithm
     * from a public or private key.
     */
    public String resolveSignatureAlgorithm(Key key) {
        
        Objects.requireNonNull(key, "Key is required.");
        String algorithm = keyAlgorithms.get(normalize(key.getAlgorithm()));
        
        if (algorithm == null) {
            throw new IllegalArgumentException("Unsupported key algorithm: " + key.getAlgorithm());
        }
        
        return algorithm;
    }

    /**
     * Resolves the key algorithm required by a registered
     * signature algorithm.
     */
    public String resolveKeyAlgorithm(String signatureAlgorithm) {

        String keyAlgorithm =
                signatureAlgorithms.get(normalize(signatureAlgorithm));

        if (keyAlgorithm == null) {
            throw new IllegalArgumentException(
                    "Unsupported signature algorithm: "
                            + signatureAlgorithm);
        }

        return keyAlgorithm;
    }

    /**
     * Normalizes algorithm names for case-insensitive lookup.
     */
    private static String normalize(String algorithm) {
        if (algorithm == null || algorithm.isBlank()) {
            throw new IllegalArgumentException(
                "Signature algorithm is required."
            );
        }
        return algorithm.toUpperCase(Locale.ROOT);
    }
}
