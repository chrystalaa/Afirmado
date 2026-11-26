// Checks a document and reports whether it is ready for signing or for verification.
// It does not sign or verify anything itself.
package afirmado.core.document;

import afirmado.exceptions.document.EmptyDocumentException;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

public class Document {
    private final byte[] content;
    private final byte[] signature;          // null while the document is unsigned
    private final LocalDateTime createdAt;

    // New document: unsigned, timestamped now
    public Document(byte[] content) {
        this(content, null, LocalDateTime.now());
    }

    // Signed document, or one loaded from the database
    public Document(byte[] content, byte[] signature, LocalDateTime createdAt) {
        if (content == null || content.length == 0)
            throw new EmptyDocumentException();
        if (signature != null && signature.length == 0)   // empty is different from no signature at all
            throw new IllegalArgumentException("Signature cannot be empty");

        this.content = content.clone();
        this.signature = (signature == null) ? null : signature.clone();
        this.createdAt = Objects.requireNonNull(createdAt, "Creation time is required");
    }

    // Returns a NEW document carrying the given signature; the original stays unchanged
    public Document withSignature(byte[] signature) {
        if (signature == null)
            throw new IllegalArgumentException("Signature is required");
        return new Document(content, signature, createdAt);
    }

    // Signed -> ready for verification, unsigned -> ready for signing
    public DocumentStatus getStatus() {
        return isSigned() ? DocumentStatus.READY_FOR_VERIFICATION: DocumentStatus.READY_FOR_SIGNING;
    }

    public byte[] getContent() { return content.clone(); }

    public Optional<byte[]> getSignature() {
        return Optional.ofNullable(signature).map(byte[]::clone);
    }

    public boolean isSigned() { return signature != null; }

    public LocalDateTime getCreatedAt() { return createdAt; }
}