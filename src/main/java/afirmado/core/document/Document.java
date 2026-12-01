package afirmado.core.document;

import afirmado.events.AppEventType;
import afirmado.exceptions.document.EmptyDocumentException;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

public class Document {

    private final byte[] content;
    private final byte[] signature;
    private final LocalDateTime createdAt;

    // New unsigned document
    public Document(byte[] content) {
        this(content, null, LocalDateTime.now());
    }

    // Signed document or document loaded from database
    public Document(byte[] content, byte[] signature, LocalDateTime createdAt) {
        if (content == null || content.length == 0)
            throw new EmptyDocumentException();

        if (signature != null && signature.length == 0)
            throw new IllegalArgumentException("Signature cannot be empty");

        this.content = content.clone();
        this.signature = (signature == null) ? null : signature.clone();
        this.createdAt = Objects.requireNonNull(createdAt, "Creation time is required");
    }

    // Returns a new document with the given signature
    public Document withSignature(byte[] signature) {
        if (signature == null)
            throw new IllegalArgumentException("Signature is required");

        return new Document(content, signature, createdAt);
    }

    // Returns the document's current status
    public AppEventType getStatus() {
        return isSigned()
                ? AppEventType.DOCUMENT_SIGNED
                : AppEventType.DOCUMENT_IMPORTED;
    }

    public byte[] getContent() {
        return content.clone();
    }

    public Optional<byte[]> getSignature() {
        return Optional.ofNullable(signature).map(byte[]::clone);
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public boolean isSigned() {
        return signature != null;
    }
}