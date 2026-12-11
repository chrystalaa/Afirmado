
package afirmado.persistence.repository;

import afirmado.audit.ActivityRecord;
import afirmado.audit.ActivityStatus;
import afirmado.audit.ActivityType;
import afirmado.exceptions.audit.ActivityStorageException;

import java.sql.*;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * Implements activity persistence in SQLite, including initialization and migration of
 * the audit table.
 */
public class SqlActivityRepository implements ActivityRepository {

    private final String url;

    /**
     * Initializes activity storage in the specified SQLite database.
     *
     * @param dbPath the path to the SQLite database
     */
    public SqlActivityRepository(String dbPath) {
        this.url = "jdbc:sqlite:" + dbPath;
        initializeTable();
    }

    private Connection connect() throws SQLException {
        return DriverManager.getConnection(url);
    }

    /**
     * Creates the table or upgrades an older version.
     */
    private void initializeTable() {

        try (Connection conn = connect()) {

            conn.setAutoCommit(false);

            try (Statement st = conn.createStatement()) {

                if (!tableExists(st)) {

                    createTable(st, "activity_history");

                } else if (
                    !hasColumn(st, "id") ||
                    !hasColumn(st, "subject") ||
                    !hasColumn(st, "detail")
                ) {

                    migrate(st);
                }

                conn.commit();

            } catch (SQLException | RuntimeException e) {

                conn.rollback();
                throw e;
            }

        } catch (SQLException e) {

            throw new ActivityStorageException(
                "Could not set up activity history table",
                e
            );
        }
    }

    /**
     * Checks whether the activity history table exists.
     */
    private boolean tableExists(Statement st) throws SQLException {

        try (ResultSet rs = st.executeQuery("""
            SELECT name
            FROM sqlite_master
            WHERE type = 'table'
            AND name = 'activity_history'
            """)) {

            return rs.next();
        }
    }

    /**
     * Checks whether a column exists.
     */
    private boolean hasColumn(
            Statement st,
            String column) throws SQLException {

        try (ResultSet rs = st.executeQuery(
                "PRAGMA table_info(activity_history)")) {

            while (rs.next()) {

                if (column.equalsIgnoreCase(rs.getString("name"))) {
                    return true;
                }
            }

            return false;
        }
    }

    /**
     * Creates the activity history table.
     */
    private void createTable(
            Statement st,
            String tableName) throws SQLException {

        st.execute("""
            CREATE TABLE %s (
                id          INTEGER PRIMARY KEY AUTOINCREMENT,
                document_id INTEGER,
                activity    TEXT NOT NULL,
                status      TEXT NOT NULL,
                timestamp   TEXT NOT NULL,
                subject     TEXT,
                detail      TEXT
            )
            """.formatted(tableName));
    }

    /**
     * Migrates an older activity history table.
     */
    private void migrate(Statement st) throws SQLException {

        createTable(st, "activity_history_new");

        st.executeUpdate("""
            INSERT INTO activity_history_new
                (id, document_id, activity, status, timestamp)
            SELECT
                id, document_id, activity, status, timestamp
            FROM activity_history
            """);

        st.execute("DROP TABLE activity_history");

        st.execute("""
            ALTER TABLE activity_history_new
            RENAME TO activity_history
            """);
    }

    @Override
    public void save(ActivityRecord record) {

        String sql = """
            INSERT INTO activity_history
                (document_id, activity, status, timestamp, subject, detail)
            VALUES (?, ?, ?, ?, ?, ?)
            """;

        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            if (record.documentId() == null) {
                ps.setNull(1, Types.INTEGER);
            } else {
                ps.setLong(1, record.documentId());
            }

            ps.setString(2, record.activity().name());
            ps.setString(3, record.status().name());
            ps.setString(4, record.timestamp().toString());
            ps.setString(5, record.subject());
            ps.setString(6, record.detail());

            ps.executeUpdate();

        } catch (SQLException e) {

            throw new ActivityStorageException(
                "Could not save activity record",
                e
            );
        }
    }

    @Override
    public List<ActivityRecord> findAll() {

        String sql = """
            SELECT * FROM activity_history
            ORDER BY timestamp DESC, id DESC
            """;

        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            return readAll(ps);

        } catch (SQLException e) {

            throw new ActivityStorageException(
                "Could not retrieve activity history",
                e
            );
        }
    }

    @Override
    public List<ActivityRecord> findByDocumentId(long documentId) {

        String sql = """
            SELECT * FROM activity_history
            WHERE document_id = ?
            ORDER BY timestamp DESC, id DESC
            """;

        try (Connection conn = connect();
             PreparedStatement ps = conn.prepareStatement(sql)) {

            ps.setLong(1, documentId);

            return readAll(ps);

        } catch (SQLException e) {

            throw new ActivityStorageException(
                "Could not retrieve document activity history",
                e
            );
        }
    }

    /**
     * Reads all query results.
     */
    private List<ActivityRecord> readAll(
            PreparedStatement ps) throws SQLException {

        List<ActivityRecord> records = new ArrayList<>();

        try (ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                records.add(fromRow(rs));
            }
        }

        return records;
    }

    /**
     * Converts a database row into an ActivityRecord.
     */
    private ActivityRecord fromRow(ResultSet rs) throws SQLException {

        long rawDocumentId = rs.getLong("document_id");

        Long documentId = rs.wasNull()
            ? null
            : rawDocumentId;

        return new ActivityRecord(
            rs.getLong("id"),
            documentId,
            ActivityType.valueOf(rs.getString("activity")),
            ActivityStatus.valueOf(rs.getString("status")),
            LocalDateTime.parse(rs.getString("timestamp")),
            rs.getString("subject"),
            rs.getString("detail")
        );
    }
}
