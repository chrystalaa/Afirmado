package afirmado.integration;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.PrivateKey;
import java.security.PublicKey;

import afirmado.core.keymanagement.KeyPairFactory;
import afirmado.core.keymanagement.PublicKeyStorageService;
import afirmado.core.keymanagement.PrivateKeyStorageService;
import afirmado.core.signing.SignatureService;
import afirmado.core.signing.SignatureServiceSelector;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

public class AlgorithmIntegrationTest {

    private final SignatureServiceSelector selector = new SignatureServiceSelector();
    private final PublicKeyStorageService publicStorage = new PublicKeyStorageService();
    private final PrivateKeyStorageService privateStorage = new PrivateKeyStorageService();
    private final byte[] document = "Afirmado integration test".getBytes(StandardCharsets.UTF_8);

    @Test
    void testRSAIntegration() throws Exception {
        testAlgorithm("RSA");
    }

    @Test
    void testECDSAIntegration() throws Exception {
        testAlgorithm("ECDSA");
    }

    /**
     * Tests the complete cryptographic workflow without
     * algorithm-specific implementation logic.
     */
    private void testAlgorithm(String algorithm) throws Exception {

        // Resolve the required key algorithm.
        String keyAlgorithm = selector.resolveKeyAlgorithm(algorithm);

        // Generate a key pair through the registry.
        KeyPair pair = KeyPairFactory.generateKeyPair(keyAlgorithm);

        // Store and reconstruct the public key.
        PublicKey publicKey = publicStorage.loadKey(publicStorage.storeKey(pair.getPublic())
        );

        // Encrypt and reconstruct the private key.
        byte[] encryptedKey = privateStorage.storeKey(
                pair.getPrivate(),
                "IntegrationTestPassword".toCharArray()
        );

        PrivateKey privateKey = privateStorage.loadKey(
                encryptedKey,
                "IntegrationTestPassword".toCharArray()
        );

        // Verify automatic algorithm identification.
        assertEquals(
                algorithm,
                selector.resolveSignatureAlgorithm(privateKey)
        );

        assertEquals(
                algorithm,
                selector.resolveSignatureAlgorithm(publicKey)
        );

        assertTrue(
                selector.isSupportedKeyAlgorithm(
                        publicKey.getAlgorithm())
        );

        // Create the registered signature strategy.
        SignatureService service = selector.createService(algorithm);

        // Sign and verify the document.
        byte[] signature = service.sign(document, privateKey);

        assertTrue(
                service.verify(document, signature, publicKey)
        );

        // Confirm that document modification is detected.
        byte[] modifiedDocument = "Modified document".getBytes(StandardCharsets.UTF_8);

        assertFalse(
                service.verify(
                        modifiedDocument,
                        signature,
                        publicKey
                )
        );
    }
}