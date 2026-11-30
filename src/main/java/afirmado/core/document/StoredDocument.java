package afirmado.core.document;

// record is a compact way to declare an immutable data holder
// pairs a document with an id
public record StoredDocument(long id, Document document) {}