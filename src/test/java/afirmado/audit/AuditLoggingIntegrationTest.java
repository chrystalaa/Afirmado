
package afirmado.audit;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import afirmado.events.AppEvent;
import afirmado.events.AppEventType;
import afirmado.events.EventPublisher;
import afirmado.persistence.repository.SqlActivityRepository;

/**
 * Tests persistence and retrieval of published audit events through the
 * event publisher and SQLite repository.
 */
class AuditLoggingIntegrationTest {

    @TempDir
    Path tempDir;

    private EventPublisher eventPublisher;
    private SqlActivityRepository repository;

    @BeforeEach
    void setUp() {

        repository = new SqlActivityRepository(
            tempDir.resolve("audit-test.db").toString()
        );

        ActivityManagement activityManagement =
            new ActivityManagement(repository);

        AuditLogger auditLogger =
            new AuditLogger(activityManagement);

        eventPublisher = new EventPublisher();

        eventPublisher.addListener(auditLogger);
    }

    @Test
    void shouldStorePublishedEventInDatabase() {

        AppEvent event = new AppEvent(
            AppEventType.DOCUMENT_SIGNED,
            "Document signed",
            10L,
            "document.pdf",
            "Document signed successfully"
        );

        eventPublisher.publish(event);

        List<ActivityRecord> records = repository.findAll();

        assertEquals(1, records.size());

        ActivityRecord record = records.get(0);

        assertEquals(10L, record.documentId());
        assertEquals(ActivityType.SIGNING, record.activity());
        assertEquals(ActivityStatus.SUCCESS, record.status());
        assertEquals("document.pdf", record.subject());
        assertEquals(
            "Document signed successfully",
            record.detail()
        );
    }

    @Test
    void shouldStoreFailedActivityInDatabase() {

        AppEvent event = new AppEvent(
            AppEventType.SIGNING_FAILED,
            "Signing failed",
            10L,
            "document.pdf",
            "Signing operation failed"
        );

        eventPublisher.publish(event);

        List<ActivityRecord> records = repository.findAll();

        assertEquals(1, records.size());

        ActivityRecord record = records.get(0);

        assertEquals(ActivityType.SIGNING, record.activity());
        assertEquals(ActivityStatus.FAILURE, record.status());
        assertEquals("Signing operation failed", record.detail());
    }

    @Test
    void shouldStoreMultiplePublishedEvents() {

        AppEvent signingEvent = new AppEvent(
            AppEventType.DOCUMENT_SIGNED,
            "Document signed",
            10L,
            "document.pdf",
            "Signing completed"
        );

        AppEvent verificationEvent = new AppEvent(
            AppEventType.VERIFICATION_COMPLETED,
            "Verification completed",
            10L,
            "document.pdf",
            "Signature verified"
        );

        eventPublisher.publish(signingEvent);
        eventPublisher.publish(verificationEvent);

        List<ActivityRecord> records = repository.findAll();

        assertEquals(2, records.size());

        assertTrue(records.stream().anyMatch(record ->
            record.activity() == ActivityType.SIGNING
        ));

        assertTrue(records.stream().anyMatch(record ->
            record.activity() == ActivityType.VERIFICATION
        ));
    }

    @Test
    void shouldRetrievePublishedEventsByDocumentId() {

        eventPublisher.publish(new AppEvent(
            AppEventType.DOCUMENT_SIGNED,
            "Document signed",
            10L,
            "document.pdf",
            "Signing completed"
        ));

        eventPublisher.publish(new AppEvent(
            AppEventType.DOCUMENT_SIGNED,
            "Another document signed",
            20L,
            "another.pdf",
            "Signing completed"
        ));

        List<ActivityRecord> records =
            repository.findByDocumentId(10L);

        assertEquals(1, records.size());
        assertEquals(10L, records.get(0).documentId());
    }
}
