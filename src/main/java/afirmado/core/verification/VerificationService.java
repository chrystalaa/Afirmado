package afirmado.core.verification;

import java.security.GeneralSecurityException;
import java.security.PublicKey;
import java.util.HexFormat;
import java.util.Objects;

import afirmado.core.signing.HashingService;
import afirmado.core.signing.SignatureService;
import afirmado.core.signing.SignatureServiceSelector;
import afirmado.persistence.repository.ReportRepository;
import afirmado.events.AppEvent;
import afirmado.events.AppEventType;
import afirmado.events.EventPublisher;

/**
 * Verifies digital signatures, builds verification reports and publishes verification
 * outcomes.
 *
 * Reuses the Strategy and Factory Method patterns for cryptographic operations, the
 * Builder pattern for reports, and the Observer pattern for events. Report persistence
 * is optional.
 */
public class VerificationService {

    private final EventPublisher eventPublisher;
    private final HashingService hashingService;
    private final SignatureServiceSelector signatureServiceSelector;
    private final ReportRepository reportRepository;

    /**
     * Initializes the verification service with
     * the shared application event publisher.
     *
     * @param eventPublisher the application event publisher
     */
    public VerificationService(EventPublisher eventPublisher) {
        this(eventPublisher,
            new HashingService(),
            new SignatureServiceSelector()
        );
    }

    /**
     * Initializes verification with report persistence and default cryptographic services.
     *
     * @param eventPublisher the application event publisher
     * @param reportRepository the report repository
     */
    public VerificationService(
            EventPublisher eventPublisher,
            ReportRepository reportRepository) {

        this(eventPublisher,
            new HashingService(),
            new SignatureServiceSelector(),
            Objects.requireNonNull(reportRepository));
    }

    /**
     * Initializes the verification service using
     * constructor dependency injection without report persistence.
     *
     * @param eventPublisher the application event publisher
     * @param hashingService the shared hashing service
     * @param signatureServiceSelector the signature service selector
     */
    public VerificationService(
            EventPublisher eventPublisher,
            HashingService hashingService,
            SignatureServiceSelector signatureServiceSelector) {

        this(
                eventPublisher,
                hashingService,
                signatureServiceSelector,
                null
        );
    }

    /**
     * Centralizes dependency initialization for all constructors
     * to avoid duplicating initialization logic.
     *
     * @param eventPublisher the application event publisher
     * @param hashingService the shared hashing service
     * @param signatureServiceSelector the signature service selector
     * @param reportRepository the optional report repository
     */
    public VerificationService(
            EventPublisher eventPublisher,
            HashingService hashingService,
            SignatureServiceSelector signatureServiceSelector,
            ReportRepository reportRepository) {

        this.eventPublisher = Objects.requireNonNull(eventPublisher, "Event publisher is required.");
        this.hashingService = Objects.requireNonNull(hashingService, "Hashing service is required.");
        this.signatureServiceSelector = Objects.requireNonNull(signatureServiceSelector, "Signature service selector is required.");
        this.reportRepository = reportRepository;
    }

    /**
     * Verifies a document without requiring a stored document ID.
     * Delegates to the overloaded verification method to avoid
     * duplicating cryptographic verification logic.
     *
     * @param documentName the document filename or display name
     * @param documentData the document bytes
     * @param signature the digital signature bytes
     * @param publicKey the verification public key
     * @param algorithm the signature algorithm name
     * @param keyId the public key identifier
     * @return the generated verification report
     * @throws IllegalArgumentException if required verification inputs are missing or invalid
     */
    public VerificationReport verify(
            String documentName,
            byte[] documentData,
            byte[] signature,
            PublicKey publicKey,
            String algorithm,
            String keyId) {
                

        return verify(
                null,
                documentName,
                documentData,
                signature,
                publicKey,
                algorithm,
                keyId);
        
    }
    
    /**
     * Verifies a document against its digital signature
     * using the corresponding public key.
     *
     * @param documentId the stored document identifier, if available
     * @param documentName the document's filename
     * @param documentData the document's binary content
     * @param signature the digital signature bytes
     * @param publicKey the public key used for verification
     * @param algorithm the signature algorithm
     * @param keyId the identifier of the public key
     * @return the generated verification report
     * @throws IllegalArgumentException if required verification inputs are missing or invalid
     */
    public VerificationReport verify(
            Long documentId,
            String documentName,
            byte[] documentData,
            byte[] signature,
            PublicKey publicKey,
            String algorithm,
            String keyId) {

        // Validate verification inputs
        validateInputs(
                documentName,
                documentData,
                signature,
                publicKey,
                algorithm,
                keyId);

        String documentHash = null;
        VerificationResult result;
        String description;

        try {
            // Calculate hash and convert to a readable representation
            byte[] hash = hashingService.hash(documentData);
            documentHash = HexFormat.of().formatHex(hash);

            // Obtain the appropriate signature service
            SignatureService signatureService = signatureServiceSelector.createService(algorithm);

            // Perform cryptographic verification
            boolean isValid = signatureService.verify(
                    documentData,
                    signature,
                    publicKey);

            if (isValid) {
                result = VerificationResult.VALID;
                description = "The signature is valid. "
                    + "Document integrity has been successfully verified.";

            } else {
                result = VerificationResult.INVALID;
                description = "The signature does not match. "
                    + "Check the document, signature, or selected public key.";
            }

        } catch (GeneralSecurityException | IllegalArgumentException e) {
            result = VerificationResult.ERROR;
            description = "Verification failed: " + e.getMessage();
        }

        // Build the report even if cryptographic verification fails.
        VerificationReport report = new VerificationReport.Builder()
                .documentName(documentName)
                .documentHash(documentHash)
                .algorithm(algorithm)
                .keyId(keyId)
                .result(result)
                .description(description)
                .build();

        // Persist the generated report when storage is configured
        if (reportRepository != null) {
            reportRepository.save(report);
            eventPublisher.publish(new AppEvent(AppEventType.REPORT_GENERATED,
                    "Report generated", documentId, report.getDocumentName(),
                    "Verification report stored"));
        }

        // Publish the outcome to registered observers.
        publishVerificationEvent(documentId, report);

        return report;
    }

    /**
     * Validates the required verification inputs.
     *
     * @param documentName the document filename or display name
     * @param documentData the document bytes
     * @param signature the digital signature bytes
     * @param publicKey the verification public key
     * @param algorithm the signature algorithm name
     * @param keyId the public key identifier
     * @throws IllegalArgumentException if a required input is missing or invalid
     */
    private void validateInputs(
            String documentName,
            byte[] documentData,
            byte[] signature,
            PublicKey publicKey,
            String algorithm,
            String keyId) {

        if (documentName == null || documentName.isBlank()) {
            throw new IllegalArgumentException("Document name is required.");
        }

        if (documentData == null) {
            throw new IllegalArgumentException("Document data is required.");
        }

        if (signature == null || signature.length == 0) {
            throw new IllegalArgumentException("Digital signature is required.");
        }

        if (publicKey == null) {
            throw new IllegalArgumentException("Public key is required.");
        }

        if (algorithm == null || algorithm.isBlank()) {
            throw new IllegalArgumentException("Signature algorithm is required.");
        }

        if (keyId == null || keyId.isBlank()) {
            throw new IllegalArgumentException("Key ID is required.");
        }
    }

    /**
     * Publishes an application event based on verification outcome.
     *
     * @param documentId the stored document identifier, if available
     * @param report the generated verification report
     */
    private void publishVerificationEvent(Long documentId, VerificationReport report) {
        AppEventType eventType;

        if (report.getResult() == VerificationResult.VALID) {
            eventType = AppEventType.VERIFICATION_COMPLETED;
        } else {
            eventType = AppEventType.VERIFICATION_FAILED;
        }

        String description = "Verification of "
                + report.getDocumentName()
                + ": "
                + report.getResult();

        eventPublisher.publish(new AppEvent(
                eventType, 
                description,
                documentId,
                report.getKeyId(),
                report.getResult().name()
            ));
    }

    /**
     * Resolves the registered signature algorithm
     * corresponding to the supplied public key.
     *
     * @param publicKey the verification public key
     * @return the registered signature algorithm for the public key
     */
    public String resolveSignatureAlgorithm(PublicKey publicKey) {
        return signatureServiceSelector.resolveSignatureAlgorithm(publicKey);
    }

    /**
     * Checks whether the key algorithm is supported
     * for signature verification.
     *
     * @param keyAlgorithm the key algorithm name
     * @return true if the key algorithm is supported
     */
    public boolean isSupportedKeyAlgorithm(String keyAlgorithm) {
        return signatureServiceSelector.isSupportedKeyAlgorithm(keyAlgorithm);
    }
}