package afirmado.core.verification;

import java.time.Instant;
import java.util.Objects;

/**
 * Represents the outcome, metadata and timestamp of a verification operation.
 *
 * Uses the Builder pattern to construct reports and validate required attributes.
 */
public final class VerificationReport {
    private final String documentName;
    private final String algorithm;
    private final String keyId;
    private final String documentHash;
    private final VerificationResult result;
    private final String description;
    private final Instant timestamp;

    private VerificationReport(Builder builder) {
        this.documentName = builder.documentName;
        this.algorithm = builder.algorithm;
        this.keyId = builder.keyId;
        this.documentHash = builder.documentHash;
        this.result = builder.result;
        this.description = builder.description;
        this.timestamp = builder.timestamp == null
                ? Instant.now()
                : builder.timestamp;
    }

    public String getDocumentName() {
        return documentName;
    }

    public String getAlgorithm() {
        return algorithm;
    }

    public String getKeyId() {
        return keyId;
    }

    public String getDocumentHash() {
        return documentHash;
    }

    public VerificationResult getResult() {
        return result;
    }

    public String getDescription() {
        return description;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    /**
     * Constructs a VerificationReport
     * through individual attribute assignments.
     */
    public static final class Builder {

        private String documentName;
        private String algorithm;
        private String keyId;
        private String documentHash;
        private VerificationResult result;
        private String description;
        private Instant timestamp;
    

        public Builder documentName(String documentName) {
            this.documentName = documentName;
            return this;
        }

        public Builder algorithm(String algorithm) {
            this.algorithm = algorithm;
            return this;
        }

        public Builder keyId(String keyId) {
            this.keyId = keyId;
            return this;
        }

        public Builder documentHash(String documentHash) {
            this.documentHash = documentHash;
            return this;
        }

        public Builder result(VerificationResult result) {
            this.result = result;
            return this;
        }

        public Builder description(String description) {
            this.description = description;
            return this;
        }

        public Builder timestamp(Instant timestamp) {
            this.timestamp = Objects.requireNonNull(timestamp);
            return this;
        }

        /**
         * Validates the required attributes and constructs
         * the verification report.
         *
         * @return the constructed VerificationReport
         * @throws IllegalArgumentException if required report text is missing
         * @throws NullPointerException if the verification result is missing
         */
        public VerificationReport build() {
            validateRequired(documentName, "Document name");

            Objects.requireNonNull(result, "Verification result is required.");

            // Completed verifications require cryptographic metadata
            if (result != VerificationResult.ERROR) {
                validateRequired(algorithm, "Signature algorithm");
                validateRequired(keyId, "Public key ID");
                validateRequired(documentHash, "Document hash");
            }

            return new VerificationReport(this);
        }

        private void validateRequired(String value, String fieldName) {
            if (value == null || value.isBlank()) {
                throw new IllegalArgumentException(fieldName + " is required.");
            }
        }
    }
}

    
