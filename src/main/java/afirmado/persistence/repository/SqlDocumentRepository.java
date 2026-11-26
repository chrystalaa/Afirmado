package afirmado.persistence.repository;

import afirmado.core.document.Document;
import afirmado.exceptions.DocumentStorageException;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqlDocumentRepository implements DocumentRepository {
    private final String url;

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
                id         TEXT PRIMARY KEY,
                name       TEXT NOT NULL,
                content    BLOB NOT NULL,
                created_at TEXT NOT NULL
            )""";
        try (Connection conn = connect(); Statement st = conn.createStatement()) {
            st.execute(sql);
        } catch (SQLException e) {
            throw new DocumentStorageException("Could not create documents table", e);
        }
    }

    @Override
    public void save(Document doc) {
        String sql = "INSERT INTO documents (id, name, content, created_at) VALUES (?, ?, ?, ?)";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, doc.getId());
            ps.setString(2, doc.getName());
            ps.setBytes(3, doc.getContent());
            ps.setString(4, doc.getCreatedAt().toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw new DocumentStorageException("Could not save document", e);
        }
    }

    @Override
    public Optional<Document> findById(String id) {
        String sql = "SELECT * FROM documents WHERE id = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(fromRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new DocumentStorageException("Could not find document", e);
        }
    }

    @Override
    public List<Document> findAll() {
        List<Document> docs = new ArrayList<>();
        String sql = "SELECT * FROM documents ORDER BY created_at DESC";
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
    public boolean delete(String id) {
        String sql = "DELETE FROM documents WHERE id = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, id);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new DocumentStorageException("Could not delete document", e);
        }
    }

    private Document fromRow(ResultSet rs) throws SQLException {
        return new Document(
            rs.getString("id"),
            rs.getString("name"),
            rs.getBytes("content"),
            LocalDateTime.parse(rs.getString("created_at"))
        );
    }
}