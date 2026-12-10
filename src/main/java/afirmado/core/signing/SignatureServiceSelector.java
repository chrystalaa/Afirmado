
package afirmado.core.signing;

import java.security.Key;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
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
    private final Map<String, AlgorithmInfo> algorithmInfo = new LinkedHashMap<>();
    /**
     * Registers the default algorithms supported by Afirmado.
     */
    public SignatureServiceSelector() {
        registerAlgorithm(
            "RSA",
            "RSA",
            new RSASignatureFactory(),
            new AlgorithmInfo(
                "RSA / SHA-256",
                "2048-bit",
                "Generate new RSA key pair for broad PKI compatibility"
            ),
            "SHA256withRSA"
        );
        registerAlgorithm(
            "EC",
            "ECDSA",
            new ECDSASignatureFactory(),
            new AlgorithmInfo(
                "ECDSA / SHA-256",
                "P-256 Curve",
                "Generate new ECDSA key pair with compact signatures"
            ),
            "SHA256withECDSA"
        );
    }

    /**
     * Descriptive information about a registered
     * signature algorithm.
     */
    public record AlgorithmInfo(
            String title,
            String parameters,
            String description
    ) {}

    public void registerAlgorithm(
            String keyAlgorithm,
            String signatureAlgorithm,
            SignatureFactory factory,
            String... aliases) {

        registerAlgorithm(
            keyAlgorithm,
            signatureAlgorithm,
            factory,
            new AlgorithmInfo(
                signatureAlgorithm,
                keyAlgorithm + " key",
                "Generate a new " + signatureAlgorithm + " key pair"
            ),
            aliases
        );
    }

    public void registerAlgorithm(
            String keyAlgorithm,
            String signatureAlgorithm,
            SignatureFactory factory,
            AlgorithmInfo info,
            String... aliases) {

        Objects.requireNonNull(factory, "Factory is required.");
        Objects.requireNonNull(info, "Algorithm information is required.");

        String keyName = normalize(keyAlgorithm);
        String signatureName = normalize(signatureAlgorithm);

        Set<String> names = new HashSet<>();
        names.add(signatureName);

        for (String alias : aliases) {
            names.add(normalize(alias));
        }

        if (keyAlgorithms.containsKey(keyName)
                || names.stream().anyMatch(factories::containsKey)) {

            throw new IllegalArgumentException(
                    "Algorithm is already registered.");
        }

        for (String name : names) {
            factories.put(name, factory);
            signatureAlgorithms.put(name, keyName);
        }

        keyAlgorithms.put(keyName, signatureName);

        // register metadata only for the canonical signature name
        algorithmInfo.put(signatureName, info);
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

    /**
     * Checks whether a key algorithm has a registered
     * signature algorithm.
     */
    public boolean isSupportedKeyAlgorithm(String keyAlgorithm) {
        if (keyAlgorithm == null || keyAlgorithm.isBlank()) {
            return false;
        }

        return keyAlgorithms.containsKey(normalize(keyAlgorithm));
    }

    /**
     * Returns registered canonical signature algorithm names
     * in registration order.
     */
    public List<String> getSupportedSignatureAlgorithms() {
        return List.copyOf(algorithmInfo.keySet());
    }

    /**
     * Retrieves descriptive information about an algorithm.
     */
    public AlgorithmInfo getAlgorithmInfo(String algorithm) {

        String keyName = resolveKeyAlgorithm(algorithm);
        String signatureName = keyAlgorithms.get(keyName);

        return algorithmInfo.get(signatureName);
    }
}
