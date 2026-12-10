
package afirmado.integration;

import afirmado.audit.ActivityManagement;
import afirmado.audit.ActivityRecord;
import afirmado.audit.AuditLogger;
import afirmado.core.document.DocumentManagement;
import afirmado.events.EventPublisher;
import afirmado.persistence.repository.ActivityRepository;
import afirmado.persistence.repository.DocumentRepository;
import afirmado.persistence.repository.SqlActivityRepository;
import afirmado.persistence.repository.SqlDocumentRepository;

import java.util.List;

/**
 * Manually exercises document storage and audit logging through the shared
 * event publisher and SQLite repositories.
 *
 * Run the {@code main} method to display recorded activities; this is not an
 * automated JUnit test. The demonstration writes to {@code
 * afirmado-test.db}.
 */
public class AuditIntegrationTest {

    public static void main(String[] args) {

        // 1. Initialize the shared event publisher.
        EventPublisher eventPublisher = new EventPublisher();

        // 2. Initialize repositories.
        DocumentRepository documentRepository =
                new SqlDocumentRepository("afirmado-test.db");

        ActivityRepository activityRepository =
                new SqlActivityRepository("afirmado-test.db");

        // 3. Initialize activity management.
        ActivityManagement activityManagement =
                new ActivityManagement(activityRepository);

        // 4. Register AuditLogger as an event listener.
        AuditLogger auditLogger =
                new AuditLogger(activityManagement);

        eventPublisher.addListener(auditLogger);

        // 5. Initialize DocumentManagement with the publisher.
        DocumentManagement documentManagement =
                new DocumentManagement(
                        documentRepository,
                        eventPublisher
                );

        // 6. Add an unsigned document.
        byte[] unsignedContent =
                "Test unsigned document".getBytes();

        documentManagement.addDocument(unsignedContent);

        // 7. Add a document with a sample signature.
        // This tests storage and audit events only.
        byte[] signedContent =
                "Test signed document".getBytes();

        byte[] sampleSignature =
                "Sample signature".getBytes();

        documentManagement.addDocument(
                signedContent,
                sampleSignature
        );

        // 8. Retrieve the audit records.
        List<ActivityRecord> records =
                activityManagement.listActivities();

        // 9. Display the results.
        System.out.println("\n===== AUDIT LOG TEST =====");

        for (ActivityRecord record : records) {

            System.out.println("Activity: " + record.activity());
            System.out.println("Status: " + record.status());
            System.out.println("Document ID: " + record.documentId());
            System.out.println("Subject: " + record.subject());
            System.out.println("Detail: " + record.detail());
            System.out.println("-------------------------");
        }

        System.out.println("Total records: " + records.size());
    }
}
