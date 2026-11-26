// stil dependent if what content of document is
package afirmado.core.document;

import java.time.LocalDateTime;
import java.util.UUID;

public class Document {
    private final String id;
    private final String name;
    private final byte[] content;
    private final LocalDateTime createdAt;

    // New document: generates its own ID and timestamp
    public Document(String name, byte[] content) {
        this(UUID.randomUUID().toString(), name, content, LocalDateTime.now());
    }

    // Loaded from the database: keeps the stored ID and timestamp
    public Document(String id, String name, byte[] content, LocalDateTime createdAt) {
        this.id = id;
        this.name = name;
        this.content = content.clone();
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public String getName() { return name; }
    public byte[] getContent() { return content.clone(); }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
