package afirmado.core.verification;

import afirmado.events.AppEvent;
import afirmado.events.AppEventType;
import afirmado.events.EventPublisher;

import java.security.PublicKey;
import java.util.Objects;

/**
 * VerificationService: Coordinates digital signature
 * verification and generates verification reports.
 *
 * Uses the Observer design pattern through EventPublisher
 * to notify registered listeners of verification activities.
 */
public class VerificationService {

    private final EventPublisher eventPublisher;

    /**
     * Initializes the verification service with
     * the shared application event publisher.
     *
     * @param eventPublisher the application event publisher
     */
    public VerificationService(EventPublisher eventPublisher){
        this.eventPublisher = Objects.requireNonNull(
            eventPublisher, "Event publisher is required.");
    }

    /**
     * Verifies a document against its digital signature using the corresponding public key.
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

        // TODO: Validate verification inputs.

        // TODO: Calculate document hash using HashService.

        // TODO: Obtain the appropriate SignatureService.

        // TODO: Perform cryptographic verification.

        // TODO: Construct verification report.

        // TODO: Publish verification event.

        throw new UnsupportedOperationException(
                "Verification is not yet implemented.");
    }

    /**
     * Publishes an application event based on the verification outcome.
     *
     * @param report the generated verification report
     */
    private void publishVerificationEvent(VerificationReport report) {

        AppEventType eventType;

        if (report.getResult() == VerificationResult.ERROR) {
            eventType = AppEventType.VERIFICATION_FAILED;
        } else {
            eventType = AppEventType.VERIFICATION_COMPLETED;
        }

        String description = "Verification of " + report.getDocumentName() + ": " + report.getResult();
        
        eventPublisher.publish(new AppEvent(eventType, description));
    }
}
