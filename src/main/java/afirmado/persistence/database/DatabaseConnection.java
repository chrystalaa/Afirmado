package afirmado.persistence.database;

// Where the SQLite database lives. Both repositories receive this path,
// so documents and signatures end up in the same file.
public final class DatabaseConnection {
    public static final String DEFAULT_PATH = "afirmado.db";

    private DatabaseConnection() {}   // constants only, never instantiated
}