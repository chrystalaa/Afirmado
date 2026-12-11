package afirmado.core.verification;

import afirmado.core.document.Document;
import afirmado.events.AppEvent;
import afirmado.events.AppEventType;
import afirmado.events.EventPublisher;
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

import java.util.Objects;
import java.util.List;

/**
 * Coordinates document and signature retrieval, public-key lookup and algorithm
 * resolution for stored and external documents.
 *
 * Delegates cryptographic verification to VerificationService.
 */
public class VerificationWorkflowService {

    private final PublicKeyLoader publicKeyLoader;
    private final DocumentManagement documentManagement;
    private final VerificationService verificationService;
    private final EventPublisher eventPublisher;

    /**
     * Creates a verification workflow with the supplied services.
     *
     * @param documentManagement the service for stored documents and signatures
     * @param verificationService the cryptographic verification service
     * @param publicKeyLoader the loader for public keys by alias
     */
    public VerificationWorkflowService(
            DocumentManagement documentManagement,
            VerificationService verificationService,
            PublicKeyLoader publicKeyLoader) {
        this(documentManagement, verificationService, publicKeyLoader, new EventPublisher());
    }

    public VerificationWorkflowService(DocumentManagement documentManagement,
            VerificationService verificationService, PublicKeyLoader publicKeyLoader,
            EventPublisher eventPublisher) {
        this.eventPublisher = Objects.requireNonNull(eventPublisher);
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

    /**
     * Creates a verification workflow using the local keystore.
     *
     * @param documentManagement the service for stored documents and signatures
     * @param verificationService the cryptographic verification service
     */
    public VerificationWorkflowService(
            DocumentManagement documentManagement,
            VerificationService verificationService) {

        this(
            documentManagement,
            verificationService,
            new KeyManagementService()::getPublicKey
        );
    }

    @FunctionalInterface
    public interface PublicKeyLoader {
        /**
         * Loads a public key from its local alias.
         *
         * @param alias the key alias in the local keystore
         * @return the public key associated with the alias
         * @throws GeneralSecurityException if the key cannot be reconstructed
         * @throws IOException if the stored key cannot be read
         */
        PublicKey load(String alias)
                throws GeneralSecurityException, IOException;
    }

    /**
     * Verifies a stored document using the selected public key.
     *
     * @param documentId the stored document identifier
     * @param keyAlias the alias of the selected key
     * @return the generated verification report
     * @throws VerificationException if signature or public-key retrieval or algorithm resolution fails
     * @throws IllegalArgumentException if the alias is blank or the document is not found
     */
    public VerificationReport verifyDocument(
            long documentId,
            String keyAlias)
            throws VerificationException {

        // Validate key information
        if (keyAlias == null || keyAlias.isBlank()) {
            throw new IllegalArgumentException("Key alias is required.");
        }

        // Retrieve the stored document
        StoredDocument stored = documentManagement
                .getDocument(documentId)
                .orElseThrow(() ->
                    new IllegalArgumentException("Document not found."));
        
        Document document = stored.document();

        // Retrieve the signature associated with the selected key alias
        byte[] signature = retrieveStoredSignature(
                documentId, document, keyAlias);

        // Retrieve the original document content
        byte[] documentData = document.getContent();

        // Retrieve the corresponding public key
        PublicKey publicKey = retrievePublicKey(keyAlias);

        // Determine the signature algorithm from the public key
        String algorithm = resolveSignatureAlgorithm(publicKey);

        // Perform cryptographic verification
        // VerificationService publishes the resulting event
        return verificationService.verify(
                documentId,
                document.getOriginalName().orElse("Document #" + documentId),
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
     * @throws VerificationException if reading the files, loading the key or resolving the algorithm fails
     * @throws IllegalArgumentException if the key alias is blank
     */
    public VerificationReport verifyFile(
            Path documentPath,
            Path signaturePath,
            String keyAlias)
            throws VerificationException {

        // Validate required inputs
        Objects.requireNonNull(documentPath);
        Objects.requireNonNull(signaturePath);

        if (keyAlias == null || keyAlias.isBlank()) {
            throw new IllegalArgumentException("Key alias is required.");
        }

        // Retrieve document content and digital signature
        byte[] documentData = readFile(documentPath, "Document");
        byte[] signature = readFile(signaturePath, "Signature");
        eventPublisher.publish(new AppEvent(AppEventType.SIGNATURE_IMPORTED,
                "Signature imported", null, signaturePath.getFileName().toString(),
                "Detached signature read for verification"));

        // Retrieve the corresponding public key
        PublicKey publicKey = retrievePublicKey(keyAlias);

        // Determine the signature algorithm
        String algorithm = resolveSignatureAlgorithm(publicKey);

        // Perform cryptographic verification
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
     * Determines the appropriate registered signature strategy
     * using the shared signature service registry.
     */
    private String resolveSignatureAlgorithm(PublicKey publicKey) throws VerificationException {
        try {
            return verificationService.resolveSignatureAlgorithm(publicKey);
        } catch (IllegalArgumentException e) {
            throw new VerificationException (
                "Unsupported public key algorithm: " + publicKey.getAlgorithm());
        }
        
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
     * Checks whether a key algorithm can be used
     * in the verification workflow.
     *
     * @param keyAlgorithm the key algorithm name
     * @return true if the key algorithm is supported
     */
    public boolean isSupportedKeyAlgorithm(String keyAlgorithm) {
        return verificationService.isSupportedKeyAlgorithm(keyAlgorithm);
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

        // Maintain compatibility with legacy signed documents
        if (signatures.isEmpty()) {
            return document.getSignature()
                    .orElseThrow(() ->
                        new IllegalStateException(
                            "Document is not signed."));
        }
        // Retrieve the signature belonging to the selected alias
        return signatures.stream()
                .filter(record -> record.keyAlias().equals(keyAlias))
                .findFirst()
                .map(SignatureRecord::signature)
                .orElseThrow(() ->
                    new VerificationException(
                        "No signature found for key alias: " + keyAlias));
    }
}