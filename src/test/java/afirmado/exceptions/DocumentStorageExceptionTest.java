package afirmado.exceptions;

import org.junit.jupiter.api.Test;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class DocumentStorageExceptionTest {

    @Test
    void keepsMessageAndOriginalCause() {
        SQLException cause = new SQLException("disk full");

        DocumentStorageException ex =
            new DocumentStorageException("Could not save document", cause);

        assertEquals("Could not save document", ex.getMessage());
        assertSame(cause, ex.getCause());
    }

    @Test
    void canBeCreatedWithMessageOnly() {
        DocumentStorageException ex = new DocumentStorageException("Storage unavailable");

        assertEquals("Storage unavailable", ex.getMessage());
        assertNull(ex.getCause());
    }

    @Test
    void isUncheckedSoCallersAreNotForcedToCatchIt() {
        assertInstanceOf(RuntimeException.class,
            new DocumentStorageException("x"));
    }
}