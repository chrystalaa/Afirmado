package afirmado.core.document;

import afirmado.persistence.repository.DocumentRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;

public class DocumentManagement {
    private final DocumentRepository repository;

    public DocumentManagement(DocumentRepository repository) {
        this.repository = repository;
    }

    public Document addDocument(String name, byte[] content) {
        if (name == null || name.isBlank())
            throw new IllegalArgumentException("Document name is required");
        if (content == null || content.length == 0)
            throw new IllegalArgumentException("Document is empty");

        Document doc = new Document(name, content);
        repository.save(doc);
        return doc;
    }

    public Document importFile(Path path) throws IOException {
        byte[] content = Files.readAllBytes(path);
        return addDocument(path.getFileName().toString(), content);
    }

    public Optional<Document> getDocument(String id) { return repository.findById(id); }
    public List<Document> listDocuments()            { return repository.findAll(); }
    public boolean removeDocument(String id)         { return repository.delete(id); }
}