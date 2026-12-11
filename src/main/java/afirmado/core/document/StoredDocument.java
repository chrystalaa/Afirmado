package afirmado.core.document;

/**
 * Associates a document with its persistent identifier.
 */
public record StoredDocument(long id, Document document) {}