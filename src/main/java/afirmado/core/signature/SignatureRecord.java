
package afirmado.core.signature;

import java.time.LocalDateTime;

/**
 * stores one signature belonging to a document
 */
public record SignatureRecord(
    long documentId,
    byte[] signature,
    String keyAlias,
    String algorithm,
    LocalDateTime signedAt
) {

    // validates the signature record
    public SignatureRecord {
        if (documentId <= 0)
            throw new IllegalArgumentException("Document ID must be positive");
        if (signature == null || signature.length == 0)
            throw new IllegalArgumentException("Signature is required");
        if (keyAlias == null || keyAlias.isBlank())
            throw new IllegalArgumentException("Key alias is required");
        if (algorithm == null || algorithm.isBlank())
            throw new IllegalArgumentException("Algorithm is required");
        if (signedAt == null)
            throw new IllegalArgumentException("Signing time is required");

        signature = signature.clone();
        algorithm = algorithm.toUpperCase();
    }

    // returns a copy of the signature
    @Override
    public byte[] signature() {
        return signature.clone();
    }
}
