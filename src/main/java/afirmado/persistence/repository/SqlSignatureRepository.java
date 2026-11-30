package afirmado.persistence.repository;

import afirmado.core.signature.SignatureRecord;
import afirmado.exceptions.signature.SignatureStorageException;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

// TODO: provide the proper format for signature to be stored
public class SqlSignatureRepository implements SignatureRepository {
    private final String url;

    // to use the SQLite driver on the given database file
    public SqlSignatureRepository(String dbPath) {
        this.url = "jdbc:sqlite:" + dbPath;
        createTable();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }

    private void createTable() {
        String sql = """
            CREATE TABLE IF NOT EXISTS signatures (
                document_id INTEGER PRIMARY KEY,
                signature   BLOB NOT NULL,
                key_alias   TEXT NOT NULL,
                signed_at   TEXT NOT NULL
            )""";
        try (Connection conn = connect(); Statement st = conn.createStatement()) {
            st.execute(sql);
        } catch (SQLException e) {
            throw new SignatureStorageException("Could not create signatures table", e);
        }
    }

    // One signature per document: saving again replaces the old one.
    @Override
    public void save(SignatureRecord record) {
        String sql = "INSERT OR REPLACE INTO signatures (document_id, signature, key_alias, signed_at) VALUES (?, ?, ?, ?)";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, record.documentId());
            ps.setBytes(2, record.signature());
            ps.setString(3, record.keyAlias());
            ps.setString(4, record.signedAt().toString());
            ps.executeUpdate();
        } catch (SQLException e) {
            throw storageError("Could not save signature", e);
        }
    }

    @Override
    public Optional<SignatureRecord> findByDocumentId(long documentId) {
        String sql = "SELECT * FROM signatures WHERE document_id = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, documentId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? Optional.of(fromRow(rs)) : Optional.empty();
            }
        } catch (SQLException e) {
            throw new SignatureStorageException("Could not find signature", e);
        }
    }

    @Override
    public List<SignatureRecord> findAll() {
        List<SignatureRecord> records = new ArrayList<>();
        String sql = "SELECT * FROM signatures ORDER BY signed_at DESC";   // newest first
        try (Connection conn = connect();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            while (rs.next()) {
                records.add(fromRow(rs));
            }
            return records;
        } catch (SQLException e) {
            throw new SignatureStorageException("Could not list signatures", e);
        }
    }

    @Override
    public boolean delete(long documentId) {
        String sql = "DELETE FROM signatures WHERE document_id = ?";
        try (Connection conn = connect(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setLong(1, documentId);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            throw new SignatureStorageException("Could not delete signature", e);
        }
    }

    // Turns a full database into a clear message; everything else keeps the given message.
    private SignatureStorageException storageError(String message, SQLException e) {
        // SQLite result code 13 = SQLITE_FULL (database or disk is full)
        if ((e.getErrorCode() & 0xFF) == 13)
            return new SignatureStorageException("No storage left in the database", e);
        return new SignatureStorageException(message, e);
    }

    private SignatureRecord fromRow(ResultSet rs) throws SQLException {
        return new SignatureRecord(
            rs.getLong("document_id"),
            rs.getBytes("signature"),
            rs.getString("key_alias"),
            LocalDateTime.parse(rs.getString("signed_at"))
        );
    }
}