
package afirmado.core.signing;

import java.security.GeneralSecurityException;
import java.security.PrivateKey;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.List;


import afirmado.core.document.Document;
import afirmado.core.document.DocumentManagement;
import afirmado.core.document.StoredDocument;
import afirmado.core.keymanagement.KeyPairFactory;
import afirmado.core.signing.SignatureServiceSelector.AlgorithmInfo;
import afirmado.core.signature.SignatureRecord;
import afirmado.events.AppEvent;
import afirmado.events.AppEventType;
import afirmado.events.EventPublisher;

/**
 * Coordinates signing of stored documents, records detached signatures, and publishes
 * signing outcomes.
 *
 * Delegates cryptographic operations to the registered SignatureService strategy.
 */
public class SigningWorkflowService {

    private final DocumentManagement documentManagement;
    private final HashingService hashingService;
    private final SignatureServiceSelector serviceSelector;
    private final EventPublisher eventPublisher;

    // initializes the required services
    /**
     * Creates a signing workflow with a dedicated event publisher.
     *
     * @param documentManagement the service for stored documents and signatures
     * @param hashingService the service for computing document hashes
     * @param serviceSelector the registered signature service selector
     */
    public SigningWorkflowService(
            DocumentManagement documentManagement,
            HashingService hashingService,
            SignatureServiceSelector serviceSelector) {
        this(documentManagement, hashingService, serviceSelector, new EventPublisher());
    }

    /**
     * Creates a signing workflow with the supplied services.
     *
     * @param documentManagement the service for stored documents and signatures
     * @param hashingService the service for computing document hashes
     * @param serviceSelector the registered signature service selector
     * @param eventPublisher the publisher for application events
     */
    public SigningWorkflowService(
            DocumentManagement documentManagement,
            HashingService hashingService,
            SignatureServiceSelector serviceSelector,
            EventPublisher eventPublisher) {

        this.eventPublisher = Objects.requireNonNull(eventPublisher);
        this.documentManagement = Objects.requireNonNull(
            documentManagement, "Document management is required."
        );

        this.hashingService = Objects.requireNonNull(
            hashingService, "Hashing service is required."
        );

        this.serviceSelector = Objects.requireNonNull(
            serviceSelector, "Signature service selector is required."
        );
    }

    /**
     * signs a stored document using the selected algorithm and key alias
     *
     * @param documentId the stored document identifier
     * @param keyAlias the alias of the signing or verification key
     * @param algorithm the signature algorithm name
     * @param privateKey the signing private key
     * @return the document ID, algorithm, digest and detached signature
     * @throws GeneralSecurityException if hashing or signature generation fails
     * @throws IllegalArgumentException if the document or algorithm is not found, required signing information is blank,
     *         or the alias has already signed identical content
     * @throws IllegalStateException if the alias has already signed the document
     */
    public SigningResult signDocument(
            long documentId,
            String keyAlias,
            String algorithm,
            PrivateKey privateKey
    ) throws GeneralSecurityException {
        SigningResult result;
        try {
            result = signAndStore(documentId, keyAlias, algorithm, privateKey);
        } catch (GeneralSecurityException | RuntimeException e) {
            publishSigningEvent(AppEventType.SIGNING_FAILED, documentId, keyAlias,
                    "Document signing failed.");
            throw e;
        }
        // Publish only after the signature has been stored successfully.
        publishSigningEvent(AppEventType.DOCUMENT_SIGNED, documentId, keyAlias,
                "Document signed and signature stored.");
        return result;
    }

    private SigningResult signAndStore(
            long documentId, String keyAlias, String algorithm, PrivateKey privateKey
    ) throws GeneralSecurityException {

        if (algorithm == null || algorithm.isBlank()) {
            throw new IllegalArgumentException("Algorithm is required.");
        }

        if (keyAlias == null || keyAlias.isBlank()) {
            throw new IllegalArgumentException("Key alias is required.");
        }

        Objects.requireNonNull(privateKey, "Private key is required.");

        // retrieve the original document
        StoredDocument stored = documentManagement.getDocument(documentId)
            .orElseThrow(() ->
                new IllegalArgumentException("Document not found.")
            );

        Document document = stored.document();

        // prevent the same alias from signing the same document twice
        if (documentManagement.hasAliasSigned(documentId, keyAlias)) {
            throw new IllegalStateException(
                "This key alias has already signed this document."
            );
        }

        // retrieve the original document content
        byte[] documentData = document.getContent();

        // calculate the document's SHA-256 hash
        byte[] documentHash = hashingService.hash(documentData);

        // select the appropriate signing service
        SignatureService signatureService =
            serviceSelector.createService(algorithm);

        // generate the digital signature
        byte[] signature = signatureService.sign(
            documentData, privateKey
        );

        // create a separate signature record
        SignatureRecord signatureRecord = new SignatureRecord(
            documentId,
            signature,
            keyAlias,
            algorithm,
            LocalDateTime.now()
        );

        // save the signature without modifying the original document
        documentManagement.addSignature(signatureRecord);

        // return the result of the signing operation
        return new SigningResult(
            documentId,
            algorithm.toUpperCase(),
            documentHash,
            signature
        );
    }

    /**
     * Signs a stored document by automatically resolving
     * the signature algorithm from the supplied private key.
     *
     * @param documentId the stored document identifier
     * @param keyAlias the alias of the signing or verification key
     * @param privateKey the signing private key
     * @return the document ID, algorithm, digest and detached signature
     * @throws GeneralSecurityException if hashing or signature generation fails
     * @throws IllegalArgumentException if the document or algorithm is not found, required signing information is blank,
     *         or the alias has already signed identical content
     * @throws IllegalStateException if the alias has already signed the document
     */
    public SigningResult signDocument(
            long documentId,
            String keyAlias,
            PrivateKey privateKey
    ) throws GeneralSecurityException {

        String algorithm;
        try {
            algorithm = serviceSelector.resolveSignatureAlgorithm(privateKey);
        } catch (RuntimeException e) {
            publishSigningEvent(AppEventType.SIGNING_FAILED, documentId, keyAlias,
                    "Signature algorithm could not be resolved.");
            throw e;
        }

        return signDocument(
                documentId,
                keyAlias,
                algorithm,
                privateKey
        );
    }

    /** Signs an in-memory document before atomically persisting its first signature. */
    public SigningResult signNewDocument(Document document, String keyAlias,
            PrivateKey privateKey) throws GeneralSecurityException {
        SigningResult result;
        try {
            Objects.requireNonNull(document, "Document is required.");
            if (keyAlias == null || keyAlias.isBlank()) {
                throw new IllegalArgumentException("Key alias is required.");
            }
            String algorithm = serviceSelector.resolveSignatureAlgorithm(privateKey);
            byte[] data = document.getContent();
            byte[] digest = hashingService.hash(data);
            byte[] signature = serviceSelector.createService(algorithm).sign(data, privateKey);
            long id = documentManagement.storeNewSignedDocument(document, signature,
                    keyAlias, algorithm, LocalDateTime.now());
            result = new SigningResult(id, algorithm.toUpperCase(java.util.Locale.ROOT),
                    digest, signature);
        } catch (GeneralSecurityException | RuntimeException e) {
            publishSigningEvent(AppEventType.SIGNING_FAILED, null, keyAlias,
                    "Document signing failed.");
            throw e;
        }
        publishSigningEvent(AppEventType.DOCUMENT_SIGNED, result.documentId(), keyAlias,
                "Document signed and signature stored.");
        return result;
    }

    private void publishSigningEvent(AppEventType type, Long documentId,
            String keyAlias, String description) {
        eventPublisher.publish(new AppEvent(type, description, documentId,
                keyAlias, description));
    }

    /**
     * Determines the key algorithm required for
     * the selected signature algorithm.
     *
     * @param signatureAlgorithm the signature algorithm name
     * @return the key algorithm required by the signature algorithm
     */
    public String resolveKeyAlgorithm(String signatureAlgorithm) {
        return serviceSelector.resolveKeyAlgorithm(signatureAlgorithm);
    }

    /**
     * Returns signature algorithms that support
     * new key pair generation.
     *
     * @return signature algorithms available for key generation
     */
    public List<String> getSupportedSignatureAlgorithms() {

        List<String> supportedKeys =
                KeyPairFactory.getSupportedAlgorithms();

        return serviceSelector.getSupportedSignatureAlgorithms()
                .stream()
                .filter(algorithm -> supportedKeys.contains(
                        serviceSelector.resolveKeyAlgorithm(algorithm)))
                .toList();
    }

    /**
     * Retrieves information about a signature algorithm.
     *
     * @param algorithm the signature algorithm name
     * @return the registered algorithm metadata
     */
    public AlgorithmInfo getAlgorithmInfo(String algorithm) {
        return serviceSelector.getAlgorithmInfo(algorithm);
    }
}
