
package afirmado.core.document;

import afirmado.exceptions.document.EmptyDocumentException;

import java.time.LocalDateTime;
import java.util.Objects;
import java.util.Optional;

public class Document {

    private final byte[] content;
    private final byte[] signature;
    private final LocalDateTime createdAt;

    // Creates a new unsigned document.
    public Document(byte[] content) {
        this(content, null, LocalDateTime.now());
    }

    // Creates a signed document or loads a document from the database.
    public Document(
            byte[] content,
            byte[] signature,
            LocalDateTime createdAt) {

        if (content == null || content.length == 0) {
            throw new EmptyDocumentException();
        }

        if (signature != null && signature.length == 0) {
            throw new IllegalArgumentException(
                "Signature cannot be empty"
            );
        }

        this.content = content.clone();
        this.signature = (signature == null)
                ? null
                : signature.clone();

        this.createdAt = Objects.requireNonNull(
            createdAt,
            "Creation time is required"
        );
    }

    // Returns a new document with the given signature.
    public Document withSignature(byte[] signature) {

        if (signature == null) {
            throw new IllegalArgumentException(
                "Signature is required"
            );
        }

        return new Document(content, signature, createdAt);
    }

    // Returns the document's current status.
    public DocumentStatus getStatus() {

        return isSigned()
                ? DocumentStatus.READY_FOR_VERIFICATION
                : DocumentStatus.READY_FOR_SIGNING;
    }

    // Returns a copy of the document content.
    public byte[] getContent() {
        return content.clone();
    }

    // Returns an optional copy of the signature.
    public Optional<byte[]> getSignature() {
        return Optional.ofNullable(signature)
                .map(byte[]::clone);
    }

    // Returns the document creation date and time.
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    // Checks whether the document has a signature.
    public boolean isSigned() {
        return signature != null;
    }
}
