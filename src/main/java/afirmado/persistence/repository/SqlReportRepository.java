package afirmado.persistence.repository;

import afirmado.core.verification.VerificationReport;
import afirmado.core.verification.VerificationResult;
import afirmado.exceptions.verification.ReportStorageException;

import java.sql.*;
import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Implements persistent storage and retrieval of verification reports in SQLite.
 */
public class SqlReportRepository implements ReportRepository {

    private final String url;

    /**
     * Connects to the given SQLite database.
     *
     * @param dbPath the path to the SQLite database
     */
    public SqlReportRepository(String dbPath) {
        this.url = "jdbc:sqlite:" + dbPath;
        createTable();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }

    /**
     * Creates the verification reports table.
     */
    private void createTable() {

        String sql = """
            CREATE TABLE IF NOT EXISTS verification_reports (
                id            INTEGER PRIMARY KEY AUTOINCREMENT,
                document_name TEXT NOT NULL,
                algorithm     TEXT,
                key_id        TEXT,
                document_hash TEXT,
                result        TEXT NOT NULL,
                description   TEXT,
                timestamp     TEXT NOT NULL
            )
            """;

        try (Connection conn = connect();
             Statement st = conn.createStatement()) {

            st.execute(sql);

        } catch (SQLException e) {

            throw new ReportStorageException(
                    "Could not create verification reports table", e);
        }
    }

    /**
     * Stores a generated verification report.
     */
    @Override
    public void save(VerificationReport report) {

        Objects.requireNonNull(report, "Report is required.");

        String sql = """
            INSERT INTO verification_reports
                (document_name, algorithm, key_id, document_hash,
                 result, description, timestamp)
            VALUES (?, ?, ?, ?, ?, ?, ?)
            """;

        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setString(1, report.getDocumentName());
            ps.setString(2, report.getAlgorithm());
            ps.setString(3, report.getKeyId());
            ps.setString(4, report.getDocumentHash());
            ps.setString(5, report.getResult().name());
            ps.setString(6, report.getDescription());
            ps.setString(7, report.getTimestamp().toString());

            ps.executeUpdate();

        } catch (SQLException e) {

            throw new ReportStorageException(
                    "Could not save verification report", e);
        }
    }

    /**
     * Retrieves all reports, newest saved first.
     */
    @Override
    public List<VerificationReport> findAll() {

        String sql = """
            SELECT * FROM verification_reports
            ORDER BY id DESC
            """;

        List<VerificationReport> reports = new ArrayList<>();

        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql);
             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                reports.add(fromRow(rs));
            }

            return reports;

        } catch (SQLException | IllegalArgumentException
                | DateTimeParseException e) {

            throw new ReportStorageException(
                    "Could not retrieve verification reports", e);
        }
    }

    /**
     * Reconstructs a verification report from a database row.
     */
    private VerificationReport fromRow(ResultSet rs)
            throws SQLException {

        return new VerificationReport.Builder()
                .documentName(rs.getString("document_name"))
                .algorithm(rs.getString("algorithm"))
                .keyId(rs.getString("key_id"))
                .documentHash(rs.getString("document_hash"))
                .result(VerificationResult.valueOf(
                        rs.getString("result")))
                .description(rs.getString("description"))
                .timestamp(Instant.parse(
                        rs.getString("timestamp")))
                .build();
    }
}