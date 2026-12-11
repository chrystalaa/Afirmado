package afirmado.persistence.database;

/**
 * Defines the shared SQLite database path used by the application repositories.
 */
public final class DatabaseConnection {
    public static final String DEFAULT_PATH = "afirmado.db";

    private DatabaseConnection() {}   // constants only, never instantiated
}