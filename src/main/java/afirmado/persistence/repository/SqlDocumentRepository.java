
package afirmado.persistence.repository;

import afirmado.core.document.Document;
import afirmado.core.document.DocumentStatus;
import afirmado.core.document.StoredDocument;
import afirmado.core.signature.SignatureRecord;
import afirmado.exceptions.document.DocumentStorageException;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Implements document persistence in SQLite, including transactions, schema migration
 * and legacy signature handling.
 */
public class SqlDocumentRepository implements DocumentRepository {

    private final String url;

    /**
     * Connects to the given sqlite database.
     *
     * @param dbPath the path to the SQLite database
     */
    public SqlDocumentRepository(String dbPath) {
        this.url = "jdbc:sqlite:" + dbPath;
        createTables();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }

    // ---------- transactions ----------

    @FunctionalInterface
    private interface DbWork<T> {
        T run(Connection conn) throws SQLException;
    }

    /**
     * Runs database operations as one transaction.
     */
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

    // ---------- table creation and migration ----------

    private void createTables() {
        try {
            inTransaction(conn -> {
                try (Statement st = conn.createStatement()) {

                    st.execute("""
                        CREATE TABLE IF NOT EXISTS document_ids (
                            id INTEGER PRIMARY KEY AUTOINCREMENT
                        )
                    """);

                    st.execute("""
                        CREATE TABLE IF NOT EXISTS documents (
                            id INTEGER PRIMARY KEY,
                            content BLOB NOT NULL,
                            created_at TEXT NOT NULL
                        )
                    """);

                    st.execute("""
                        CREATE TABLE IF NOT EXISTS legacy_signatures (
                            document_id INTEGER PRIMARY KEY,
                            signature BLOB NOT NULL,
                            signed_at TEXT NOT NULL
                        )
                    """);

                    st.execute("""
                        CREATE TABLE IF NOT EXISTS schema_migrations (
                            version INTEGER PRIMARY KEY
                        )
                    """);
                }

                migrateOldDocuments(conn);
                ensureOriginalNameColumn(conn);
                return null;
            });

        } catch (SQLException e) {
            throw new DocumentStorageException(
                "Could not create or migrate document tables", e
            );
        }
    }

    /**
     * Checks whether the old database table exists.
     */
    private boolean tableExists(Connection conn, String table)
            throws SQLException {

        String sql = """
            SELECT COUNT(*)
            FROM sqlite_master
            WHERE type = 'table' AND name = ?
        """;

        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setString(1, table);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() && rs.getInt(1) > 0;
            }
        }
    }

    /**
     * Copies old documents and signatures without deleting the original tables.
     */
    private void migrateOldDocuments(Connection conn) throws SQLException {

        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(
                 "SELECT COUNT(*) FROM schema_migrations WHERE version = 1"
             )) {

            if (rs.next() && rs.getInt(1) > 0) {
                return;
            }
        }

        if (tableExists(conn, "unsigned_documents")) {
            try (Statement st = conn.createStatement()) {
                st.executeUpdate("""
                    INSERT OR IGNORE INTO documents (id, content, created_at)
                    SELECT id, content, created_at
                    FROM unsigned_documents
                """);
            }
        }

        if (tableExists(conn, "signed_documents")) {
            try (Statement st = conn.createStatement()) {
                st.executeUpdate("""
                    INSERT OR IGNORE INTO documents (id, content, created_at)
                    SELECT id, content, created_at
                    FROM signed_documents
                """);

                st.executeUpdate("""
                    INSERT OR IGNORE INTO legacy_signatures
                        (document_id, signature, signed_at)
                    SELECT id, signature, created_at
                    FROM signed_documents
                """);
            }
        }

        try (Statement st = conn.createStatement()) {
            st.executeUpdate(
                "INSERT INTO schema_migrations (version) VALUES (1)"
            );
        }
    }

    /** Adds filename metadata without deleting existing records. */
    private void ensureOriginalNameColumn(Connection conn) throws SQLException {
        boolean present = false;
        try (Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery("PRAGMA table_info(documents)")) {
            while (rs.next()) {
                if ("original_name".equals(rs.getString("name"))) {
                    present = true;
                    break;
                }
            }
        }
        if (!present) {
            try (Statement st = conn.createStatement()) {
                st.executeUpdate("ALTER TABLE documents ADD COLUMN original_name TEXT");
            }
        }
    }

    @Override
    public long saveWithSignature(Document document, byte[] signature,
            String keyAlias, String algorithm, LocalDateTime signedAt) {
        try {
            return inTransaction(conn -> {
                // Check duplicates before writing either record.
                try (PreparedStatement ps = conn.prepareStatement("""
                        SELECT 1 FROM documents d JOIN signatures s ON d.id = s.document_id
                        WHERE d.content = ? AND s.key_alias = ? LIMIT 1
                        """)) {
                    ps.setBytes(1, document.getContent());
                    ps.setString(2, keyAlias);
                    try (ResultSet rs = ps.executeQuery()) {
                        if (rs.next()) {
                            throw new IllegalArgumentException(
                                    "This key alias has already signed this document");
                        }
                    }
                }
                long id = nextId(conn);
                SignatureRecord record = new SignatureRecord(id, signature, keyAlias,
                        algorithm, signedAt);
                try (PreparedStatement ps = conn.prepareStatement("""
                        INSERT INTO documents (id, content, created_at, original_name)
                        VALUES (?, ?, ?, ?)
                        """)) {
                    ps.setLong(1, id);
                    ps.setBytes(2, document.getContent());
                    ps.setString(3, document.getCreatedAt().toString());
                    ps.setString(4, document.getOriginalName().orElse(null));
                    ps.executeUpdate();
                }
                try (PreparedStatement ps = conn.prepareStatement("""
                        INSERT INTO signatures (document_id, key_alias, algorithm, signature, signed_at)
                        VALUES (?, ?, ?, ?, ?)
                        """)) {
                    ps.setLong(1, id);
                    ps.setString(2, record.keyAlias());
                    ps.setString(3, record.algorithm());
                    ps.setBytes(4, record.signature());
                    ps.setString(5, record.signedAt().toString());
                    ps.executeUpdate();
                }
                return id;
            });
        } catch (SQLException e) {
            throw storageError("Could not store signed document", e);
        }
    }

    // ---------- save ----------

    @Override
    public long save(Document document) {
        if (document == null) {
            throw new IllegalArgumentException("Document is required");
        }

        try {
            return inTransaction(conn -> {
                long id = nextId(conn);

                String sql = """
                    INSERT INTO documents (id, content, created_at, original_name)
                    VALUES (?, ?, ?, ?)
                """;

                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setLong(1, id);
                    ps.setBytes(2, document.getContent());
                    ps.setString(3, document.getCreatedAt().toString());
                    ps.setString(4, document.getOriginalName().orElse(null));
                    ps.executeUpdate();
                }

                if (document.isSigned()) {
                    String signatureSql = """
                        INSERT INTO legacy_signatures
                            (document_id, signature, signed_at)
                        VALUES (?, ?, ?)
                    """;

                    try (PreparedStatement ps = conn.prepareStatement(signatureSql)) {
                        ps.setLong(1, id);
                        ps.setBytes(2, document.getSignature().orElseThrow());
                        ps.setString(3, document.getCreatedAt().toString());
                        ps.executeUpdate();
                    }
                }

                return id;
            });

        } catch (SQLException e) {
            throw storageError("Could not save document", e);
        }
    }
    @Override
    public boolean update(long id, Document document) {
        if (document == null) {
            throw new IllegalArgumentException("Document is required");
        }

        try {
            return inTransaction(conn -> {
                String sql = """
                    UPDATE documents
                    SET content = ?, created_at = ?, original_name = COALESCE(?, original_name)
                    WHERE id = ?
                """;

                int updated;

                try (PreparedStatement ps = conn.prepareStatement(sql)) {
                    ps.setBytes(1, document.getContent());
                    ps.setString(2, document.getCreatedAt().toString());
                    ps.setString(3, document.getOriginalName().orElse(null));
                    ps.setLong(4, id);
                    updated = ps.executeUpdate();
                }

                if (updated == 0) {
                    return false;
                }

                if (document.isSigned()) {
                    String signatureSql = """
                        INSERT INTO legacy_signatures
                            (document_id, signature, signed_at)
                        VALUES (?, ?, ?)
                        ON CONFLICT(document_id) DO UPDATE SET
                            signature = excluded.signature,
                            signed_at = excluded.signed_at
                    """;

                    try (PreparedStatement ps = conn.prepareStatement(signatureSql)) {
                        ps.setLong(1, id);
                        ps.setBytes(2, document.getSignature().orElseThrow());
                        ps.setString(3, document.getCreatedAt().toString());
                        ps.executeUpdate();
                    }
                } else {
                    try (PreparedStatement ps = conn.prepareStatement(
                            "DELETE FROM legacy_signatures WHERE document_id = ?")) {
                        ps.setLong(1, id);
                        ps.executeUpdate();
                    }
                }

                return true;
            });

        } catch (SQLException e) {
            throw storageError("Could not update document", e);
        }
    }
    /**
     * Obtains the next id from the shared id counter.
     */
    private long nextId(Connection conn) throws SQLException {

        try (Statement st = conn.createStatement()) {
            st.executeUpdate("INSERT INTO document_ids DEFAULT VALUES");

            try (ResultSet rs = st.executeQuery(
                    "SELECT last_insert_rowid()")) {

                if (rs.next()) {
                    return rs.getLong(1);
                }
            }
        }

        throw new DocumentStorageException(
            "Could not generate a document ID"
        );
    }

    // ---------- reads ----------

    @Override
    public Optional<StoredDocument> findById(long id) {

        String sql = """
            SELECT d.id, d.content, d.created_at, d.original_name, ls.signature
            FROM documents d
            LEFT JOIN legacy_signatures ls ON d.id = ls.document_id
            WHERE d.id = ?
        """;

        List<StoredDocument> found = query(
            sql, "Could not find document", id
        );

        return found.isEmpty()
            ? Optional.empty()
            : Optional.of(found.get(0));
    }

    @Override
    public List<StoredDocument> findAll() {

        String sql = """
            SELECT d.id, d.content, d.created_at, d.original_name, ls.signature
            FROM documents d
            LEFT JOIN legacy_signatures ls ON d.id = ls.document_id
            ORDER BY d.id DESC
        """;

        return query(sql, "Could not list documents");
    }

    @Override
    public List<StoredDocument> findByStatus(DocumentStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Document status is required");
        }

        return findAll().stream()
            .filter(stored -> stored.document().getStatus() == status)
            .toList();
    }

    private List<StoredDocument> query(
            String sql, String errorMessage, long... params) {

        List<StoredDocument> documents = new ArrayList<>();

        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            for (int i = 0; i < params.length; i++) {
                ps.setLong(i + 1, params[i]);
            }

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    documents.add(fromRow(rs));
                }
            }

            return documents;

        } catch (SQLException e) {
            throw new DocumentStorageException(errorMessage, e);
        }
    }

    /**
     * Converts a database row into a stored document.
     */
    private StoredDocument fromRow(ResultSet rs) throws SQLException {

        Document document = new Document(
            rs.getBytes("content"),
            rs.getBytes("signature"),
            LocalDateTime.parse(rs.getString("created_at")),
            rs.getString("original_name")
        );

        return new StoredDocument(
            rs.getLong("id"),
            document
        );
    }

    /**
     * Checks whether a document has a legacy signature.
     *
     * @param documentId the stored document identifier
     * @return true if the document has a legacy signature
     */
    public boolean hasLegacySignature(long documentId) {

        String sql = """
            SELECT 1
            FROM legacy_signatures
            WHERE document_id = ?
        """;

        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, documentId);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (SQLException e) {
            throw storageError(
                "Could not check legacy signature", e
            );
        }
    }

    // ---------- delete ----------

    @Override
    public boolean delete(long id) {

        try {
            return inTransaction(conn -> {

                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM legacy_signatures WHERE document_id = ?")) {
                    ps.setLong(1, id);
                    ps.executeUpdate();
                }

                try (PreparedStatement ps = conn.prepareStatement(
                        "DELETE FROM documents WHERE id = ?")) {
                    ps.setLong(1, id);
                    return ps.executeUpdate() > 0;
                }
            });

        } catch (SQLException e) {
            throw storageError("Could not delete document", e);
        }
    }

    // ---------- error handling ----------

    /**
     * Gives a clearer message when the database is full.
     */
    private DocumentStorageException storageError(
            String message, SQLException e) {

        if ((e.getErrorCode() & 0xFF) == 13) {
            return new DocumentStorageException(
                "No storage left in the database", e
            );
        }

        return new DocumentStorageException(message, e);
    }
}





