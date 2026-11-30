package afirmado.core.verification;

import afirmado.core.signing.HashingService;
import afirmado.core.signing.SignatureService;
import afirmado.core.signing.SignatureServiceSelector;

import afirmado.events.AppEvent;
import afirmado.events.AppEventType;
import afirmado.events.EventPublisher;

import java.security.PublicKey;
import java.security.GeneralSecurityException;
import java.security.NoSuchAlgorithmException;

import java.util.HexFormat;
import java.util.Locale;
import java.util.Objects;

/**
 * VerificationService: Coordinates digital signature
 * verification and generates verification reports.
 *
 * Reuses existing cryptographic services from the signing
 * module through the Strategy and Factory Method patterns.
 *
 * Uses the Builder pattern to construct verification reports
 * and the Observer pattern to notify registered listeners
 * of verification activities.
 */
public class VerificationService {

    private final EventPublisher eventPublisher;
    private final HashingService hashingService;
    private final SignatureServiceSelector signatureServiceSelector;

    /**
     * Initializes the verification service with
     * the shared application event publisher.
     *
     * @param eventPublisher the application event publisher
     */
    public VerificationService(EventPublisher eventPublisher) {
        this(
            eventPublisher,
            new HashingService(),
            new SignatureServiceSelector()
        );
    }

    /**
     * Initializes the verification service using
     * constructor dependency injection.
     *
     * @param eventPublisher the application event publisher
     * @param hashingService the shared hashing service
     * @param signatureServiceSelector the signature service selector
     */
    public VerificationService(
            EventPublisher eventPublisher,
            HashingService hashingService,
            SignatureServiceSelector signatureServiceSelector) {

        this.eventPublisher = Objects.requireNonNull(
                eventPublisher, "Event publisher is required.");

        this.hashingService = Objects.requireNonNull(
                hashingService, "Hashing service is required.");

        this.signatureServiceSelector = Objects.requireNonNull(
                signatureServiceSelector,
                "Signature service selector is required.");
    }

    /**
     * Verifies a document against its digital signature
     * using the corresponding public key.
     *
     * @param documentName the document's filename
     * @param documentData the document's binary content
     * @param signature the digital signature bytes
     * @param publicKey the public key used for verification
     * @param algorithm the signature algorithm
     * @param keyId the identifier of the public key
     * @return the generated verification report
     */
    public VerificationReport verify(
            String documentName,
            byte[] documentData,
            byte[] signature,
            PublicKey publicKey,
            String algorithm,
            String keyId) {

        // validate verification inputs
        validateInputs(
                documentName,
                documentData,
                signature,
                publicKey,
                algorithm,
                keyId);

        // calculate document hash using HashingService
        String documentHash = calculateHash(documentData);

        VerificationResult result;
        String description;

        try {
            // normalize algorithm for compatibility
            // with SignatureServiceSelector
            String normalizedAlgorithm =
                    normalizeAlgorithm(algorithm);

            // obtain the appropriate signature service
            SignatureService signatureService =
                    signatureServiceSelector.createService(
                            normalizedAlgorithm);

            // perform cryptographic verification
            boolean isValid = signatureService.verify(
                    documentData,
                    signature,
                    publicKey);

            if (isValid) {
                result = VerificationResult.VALID;
                description = "Digital signature is valid.";

            } else {
                result = VerificationResult.INVALID;
                description = "Digital signature does not match.";
            }

        } catch (GeneralSecurityException | IllegalArgumentException e) {

            result = VerificationResult.ERROR;
            description = "Verification failed: " + e.getMessage();
        }

        // construct verification report using Builder pattern
        VerificationReport report = new VerificationReport.Builder()
                .documentName(documentName)
                .documentHash(documentHash)
                .algorithm(algorithm)
                .keyId(keyId)
                .result(result)
                .description(description)
                .build();

        // publish verification event using Observer pattern
        publishVerificationEvent(report);

        return report;
    }

    /**
     * Validates the required verification inputs.
     *
     * @throws IllegalArgumentException if a required input
     *         is missing or invalid
     */
    private void validateInputs(
            String documentName,
            byte[] documentData,
            byte[] signature,
            PublicKey publicKey,
            String algorithm,
            String keyId) {

        if (documentName == null || documentName.isBlank()) {
            throw new IllegalArgumentException(
                    "Document name is required.");
        }

        if (documentData == null) {
            throw new IllegalArgumentException(
                    "Document data is required.");
        }

        if (signature == null || signature.length == 0) {
            throw new IllegalArgumentException(
                    "Digital signature is required.");
        }

        if (publicKey == null) {
            throw new IllegalArgumentException(
                    "Public key is required.");
        }

        if (algorithm == null || algorithm.isBlank()) {
            throw new IllegalArgumentException(
                    "Signature algorithm is required.");
        }

        if (keyId == null || keyId.isBlank()) {
            throw new IllegalArgumentException(
                    "Key ID is required.");
        }
    }

    /**
     * Calculates the document's SHA-256 hash using the
     * existing HashingService from the signing module.
     *
     * Converts the resulting byte array into a hexadecimal
     * string for inclusion in the verification report.
     *
     * @param documentData the document's binary content
     * @return the hexadecimal representation of the hash
     */
    private String calculateHash(byte[] documentData) {

        try {
            byte[] hash = hashingService.hash(documentData);

            return HexFormat.of().formatHex(hash);

        } catch (NoSuchAlgorithmException e) {

            throw new IllegalStateException(
                    "SHA-256 algorithm is unavailable.", e);
        }
    }

    /**
     * Normalizes algorithm names to match the naming
     * convention used by SignatureServiceSelector.
     *
     * @param algorithm the requested signature algorithm
     * @return the normalized algorithm name
     */
    private String normalizeAlgorithm(String algorithm) {

        return switch (algorithm.toUpperCase(Locale.ROOT)) {

            case "RSA", "SHA256WITHRSA" -> "RSA";

            case "ECDSA", "SHA256WITHECDSA" -> "ECDSA";

            default -> throw new IllegalArgumentException(
                    "Unsupported signature algorithm: " + algorithm);
        };
    }

    /**
     * Publishes an application event based on the
     * verification outcome.
     *
     * @param report the generated verification report
     */
    private void publishVerificationEvent(
            VerificationReport report) {

        AppEventType eventType;

        if (report.getResult() == VerificationResult.ERROR) {
            eventType = AppEventType.VERIFICATION_FAILED;
        } else {
            eventType = AppEventType.VERIFICATION_COMPLETED;
        }

        String description = "Verification of "
                + report.getDocumentName()
                + ": "
                + report.getResult();

        eventPublisher.publish(
                new AppEvent(eventType, description));
    }
}