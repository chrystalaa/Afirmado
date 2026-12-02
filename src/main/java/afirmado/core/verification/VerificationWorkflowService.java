package afirmado.core.verification;

import afirmado.core.document.Document;
import afirmado.core.document.DocumentManagement;
import afirmado.core.document.StoredDocument;

import afirmado.core.keymanagement.KeyManagementService;

import afirmado.core.signature.ActivityManagement;
import afirmado.core.signature.ActivityType;
import afirmado.core.signature.ActivityStatus;

import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.PublicKey;

import java.util.Locale;
import java.util.Objects;

/**
 * VerificationWorkflowService: Coordinates document retrieval,
 * public key retrieval, cryptographic verification,
 * and verification activity recording.
 */
public class VerificationWorkflowService {

    private final DocumentManagement documentManagement;
    private final VerificationService verificationService;
    private final ActivityManagement activityManagement;

    public VerificationWorkflowService(
            DocumentManagement documentManagement,
            VerificationService verificationService,
            ActivityManagement activityManagement) {

        this.documentManagement = Objects.requireNonNull(
                documentManagement,
                "Document management is required.");

        this.verificationService = Objects.requireNonNull(
                verificationService,
                "Verification service is required.");

        this.activityManagement = Objects.requireNonNull(
                activityManagement,
                "Activity management is required.");
    }

    /**
     * Verifies a stored document using the selected public key.
     *
     * @param documentId the stored document identifier
     * @param keyAlias the alias of the selected key
     * @param algorithm the selected signature algorithm
     * @return the generated verification report
     */
    public VerificationReport verifyDocument(
            long documentId,
            String keyAlias,
            String algorithm)
            throws GeneralSecurityException, IOException {

        // validate key information
        if (keyAlias == null || keyAlias.isBlank()) {
            throw new IllegalArgumentException("Key alias is required.");
        }
        if (algorithm == null || algorithm.isBlank()) {
            throw new IllegalArgumentException("Algorithm is required.");
        }

        // retrieve the stored document
        StoredDocument stored = documentManagement
                .getDocument(documentId)
                .orElseThrow(() ->
                    new IllegalArgumentException("Document not found."));
        Document document = stored.document();

        // retrieve the existing digital signature
        byte[] signature = document.getSignature()
                .orElseThrow(() -> new IllegalStateException("Document is not signed."));

        // retrieve the original document content
        byte[] documentData = document.getContent();

        // determine the key algorithm
        String keyAlgorithm = switch (algorithm.toUpperCase(Locale.ROOT)) {
            case "RSA" -> "RSA";
            case "ECDSA" -> "EC";
            default -> throw new IllegalArgumentException("Unsupported algorithm: " + algorithm);
        };

        // retrieve the corresponding public key
        PublicKey publicKey = KeyManagementService.getPublicKey(keyAlias, keyAlgorithm);

        // perform cryptographic verification
        VerificationReport report = verificationService.verify(
                "Document #" + documentId,
                documentData,
                signature,
                publicKey,
                algorithm.toUpperCase(Locale.ROOT),
                keyAlias
        );

        // determine the activity status
        ActivityStatus status =
                report.getResult() == VerificationResult.VALID
                        ? ActivityStatus.SUCCESS
                        : ActivityStatus.FAILURE;

        // record verification history
        activityManagement.recordActivity(
                documentId,
                ActivityType.VERIFICATION,
                status
        );

        return report;
    }
}