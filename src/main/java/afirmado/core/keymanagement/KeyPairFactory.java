package afirmado.core.keymanagement;

import java.security.InvalidAlgorithmParameterException;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.security.spec.ECGenParameterSpec;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.List;

/**
 * Generates key pairs using registered algorithm-specific
 * initialization strategies.
 */
public class KeyPairFactory {

    private final static int RSA_SIZE = 2048;

    private static final Map<String, GeneratorInitializer> initializers = new ConcurrentHashMap<>();


    /**
     * Represents an algorithm-specific initialization strategy.
     */
    @FunctionalInterface
    public interface GeneratorInitializer {

        /**
         * Configures a generator for the registered key algorithm.
         *
         * @param generator the key pair generator to configure
         * @throws InvalidAlgorithmParameterException if the generator parameters are invalid
         */
        void initialize(KeyPairGenerator generator)
                throws InvalidAlgorithmParameterException;
    }


    // register the default algorithms supported by Afirmado

    static {
        registerAlgorithm(
            "RSA",
            generator -> generator.initialize(RSA_SIZE)
        );
        registerAlgorithm(
            "EC",
            generator -> generator.initialize(
                new ECGenParameterSpec("secp256r1"), 
                new SecureRandom()
            )
        );
    }

    /**
     * Generates a key pair using the initializer registered for the supplied algorithm.
     *
     * @param algo the key generation algorithm name
     * @return the generated public and private key pair
     * @throws NoSuchAlgorithmException if the key generation algorithm is unavailable
     * @throws InvalidAlgorithmParameterException if the generator parameters are invalid
     */
    public static KeyPair generateKeyPair(String algo) throws NoSuchAlgorithmException, InvalidAlgorithmParameterException {
       String name = normalize(algo);

       GeneratorInitializer initializer = initializers.get(name);
        
        
        if (initializer == null){
            throw new NoSuchAlgorithmException("Algorithm '" + algo + "' is not supported.");
        }
        
        KeyPairGenerator generator = KeyPairGenerator.getInstance(name);

        initializer.initialize(generator);

        return generator.generateKeyPair();
    }

    /**
     * Registers an additional key generation algorithm.
     *
     * @param algorithm the key algorithm name to register
     * @param initializer the algorithm-specific generator initializer
     */
    public static void registerAlgorithm(
            String algorithm,
            GeneratorInitializer initializer) {

        Objects.requireNonNull(
                initializer, "Generator initializer is required.");

        String name = normalize(algorithm);

        if (initializers.putIfAbsent(name, initializer) != null) {
            throw new IllegalArgumentException(
                    "Algorithm is already registered: " + algorithm);
        }
    }

    /**
     * Normalizes algorithm names for case-insensitive lookup.
     */
    private static String normalize(String algorithm) {

        if (algorithm == null || algorithm.isBlank()) {
            throw new IllegalArgumentException( "Key algorithm is required.");
        }

        return algorithm.toUpperCase(Locale.ROOT);
    }

    /**
     * Returns a snapshot of the registered key algorithms.
     *
     * @return a snapshot of the supported key algorithm names
     */
    public static List<String> getSupportedAlgorithms() {
        return initializers.keySet()
                .stream()
                .sorted()
                .toList();
    }
}
