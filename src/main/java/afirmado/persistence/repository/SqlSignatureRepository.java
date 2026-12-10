
package afirmado.persistence.repository;

import afirmado.core.signature.SignatureRecord;
import afirmado.exceptions.signature.SignatureStorageException;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Implements SQLite persistence for detached signatures, including lookup by document
 * and key alias.
 */
public class SqlSignatureRepository implements SignatureRepository {

    private final String url;

    /**
     * connects to the given database file
     *
     * @param dbPath the path to the SQLite database
     */
    public SqlSignatureRepository(String dbPath) {
        this.url = "jdbc:sqlite:" + dbPath;
        createTable();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }

    /**
     * creates the table for multiple signatures per document
     */
    private void createTable() {
        String sql = """
            CREATE TABLE IF NOT EXISTS signatures (
                id          INTEGER PRIMARY KEY AUTOINCREMENT,
                document_id INTEGER NOT NULL,
                key_alias   TEXT NOT NULL,
                algorithm   TEXT NOT NULL,
                signature   BLOB NOT NULL,
                signed_at   TEXT NOT NULL,
                UNIQUE(document_id, key_alias)
            )
            """;

        try (Connection conn = connect();
             Statement st = conn.createStatement()) {
            st.execute(sql);
        } catch (SQLException e) {
            throw new SignatureStorageException(
                "Could not create signatures table", e
            );
        }
    }

    /**
     * saves one signature without replacing another signature
     */
    @Override
    public void save(SignatureRecord record) {
        String sql = """
            INSERT INTO signatures
            (document_id, key_alias, algorithm, signature, signed_at)
            VALUES (?, ?, ?, ?, ?)
            """;

        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, record.documentId());
            ps.setString(2, record.keyAlias());
            ps.setString(3, record.algorithm());
            ps.setBytes(4, record.signature());
            ps.setString(5, record.signedAt().toString());

            ps.executeUpdate();

        } catch (SQLException e) {
            throw storageError("Could not save signature", e);
        }
    }

    /**
     * returns every signature belonging to one document
     */
    @Override
    public List<SignatureRecord> findByDocumentId(long documentId) {
        String sql = """
            SELECT * FROM signatures
            WHERE document_id = ?
            ORDER BY signed_at DESC, id DESC
            """;

        List<SignatureRecord> records = new ArrayList<>();

        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, documentId);

            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    records.add(fromRow(rs));
                }
            }

            return records;

        } catch (SQLException e) {
            throw storageError("Could not find document signatures", e);
        }
    }

    /**
     * returns all signatures, newest first
     */
    @Override
    public List<SignatureRecord> findAll() {
        String sql = """
            SELECT * FROM signatures
            ORDER BY signed_at DESC, id DESC
            """;

        List<SignatureRecord> records = new ArrayList<>();

        try (Connection conn = connect();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                records.add(fromRow(rs));
            }

            return records;

        } catch (SQLException e) {
            throw storageError("Could not list signatures", e);
        }
    }

    /**
     * checks whether this alias already signed this document
     */
    @Override
    public boolean existsByDocumentIdAndAlias(
            long documentId, String keyAlias) {

        String sql = """
            SELECT 1 FROM signatures
            WHERE document_id = ? AND key_alias = ?
            LIMIT 1
            """;

        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, documentId);
            ps.setString(2, keyAlias);

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }

        } catch (SQLException e) {
            throw storageError("Could not check signature record", e);
        }
    }

    /**
     * deletes all signatures belonging to one document
     */
    @Override
    public boolean deleteByDocumentId(long documentId) {
        String sql = "DELETE FROM signatures WHERE document_id = ?";

        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, documentId);
            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            throw storageError("Could not delete document signatures", e);
        }
    }

    /**
     * converts database errors into clear storage messages
     */
    private SignatureStorageException storageError(
            String message, SQLException e) {

        if ((e.getErrorCode() & 0xFF) == 13) {
            return new SignatureStorageException(
                "No storage left in the database", e
            );
        }

        return new SignatureStorageException(message, e);
    }

    /**
     * converts one database row into a signature record
     */
    private SignatureRecord fromRow(ResultSet rs) throws SQLException {
        return new SignatureRecord(
            rs.getLong("document_id"),
            rs.getBytes("signature"),
            rs.getString("key_alias"),
            rs.getString("algorithm"),
            LocalDateTime.parse(rs.getString("signed_at"))
        );
    }
}
