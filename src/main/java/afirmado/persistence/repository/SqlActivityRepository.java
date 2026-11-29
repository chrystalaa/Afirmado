
package afirmado.persistence.repository;

import afirmado.core.signature.ActivityRecord;
import afirmado.core.signature.ActivityType;
import afirmado.core.signature.ActivityStatus;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class SqlActivityRepository implements ActivityRepository {

    private final String url;

    public SqlActivityRepository(String dbPath) {
        this.url = "jdbc:sqlite:" + dbPath;
        createTable();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }

    private void createTable() {
        String sql = """
            CREATE TABLE IF NOT EXISTS activity_history (
                id          INTEGER PRIMARY KEY AUTOINCREMENT,
                document_id INTEGER NOT NULL,
                activity    TEXT NOT NULL,
                status      TEXT NOT NULL,
                timestamp   TEXT NOT NULL
            )
            """;

        try (Connection conn = connect();
             Statement st = conn.createStatement()) {

            st.execute(sql);

        } catch (SQLException e) {
            throw new RuntimeException("Could not create activity history table", e);
        }
    }

    @Override
    public void save(ActivityRecord record) {
        String sql = """
            INSERT INTO activity_history
            (document_id, activity, status, timestamp)
            VALUES (?, ?, ?, ?)
            """;

        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, record.documentId());
            ps.setString(2, record.activity().name());
            ps.setString(3, record.status().name());
            ps.setString(4, record.timestamp().toString());

            ps.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException("Could not save activity record", e);
        }
    }

    @Override
    public List<ActivityRecord> findAll() {
        String sql = """
            SELECT * FROM activity_history
            ORDER BY timestamp DESC, id DESC
            """;

        List<ActivityRecord> records = new ArrayList<>();

        try (Connection conn = connect();
             Statement st = conn.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                records.add(fromRow(rs));
            }

            return records;

        } catch (SQLException e) {
            throw new RuntimeException("Could not retrieve activity history", e);
        }
    }

    @Override
    public List<ActivityRecord> findByDocumentId(long documentId) {
        String sql = """
            SELECT * FROM activity_history
            WHERE document_id = ?
            ORDER BY timestamp DESC, id DESC
            """;

        List<ActivityRecord> records = new ArrayList<>();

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
            throw new RuntimeException("Could not retrieve document activity history", e);
        }
    }

    private ActivityRecord fromRow(ResultSet rs) throws SQLException {
        return new ActivityRecord(
            rs.getLong("id"),
            rs.getLong("document_id"),
            ActivityType.valueOf(rs.getString("activity")),
            ActivityStatus.valueOf(rs.getString("status")),
            LocalDateTime.parse(rs.getString("timestamp"))
        );
    }
}
