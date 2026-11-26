package afirmado.persistence.repository;

import afirmado.core.document.Document;
import afirmado.core.document.StoredDocument;
import afirmado.exceptions.document.DocumentStorageException;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqlDocumentRepository implements DocumentRepository {
    private final String url;
    // to use the SQLite driver on the file documents.db
    public SqlDocumentRepository(String dbPath) {
        this.url = "jdbc:sqlite:" + dbPath;
        createTable();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }

    private void createTable() {
        String sql = """
            CREATE TABLE IF NOT EXISTS documents (
                id         INTEGER PRIMARY KEY AUTOINCREMENT,
                content    BLOB NOT NULL,
                signature  BLOB,
                created_at TEXT NOT NULL
            )""";
        try (Connection conn = connect(); Statement st = conn.createStatement()) {
            st.execute(sql);
        } catch (SQLException e) {
            throw new DocumentStorageException("Could not create documents table", e);
        }
    }

    @Override
    public long save(Document document) {
        String sql = "INSERT INTO documents (content, signature, created_at) VALUES (?, ?, ?)";
        try (Connection conn = connect();
            PreparedStatement ps = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            ps.setBytes(1, document.getContent());
            setSignature(ps, 2, document);
            ps.setString(3, document.getCreatedAt().toString());
            ps.executeUpdate();

            try (ResultSet keys = ps.getGeneratedKeys()) {
                if (keys.next()) return keys.getLong(1);
                throw new DocumentStorageException("Document saved but no ID was returned");
            }
        } catch (SQLException e) {
            throw storageError("Could not save document", e);
        }
    }

    // Only the signature changes after a document is first saved.
    @Override
    public boolean update(long id, Document document) {
        String sql = "UPDATE documents SET signature = ? WHERE id = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            setSignature(ps, 1, document);
            ps.setLong(2, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw storageError("Could not update document", e);
        }
    }

    @Override
    public Optional<StoredDocument> findById(long id) {
        String sql = "SELECT * FROM documents WHERE id = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(fromRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DocumentStorageException("Could not find document", e);
        }
    }

    @Override
    public List<StoredDocument> findAll() {
        List<StoredDocument> docs = new ArrayList<>();
        String sql = "SELECT * FROM documents ORDER BY id DESC";   // newest first
        try (Connection conn = connect();
            Statement st = conn.createStatement();
            ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                docs.add(fromRow(rs));
            }
            return docs;
        } catch (SQLException e) {
            throw new DocumentStorageException("Could not list documents", e);
        }
    }

    @Override
    public boolean delete(long id) {
        String sql = "DELETE FROM documents WHERE id = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DocumentStorageException("Could not delete document", e);
        }
    }

    // Stores the signature, or SQL NULL when the document is unsigned.
    private void setSignature(PreparedStatement ps, int index, Document document) throws SQLException {
        byte[] signature = document.getSignature().orElse(null);
        if (signature == null) {
            ps.setNull(index, Types.BLOB);
        } else {
            ps.setBytes(index, signature);
        }
    }

    // Turns a full database into a clear message; everything else keeps the given message.
    private DocumentStorageException storageError(String message, SQLException e) {
        // SQLite result code 13 = SQLITE_FULL (database or disk is full)
        if ((e.getErrorCode() & 0xFF) == 13)
            return new DocumentStorageException("No storage left in the database", e);
        return new DocumentStorageException(message, e);
    }

    private StoredDocument fromRow(ResultSet rs) throws SQLException {
        Document document = new Document(
            rs.getBytes("content"),
            rs.getBytes("signature"),            // null when the column is NULL
            LocalDateTime.parse(rs.getString("created_at"))
        );
        return new StoredDocument(rs.getLong("id"), document);
    }
}