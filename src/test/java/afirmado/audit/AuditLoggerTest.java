
package afirmado.audit;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import afirmado.events.AppEvent;
import afirmado.events.AppEventType;
import afirmado.persistence.repository.ActivityRepository;

class AuditLoggerTest {

    private AuditLogger auditLogger;
    private FakeActivityRepository repository;

    @BeforeEach
    void setUp() {

        repository = new FakeActivityRepository();

        ActivityManagement activityManagement =
            new ActivityManagement(repository);

        auditLogger = new AuditLogger(activityManagement);
    }

    @Test
    void shouldRecordDocumentAddedEvent() {

        AppEvent event = new AppEvent(
            AppEventType.DOCUMENT_ADDED,
            "Document added",
            10L,
            "document.pdf",
            "Document added successfully"
        );

        auditLogger.onEvent(event);

        assertEquals(1, repository.records.size());

        ActivityRecord record = repository.records.get(0);

        assertEquals(10L, record.documentId());
        assertEquals(ActivityType.DOCUMENT_ADDITION, record.activity());
        assertEquals(ActivityStatus.SUCCESS, record.status());
        assertEquals("document.pdf", record.subject());
        assertEquals("Document added successfully", record.detail());
    }

    @Test
    void shouldRecordSigningFailure() {

        AppEvent event = new AppEvent(
            AppEventType.SIGNING_FAILED,
            "Signing failed",
            10L,
            "document.pdf",
            "Invalid signing key"
        );

        auditLogger.onEvent(event);

        assertEquals(1, repository.records.size());

        ActivityRecord record = repository.records.get(0);

        assertEquals(ActivityType.SIGNING, record.activity());
        assertEquals(ActivityStatus.FAILURE, record.status());
        assertEquals("Invalid signing key", record.detail());
    }

    @Test
    void shouldRecordVerificationFailure() {

        AppEvent event = new AppEvent(
            AppEventType.VERIFICATION_FAILED,
            "Verification failed",
            10L,
            "document.pdf",
            "Invalid signature"
        );

        auditLogger.onEvent(event);

        ActivityRecord record = repository.records.get(0);

        assertEquals(ActivityType.VERIFICATION, record.activity());
        assertEquals(ActivityStatus.FAILURE, record.status());
    }

    @Test
    void shouldUseDescriptionWhenDetailIsNull() {

        AppEvent event = new AppEvent(
            AppEventType.KEY_PAIR_GENERATED,
            "Key pair generated successfully",
            null,
            null,
            null
        );

        auditLogger.onEvent(event);

        assertEquals(1, repository.records.size());

        ActivityRecord record = repository.records.get(0);

        assertEquals(ActivityType.KEY_GENERATION, record.activity());
        assertEquals(
            "Key pair generated successfully",
            record.detail()
        );

        assertNull(record.documentId());
        assertNull(record.subject());
    }

    @Test
    void shouldPreserveEventTimestamp() {

        AppEvent event = new AppEvent(
            AppEventType.DOCUMENT_SIGNED,
            "Document signed",
            10L,
            "document.pdf",
            "Signing completed"
        );

        LocalDateTime before = LocalDateTime.now();

        auditLogger.onEvent(event);

        LocalDateTime after = LocalDateTime.now();

        ActivityRecord record = repository.records.get(0);

        assertNotNull(record.timestamp());

        assertFalse(record.timestamp().isBefore(before));
        assertFalse(record.timestamp().isAfter(after));

        assertEquals(
            LocalDateTime.ofInstant(
                event.getTimestamp(),
                ZoneId.systemDefault()
            ),
            record.timestamp()
        );
    }

    @Test
    void shouldRecordVerificationSuccess() {

        AppEvent event = new AppEvent(
            AppEventType.VERIFICATION_COMPLETED,
            "Verification completed",
            10L,
            "document.pdf",
            "Signature is valid"
        );

        auditLogger.onEvent(event);

        ActivityRecord record = repository.records.get(0);

        assertEquals(ActivityType.VERIFICATION, record.activity());
        assertEquals(ActivityStatus.SUCCESS, record.status());
    }

    // In-memory repository used for testing.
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
