
package afirmado.core.document;

import afirmado.exceptions.document.EmptyDocumentException;

import java.time.LocalDateTime;
import java.util.Objects;

public class Document {

    private final byte[] content;
    private final LocalDateTime createdAt;

    // creates an unsigned document with its original content
    public Document(byte[] content) {
        this(content, LocalDateTime.now());
    }

    // creates a document with its content and creation timestamp
    public Document(byte[] content, LocalDateTime createdAt) {
        if (content == null || content.length == 0) {
            throw new EmptyDocumentException();
        }

        this.content = content.clone();
        this.createdAt = Objects.requireNonNull(
            createdAt, "Creation time is required."
        );
    }

    // returns a copy of the original document content
    public byte[] getContent() {
        return content.clone();
    }

    // returns the document creation timestamp
    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
