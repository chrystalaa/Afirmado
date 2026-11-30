package afirmado.core.signature;

import java.time.LocalDateTime;

// Storage record of a digital signature; it only exists for signed documents.
// Holds the signature data only, never the document content.
public record SignatureRecord(long documentId, byte[] signature, String keyAlias, LocalDateTime signedAt) {

    // Runs on every construction: an "unsigned" record can't exist.
    public SignatureRecord {
        if (signature == null || signature.length == 0)
            throw new IllegalArgumentException("Signature is required");
        if (keyAlias == null || keyAlias.isBlank())
            throw new IllegalArgumentException("Key alias is required");
        if (signedAt == null)
            throw new IllegalArgumentException("Signing time is required");
        signature = signature.clone();          // keep our own copy
    }

    @Override
    public byte[] signature() {
        return signature.clone();               // never hand out the internal array
    }
}