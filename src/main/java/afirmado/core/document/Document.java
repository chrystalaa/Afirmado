package afirmado.core.document;

import afirmado.exceptions.document.EmptyDocumentException;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

/**
 * Represents document content, creation time and an optional legacy signature.
 *
 * Copies byte arrays to protect the stored content and signature from external
 * modification.
 */
public class Document {

    private final byte[] content;
    private final byte[] signature;
    private final LocalDateTime createdAt;
    private final String originalName;

    /**
     * Creates a new unsigned document.
     *
     * @param content the original document bytes
     * @throws EmptyDocumentException if the content is null or empty
     */
    public Document(byte[] content) {
        this(content, null, LocalDateTime.now());
    }

    /**
     * Creates a signed document or loads a document from the database.
     *
     * @param content the original document bytes
     * @param signature the legacy signature bytes, or null for an unsigned document
     * @param createdAt the document creation time
     * @throws EmptyDocumentException if the content is null or empty
     * @throws IllegalArgumentException if a supplied signature is empty
     * @throws NullPointerException if the creation time is null
     */
    public Document(
            byte[] content,
            byte[] signature,
            LocalDateTime createdAt) {
        this(content, signature, createdAt, null);
    }

    /**
     * Creates a document with its original filename, when known.
     */
    public Document(byte[] content, byte[] signature, LocalDateTime createdAt,
            String originalName) {

        if (content == null || content.length == 0) {
            throw new EmptyDocumentException();
        }

        if (signature != null && signature.length == 0) {
            throw new IllegalArgumentException("Signature cannot be empty");
        }

        this.originalName = originalName;
        this.content = content.clone();
        this.signature = (signature == null) ? null : signature.clone();

        this.createdAt = Objects.requireNonNull(
            createdAt,
            "Creation time is required"
        );
    }

    /**
     * Returns a new document with the given signature.
     *
     * @param signature the digital signature bytes
     * @return a new document retaining the original content and creation time
     * @throws IllegalArgumentException if the signature is null or empty
     */
    public Document withSignature(byte[] signature) {
        if (signature == null) {
            throw new IllegalArgumentException("Signature is required");
        }

        return new Document(content, signature, createdAt, originalName);
    }

    /**
     * Returns the document's current status.
     */
    public DocumentStatus getStatus() {
        return isSigned()
                ? DocumentStatus.READY_FOR_VERIFICATION
                : DocumentStatus.READY_FOR_SIGNING;
    }

    /**
     * Returns a copy of the document content.
     *
     * @return a defensive copy of the document bytes
     */
    public byte[] getContent() {
        return content.clone();
    }

    /**
     * Returns an optional copy of the signature.
     *
     * @return a defensive copy of the signature, or an empty optional if unsigned
     */
    public Optional<byte[]> getSignature() {
        return Optional.ofNullable(signature).map(byte[]::clone);
    }

    /**
     * Returns the document creation date and time.
     */
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    /** Returns the original filename, if it was recorded. */
    public Optional<String> getOriginalName() {
        return Optional.ofNullable(originalName);
    }

    /**
     * Checks whether the document has a signature.
     */
    public boolean isSigned() {
        return signature != null;
    }
}
