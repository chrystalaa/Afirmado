
package afirmado.persistence.repository;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.time.LocalDateTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import afirmado.audit.ActivityRecord;
import afirmado.audit.ActivityStatus;
import afirmado.audit.ActivityType;

/**
 * Tests SQLite storage and retrieval of audit records, including ordering,
 * document filtering and nullable document IDs.
 */
class SqlActivityRepositoryTest {

    @TempDir
    Path tempDir;

    private ActivityRepository repository;

    private final LocalDateTime timestamp =
        LocalDateTime.of(2026, 12, 10, 10, 30);

    @BeforeEach
    void setUp() {

        repository = new SqlActivityRepository(
            tempDir.resolve("test-activity.db").toString()
        );
    }

    @Test
    void shouldSaveActivityRecord() {

        ActivityRecord record = createRecord(
            10L,
            ActivityType.SIGNING,
            ActivityStatus.SUCCESS,
            timestamp,
            "document.pdf",
            "Document signed successfully"
        );

        repository.save(record);

        List<ActivityRecord> records = repository.findAll();

        assertEquals(1, records.size());

        ActivityRecord saved = records.get(0);

        assertEquals(10L, saved.documentId());
        assertEquals(ActivityType.SIGNING, saved.activity());
        assertEquals(ActivityStatus.SUCCESS, saved.status());
        assertEquals(timestamp, saved.timestamp());
        assertEquals("document.pdf", saved.subject());
        assertEquals(
            "Document signed successfully",
            saved.detail()
        );
    }

    @Test
    void shouldReturnAllRecordsNewestFirst() {

        ActivityRecord older = createRecord(
            10L,
            ActivityType.SIGNING,
            ActivityStatus.SUCCESS,
            timestamp,
            "old.pdf",
            "Older activity"
        );

        ActivityRecord newer = createRecord(
            20L,
            ActivityType.VERIFICATION,
            ActivityStatus.SUCCESS,
            timestamp.plusHours(1),
            "new.pdf",
            "Newer activity"
        );

        repository.save(older);
        repository.save(newer);

        List<ActivityRecord> records = repository.findAll();

        assertEquals(2, records.size());
        assertEquals("new.pdf", records.get(0).subject());
        assertEquals("old.pdf", records.get(1).subject());
    }

    @Test
    void shouldReturnEmptyListWhenNoRecordsExist() {

        List<ActivityRecord> records = repository.findAll();

        assertNotNull(records);
        assertTrue(records.isEmpty());
    }

    @Test
    void shouldFindRecordsByDocumentId() {

        repository.save(createRecord(
            10L,
            ActivityType.SIGNING,
            ActivityStatus.SUCCESS,
            timestamp,
            "document.pdf",
            "Document signed"
        ));

        repository.save(createRecord(
            20L,
            ActivityType.KEY_GENERATION,
            ActivityStatus.SUCCESS,
            timestamp.plusHours(1),
            null,
            "Key generated"
        ));

        List<ActivityRecord> records =
            repository.findByDocumentId(10L);

        assertEquals(1, records.size());
        assertEquals(10L, records.get(0).documentId());
        assertEquals(ActivityType.SIGNING, records.get(0).activity());
    }

    @Test
    void shouldReturnEmptyListForUnknownDocumentId() {

        repository.save(createRecord(
            10L,
            ActivityType.SIGNING,
            ActivityStatus.SUCCESS,
            timestamp,
            "document.pdf",
            "Document signed"
        ));

        List<ActivityRecord> records =
            repository.findByDocumentId(999L);

        assertTrue(records.isEmpty());
    }

    @Test
    void shouldPreserveNullDocumentId() {

        repository.save(createRecord(
            null,
            ActivityType.KEY_GENERATION,
            ActivityStatus.SUCCESS,
            timestamp,
            null,
            null
        ));

        List<ActivityRecord> records = repository.findAll();

        assertEquals(1, records.size());
        assertNull(records.get(0).documentId());
        assertNull(records.get(0).subject());
        assertNull(records.get(0).detail());
    }

    @Test
    void shouldPreserveFailedActivityStatus() {

        repository.save(createRecord(
            10L,
            ActivityType.VERIFICATION,
            ActivityStatus.FAILURE,
            timestamp,
            "document.pdf",
            "Verification failed"
        ));

        ActivityRecord saved = repository.findAll().get(0);

        assertEquals(ActivityStatus.FAILURE, saved.status());
        assertEquals("Verification failed", saved.detail());
    }

    private ActivityRecord createRecord(
            Long documentId,
            ActivityType activity,
            ActivityStatus status,
            LocalDateTime timestamp,
            String subject,
            String detail) {

        return new ActivityRecord(
            1,
            documentId,
            activity,
            status,
            timestamp,
            subject,
            detail
        );
    }
}
