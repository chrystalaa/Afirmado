package afirmado.persistence.repository;

import afirmado.core.document.Document;
import afirmado.core.document.DocumentStatus;
import afirmado.core.document.StoredDocument;
import afirmado.exceptions.document.DocumentStorageException;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class SqlDocumentRepository implements DocumentRepository {
    // Both SELECTs return the same columns, so fromRow() works for either table.
    private static final String SELECT_UNSIGNED =
        "SELECT id, content, NULL AS signature, created_at FROM unsigned_documents";
    private static final String SELECT_SIGNED =
        "SELECT id, content, signature, created_at FROM signed_documents";

    private final String url;

    // to use the SQLite driver on the given database file
    public SqlDocumentRepository(String dbPath) {
        this.url = "jdbc:sqlite:" + dbPath;
        createTables();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }

    private void createTables() {
        try (Connection conn = connect(); Statement st = conn.createStatement()) {
            st.execute("""
                CREATE TABLE IF NOT EXISTS document_ids (
                    id INTEGER PRIMARY KEY AUTOINCREMENT
                )""");
            st.execute("""
                CREATE TABLE IF NOT EXISTS unsigned_documents (
                    id         INTEGER PRIMARY KEY,
                    content    BLOB NOT NULL,
                    created_at TEXT NOT NULL
                )""");
            st.execute("""
                CREATE TABLE IF NOT EXISTS signed_documents (
                    id         INTEGER PRIMARY KEY,
                    content    BLOB NOT NULL,
                    signature  BLOB NOT NULL,
                    created_at TEXT NOT NULL
                )""");
        } catch (SQLException e) {
            throw new DocumentStorageException("Could not create document tables", e);
        }
    }

    // ---------- transactions ----------

    @FunctionalInterface
    private interface DbWork<T> {
        T run(Connection conn) throws SQLException;
    }

    // Runs the work as one unit: everything is saved, or nothing is.
    private <T> T inTransaction(DbWork<T> work) throws SQLException {
        try (Connection conn = connect()) {
            conn.setAutoCommit(false);
            try {
                T result = work.run(conn);
                conn.commit();
                return result;
            } catch (SQLException | RuntimeException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    // ---------- save ----------

    @Override
    public long save(Document document) {
        try {
            return inTransaction(conn -> {
                long id = nextId(conn);
                if (document.isSigned()) insertSigned(conn, id, document);
                else insertUnsigned(conn, id, document);
                return id;
            });
        } catch (SQLException e) {
            throw storageError("Could not save document", e);
        }
    }

    // One shared id counter, so an id never exists in both tables.
    private long nextId(Connection conn) throws SQLException {
        try (Statement st = conn.createStatement()) {
            st.executeUpdate("INSERT INTO document_ids DEFAULT VALUES", Statement.RETURN_GENERATED_KEYS);
            try (ResultSet keys = st.getGeneratedKeys()) {
                if (keys.next()) return keys.getLong(1);
                throw new DocumentStorageException("Document saved but no ID was returned");
            }
        }
    }

    private void insertUnsigned(Connection conn, long id, Document document) throws SQLException {
        String sql = "INSERT INTO unsigned_documents (id, content, created_at) VALUES (?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.setBytes(2, document.getContent());
            ps.setString(3, document.getCreatedAt().toString());
            ps.executeUpdate();
        }
    }

    private void insertSigned(Connection conn, long id, Document document) throws SQLException {
        String sql = "INSERT INTO signed_documents (id, content, signature, created_at) VALUES (?, ?, ?, ?)";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, id);
            ps.setBytes(2, document.getContent());
            ps.setBytes(3, signatureOf(document));
            ps.setString(4, document.getCreatedAt().toString());
            ps.executeUpdate();
        }
    }

    // ---------- update (unsigned -> signed) ----------

    @Override
    public boolean update(long id, Document document) {
        try {
            return inTransaction(conn ->
                moveToSigned(conn, id, document) || replaceSignature(conn, id, document));
        } catch (SQLException e) {
            throw storageError("Could not update document", e);
        }
    }

    // Copies the stored row into signed_documents with the new signature, then removes the unsigned row.
    // Content and created_at come from the stored row, so only the signature is new.
    private boolean moveToSigned(Connection conn, long id, Document document) throws SQLException {
        String insert = """
            INSERT INTO signed_documents (id, content, signature, created_at)
            SELECT id, content, ?, created_at FROM unsigned_documents WHERE id = ?""";
        try (PreparedStatement ps = conn.prepareStatement(insert)) {
            ps.setBytes(1, signatureOf(document));
            ps.setLong(2, id);
            if (ps.executeUpdate() == 0) return false;      // not in the unsigned table
        }
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM unsigned_documents WHERE id = ?")) {
            ps.setLong(1, id);
            ps.executeUpdate();
        }
        return true;
    }

    // The document was already signed: just replace its signature.
    private boolean replaceSignature(Connection conn, long id, Document document) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE signed_documents SET signature = ? WHERE id = ?")) {
            ps.setBytes(1, signatureOf(document));
            ps.setLong(2, id);
            return ps.executeUpdate() > 0;
        }
    }

    // ---------- reads ----------

    @Override
    public Optional<StoredDocument> findById(long id) {
        String sql = SELECT_UNSIGNED + " WHERE id = ? UNION ALL " + SELECT_SIGNED + " WHERE id = ?";
        List<StoredDocument> found = query(sql, "Could not find document", id, id);
        return found.isEmpty() ? Optional.empty() : Optional.of(found.get(0));
    }

    @Override
    public List<StoredDocument> findAll() {
        String sql = SELECT_UNSIGNED + " UNION ALL " + SELECT_SIGNED + " ORDER BY id DESC";   // newest first
        return query(sql, "Could not list documents");
    }

    @Override
    public List<StoredDocument> findByStatus(DocumentStatus status) {
        String select = (status == DocumentStatus.READY_FOR_SIGNING) ? SELECT_UNSIGNED : SELECT_SIGNED;
        return query(select + " ORDER BY id DESC", "Could not list documents");
    }

    private List<StoredDocument> query(String sql, String errorMessage, long... params) {
        List<StoredDocument> docs = new ArrayList<>();
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            for (int i = 0; i < params.length; i++) {
                ps.setLong(i + 1, params[i]);
            }
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    docs.add(fromRow(rs));
                }
            }
            return docs;
        } catch (SQLException e) {
            throw new DocumentStorageException(errorMessage, e);
        }
    }

    // ---------- delete ----------

    @Override
    public boolean delete(long id) {
        try (Connection conn = connect()) {
            // single | on purpose: always try both tables
            return deleteFrom(conn, "unsigned_documents", id) | deleteFrom(conn, "signed_documents", id);
        } catch (SQLException e) {
            throw new DocumentStorageException("Could not delete document", e);
        }
    }

    // table is always one of our own two constants, never user input
    private boolean deleteFrom(Connection conn, String table, long id) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM " + table + " WHERE id = ?")) {
            ps.setLong(1, id);
            return ps.executeUpdate() > 0;
        }
    }

    // ---------- helpers ----------

    private byte[] signatureOf(Document document) {
        return document.getSignature()
            .orElseThrow(() -> new IllegalArgumentException("Document is not signed"));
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
            rs.getBytes("signature"),            // null for rows from unsigned_documents
            LocalDateTime.parse(rs.getString("created_at"))
        );
        return new StoredDocument(rs.getLong("id"), document);
    }
}