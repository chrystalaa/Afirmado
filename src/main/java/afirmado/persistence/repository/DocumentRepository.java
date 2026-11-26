package afirmado.persistence.repository;

import afirmado.core.document.Document;
import java.util.List;
import java.util.Optional;

public interface DocumentRepository {
    void save(Document doc);
    Optional<Document> findById(String id);
    List<Document> findAll();
    boolean delete(String id);
}