package afirmado.audit;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;

import org.junit.jupiter.api.Test;

/**
 * Tests activity record construction, required attributes, constructor
 * compatibility and support for records without a document ID.
 */
class ActivityRecordTest {

    private final LocalDateTime timestamp =
        LocalDateTime.of(2026, 12, 10, 10, 30);

    @Test
    void shouldCreateValidActivityRecord() {

        ActivityRecord record = new ActivityRecord(
            1,
            10L,
            ActivityType.SIGNING,
            ActivityStatus.SUCCESS,
            timestamp,
            "document.pdf",
            "Document signed successfully"
        );

        assertEquals(1, record.id());
        assertEquals(10L, record.documentId());
        assertEquals(ActivityType.SIGNING, record.activity());
        assertEquals(ActivityStatus.SUCCESS, record.status());
        assertEquals(timestamp, record.timestamp());
        assertEquals("document.pdf", record.subject());
        assertEquals("Document signed successfully", record.detail());
    }

    @Test
    void shouldAllowNullDocumentId() {

        ActivityRecord record = new ActivityRecord(
            1,
            null,
            ActivityType.KEY_GENERATION,
            ActivityStatus.SUCCESS,
            timestamp,
            null,
            null
        );

        assertNull(record.documentId());
    }

    @Test
    void shouldRejectNullActivityType() {

        assertThrows(
            IllegalArgumentException.class,
            () -> new ActivityRecord(
                1, 10L, null, ActivityStatus.SUCCESS,
                timestamp, null, null
            )
        );
    }

    @Test
    void shouldRejectNullActivityStatus() {

        assertThrows(
            IllegalArgumentException.class,
            () -> new ActivityRecord(
                1, 10L, ActivityType.SIGNING, null,
                timestamp, null, null
            )
        );
    }

    @Test
    void shouldRejectNullTimestamp() {

        assertThrows(
            IllegalArgumentException.class,
            () -> new ActivityRecord(
                1, 10L, ActivityType.SIGNING,
                ActivityStatus.SUCCESS, null, null, null
            )
        );
    }

    @Test
    void shouldSupportExistingConstructor() {

        ActivityRecord record = new ActivityRecord(
            1,
            10L,
            ActivityType.VERIFICATION,
            ActivityStatus.SUCCESS,
            timestamp
        );

        assertEquals(10L, record.documentId());
        assertNull(record.subject());
        assertNull(record.detail());
    }
}