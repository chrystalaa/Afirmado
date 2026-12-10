
package afirmado.audit;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import afirmado.persistence.repository.ActivityRepository;

/**
 * Tests recording, timestamp preservation and retrieval of audit activities
 * using an in-memory repository.
 */
class ActivityManagementTest {

    private ActivityManagement management;
    private FakeActivityRepository repository;

    @BeforeEach
    void setUp() {

        repository = new FakeActivityRepository();
        management = new ActivityManagement(repository);
    }

    @Test
    void shouldRecordActivity() {

        management.recordActivity(
            10,
            ActivityType.SIGNING,
            ActivityStatus.SUCCESS
        );

        assertEquals(1, repository.records.size());

        ActivityRecord record = repository.records.get(0);

        assertEquals(10L, record.documentId());
        assertEquals(ActivityType.SIGNING, record.activity());
        assertEquals(ActivityStatus.SUCCESS, record.status());
        assertNotNull(record.timestamp());
    }

    @Test
    void shouldRecordActivityWithSubjectAndDetail() {

        management.recordActivity(
            10L,
            ActivityType.SIGNING,
            ActivityStatus.SUCCESS,
            "document.pdf",
            "Signing completed"
        );

        ActivityRecord record = repository.records.get(0);

        assertEquals("document.pdf", record.subject());
        assertEquals("Signing completed", record.detail());
    }

    @Test
    void shouldPreserveSuppliedTimestamp() {

        LocalDateTime timestamp =
            LocalDateTime.of(2026, 12, 10, 10, 30);

        management.recordActivity(
            10L,
            ActivityType.VERIFICATION,
            ActivityStatus.SUCCESS,
            timestamp,
            "document.pdf",
            "Verification completed"
        );

        ActivityRecord record = repository.records.get(0);

        assertEquals(timestamp, record.timestamp());
    }

    @Test
    void shouldAllowActivityWithoutDocumentId() {

        management.recordActivity(
            null,
            ActivityType.KEY_GENERATION,
            ActivityStatus.SUCCESS,
            "TestKey",
            "Key generated"
        );

        ActivityRecord record = repository.records.get(0);

        assertNull(record.documentId());
        assertEquals(ActivityType.KEY_GENERATION, record.activity());
    }

    @Test
    void shouldRetrieveAllActivities() {

        management.recordActivity(
            10,
            ActivityType.SIGNING,
            ActivityStatus.SUCCESS
        );

        management.recordActivity(
            20,
            ActivityType.VERIFICATION,
            ActivityStatus.FAILURE
        );

        List<ActivityRecord> records =
            management.listActivities();

        assertEquals(2, records.size());
    }

    @Test
    void shouldRetrieveActivitiesByDocumentId() {

        management.recordActivity(
            10,
            ActivityType.SIGNING,
            ActivityStatus.SUCCESS
        );

        management.recordActivity(
            20,
            ActivityType.VERIFICATION,
            ActivityStatus.FAILURE
        );

        List<ActivityRecord> records =
            management.listActivitiesByDocument(10);

        assertEquals(1, records.size());
        assertEquals(10L, records.get(0).documentId());
    }

    // Simple in-memory implementation for testing.
    private static class FakeActivityRepository
            implements ActivityRepository {

        private final List<ActivityRecord> records =
            new ArrayList<>();

        @Override
        public void save(ActivityRecord record) {
            records.add(record);
        }

        @Override
        public List<ActivityRecord> findAll() {
            return new ArrayList<>(records);
        }

        @Override
        public List<ActivityRecord> findByDocumentId(
                long documentId) {

            return records.stream()
                .filter(record ->
                    record.documentId() != null
                    && record.documentId() == documentId
                )
                .toList();
        }
    }
}
