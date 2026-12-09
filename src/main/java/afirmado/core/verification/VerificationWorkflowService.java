package afirmado.core.verification;

import afirmado.core.document.Document;
import afirmado.core.document.DocumentManagement;
import afirmado.core.document.StoredDocument;

import afirmado.core.signature.SignatureRecord;

import afirmado.core.keymanagement.KeyManagementService;

import afirmado.exceptions.verification.VerificationException;
import java.io.IOException;
import java.nio.file.NoSuchFileException;
import java.nio.file.Files;
import java.nio.file.Path;

import java.security.GeneralSecurityException;
import java.security.PublicKey;

import java.util.Locale;
import java.util.Objects;

// temporary for alias-only public key retrieval
import java.util.List;
import java.security.spec.InvalidKeySpecException;

/**
 * VerificationWorkflowService: Coordinates document retrieval,
 * public key retrieval, automatic signature algorithm determination,
 * and cryptographic verification of stored and external documents.
 */
public class VerificationWorkflowService {

    private final PublicKeyLoader publicKeyLoader;
    private final DocumentManagement documentManagement;
    private final VerificationService verificationService;

    // temporarily supported key algorithms for public key retrieval
    private static final List<String> SUPPORTED_KEY_ALGORITHMS =
            List.of("RSA", "EC");

    public VerificationWorkflowService(
            DocumentManagement documentManagement,
            VerificationService verificationService,
            PublicKeyLoader publicKeyLoader) {

        this.documentManagement = Objects.requireNonNull(
                documentManagement,
                "Document management is required.");

        this.verificationService = Objects.requireNonNull(
                verificationService,
                "Verification service is required.");

        this.publicKeyLoader = Objects.requireNonNull(
                publicKeyLoader,
                "Public key loader is required.");
    }

    public VerificationWorkflowService(
            DocumentManagement documentManagement,
            VerificationService verificationService) {

        this(
            documentManagement,
            verificationService,
            VerificationWorkflowService::loadPublicKeyByAlias // temporarily 
        );
    }

    @FunctionalInterface
    public interface PublicKeyLoader {
        PublicKey load(String alias)
                throws GeneralSecurityException, IOException;
    }

    /**
     * Retrieves a public key using its alias by attempting
     * the supported key algorithms.
     *
     * TODO: Replace with alias-only retrieval once implemented
     * in KeyManagementService.
     */
    private static PublicKey loadPublicKeyByAlias(String alias)
            throws GeneralSecurityException, IOException {

        for (String algorithm : SUPPORTED_KEY_ALGORITHMS) {
            try {
                return new KeyManagementService().getPublicKey(alias, algorithm);

            } catch (InvalidKeySpecException e) {
                // Attempt the next supported key algorithm.
            }
        }

        throw new InvalidKeySpecException(
                "Unsupported or invalid public key: " + alias);
    }

    /**
     * Verifies a stored document using the selected public key.
     *
     * @param documentId the stored document identifier
     * @param keyAlias the alias of the selected key
     * @return the generated verification report
     */
    public VerificationReport verifyDocument(
            long documentId,
            String keyAlias)
            throws VerificationException {

        // validate key information
        if (keyAlias == null || keyAlias.isBlank()) {
            throw new IllegalArgumentException("Key alias is required.");
        }

        // retrieve the stored document
        StoredDocument stored = documentManagement
                .getDocument(documentId)
                .orElseThrow(() ->
                    new IllegalArgumentException("Document not found."));
        
        Document document = stored.document();

        // retrieve the signature associated with the selected key alias
        byte[] signature = retrieveStoredSignature(
                documentId, document, keyAlias);

        // retrieve the original document content
        byte[] documentData = document.getContent();

        // retrieve the corresponding public key
        PublicKey publicKey = retrievePublicKey(keyAlias);

        // determine the signature algorithm from the public key
        String algorithm = resolveSignatureAlgorithm(publicKey);

        // perform cryptographic verification
        // VerificationService publishes the resulting event
        return verificationService.verify(
                documentId,
                "Document #" + documentId,
                documentData,
                signature,
                publicKey,
                algorithm,
                keyAlias
        );
    }

    /**
     * Verifies an externally selected document and its detached
     * digital signature using an internally stored public key.
     *
     * @param documentPath the path of the selected document
     * @param signaturePath the path of the selected signature
     * @param keyAlias the alias of the selected key
     * @return the generated verification report
     */
    public VerificationReport verifyFile(
            Path documentPath,
            Path signaturePath,
            String keyAlias)
            throws VerificationException {

        // validate required inputs
        Objects.requireNonNull(documentPath);
        Objects.requireNonNull(signaturePath);

        if (keyAlias == null || keyAlias.isBlank()) {
            throw new IllegalArgumentException("Key alias is required.");
        }

        // retrieve document content and digital signature
        byte[] documentData = readFile(documentPath, "Document");
        byte[] signature = readFile(signaturePath, "Signature");

        // retrieve the corresponding public key
        PublicKey publicKey = retrievePublicKey(keyAlias);

        // determine the signature algorithm
        String algorithm = resolveSignatureAlgorithm(publicKey);

        // perform cryptographic verification
        return verificationService.verify(
                documentPath.getFileName().toString(),
                documentData,
                signature,
                publicKey,
                algorithm,
                keyAlias
        );
    }

    /**
     * Determines the appropriate signature strategy
     * based on the retrieved public key's algorithm.
     */
    private String resolveSignatureAlgorithm(PublicKey publicKey) throws VerificationException {
        return switch (publicKey.getAlgorithm().toUpperCase(Locale.ROOT)) {
            case "RSA" -> "RSA";
            case "EC" -> "ECDSA";
            default -> throw new VerificationException (
                    "Unsupported public key algorithm: " + publicKey.getAlgorithm());
        };
    }

    /**
     * Reads a verification input file and provides
     * a meaningful explanation if retrieval fails.
     */
    private byte[] readFile(Path path, String fileType)
            throws VerificationException {

        try {
            return Files.readAllBytes(path);

        } catch (NoSuchFileException e) {
            throw new VerificationException(
                    fileType + " file could not be found.", e);

        } catch (IOException e) {
            throw new VerificationException(
                    fileType + " file could not be read.", e);
        }
    }

    /**
     * Retrieves the public key associated with the selected alias.
     */
    private PublicKey retrievePublicKey(String keyAlias)
            throws VerificationException {

        try {
            return publicKeyLoader.load(keyAlias);

        } catch (NoSuchFileException e) {
            throw new VerificationException(
                    "No public key found for alias: " + keyAlias, e);

        } catch (GeneralSecurityException e) {
            throw new VerificationException(
                    "The public key for alias '" + keyAlias
                    + "' is invalid or unsupported.", e);

        } catch (IOException e) {
            throw new VerificationException(
                    "Unable to read the public key for alias: "
                    + keyAlias, e);
        }
    }

    /**
     * Retrieves the stored signature associated with the selected
     * key alias while maintaining support for legacy signatures.
     */
    private byte[] retrieveStoredSignature(
            long documentId,
            Document document,
            String keyAlias) throws VerificationException {

        List<SignatureRecord> signatures =
                documentManagement.getSignatures(documentId);

        // maintain compatibility with legacy signed documents
        if (signatures.isEmpty()) {
            return document.getSignature()
                    .orElseThrow(() ->
                        new IllegalStateException(
                            "Document is not signed."));
        }
        // retrieve the signature belonging to the selected alias
        return signatures.stream()
                .filter(record -> record.keyAlias().equals(keyAlias))
                .findFirst()
                .map(SignatureRecord::signature)
                .orElseThrow(() ->
                    new VerificationException(
                        "No signature found for key alias: " + keyAlias));
    }
}