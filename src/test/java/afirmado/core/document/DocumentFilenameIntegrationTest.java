package afirmado.core.document;

import afirmado.persistence.repository.SqlDocumentRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.DriverManager;
import java.time.LocalDateTime;
import static org.junit.jupiter.api.Assertions.*;

/** Tests filename persistence and migration of records created without filenames. */
class DocumentFilenameIntegrationTest {
    @TempDir Path tempDir;

    @Test
    void preservesImportedFilenameAfterReopeningDatabase() throws Exception {
        String db = tempDir.resolve("documents.db").toString();
        Path file = Files.writeString(tempDir.resolve("approval.txt"), "Approved");
        DocumentManagement management = new DocumentManagement(new SqlDocumentRepository(db));
        long id = management.importFile(file).id();
        Document saved = new SqlDocumentRepository(db).findById(id).orElseThrow().document();
        assertEquals("approval.txt", saved.getOriginalName().orElseThrow());
        assertArrayEquals(Files.readAllBytes(file), saved.getContent());
    }

    @Test
    void preservesExistingUnnamedDocumentsDuringMigration() throws Exception {
        String db = tempDir.resolve("old.db").toString();
        try (var conn = DriverManager.getConnection("jdbc:sqlite:" + db);
             var st = conn.createStatement()) {
            st.execute("CREATE TABLE documents (id INTEGER PRIMARY KEY, content BLOB NOT NULL, created_at TEXT NOT NULL)");
            try (var insert = conn.prepareStatement("INSERT INTO documents VALUES (?, ?, ?)")) {
                insert.setLong(1, 100);
                insert.setBytes(2, new byte[]{1, 2, 3});
                insert.setString(3, LocalDateTime.now().toString());
                insert.executeUpdate();
            }
        }
        Document saved = new SqlDocumentRepository(db).findById(100).orElseThrow().document();
        assertTrue(saved.getOriginalName().isEmpty());
        assertArrayEquals(new byte[]{1, 2, 3}, saved.getContent());
    }
}
