
package afirmado;

import afirmado.ui.MainFrame;
import afirmado.ui.UITheme;

import afirmado.core.document.DocumentManagement;
import afirmado.core.verification.VerificationService;
import afirmado.core.verification.VerificationWorkflowService;

import afirmado.audit.ActivityManagement;
import afirmado.audit.AuditLogger;

import afirmado.events.EventPublisher;

import afirmado.persistence.repository.DocumentRepository;
import afirmado.persistence.repository.ActivityRepository;
import afirmado.persistence.repository.SignatureRepository;

import afirmado.persistence.repository.SqlDocumentRepository;
import afirmado.persistence.repository.SqlActivityRepository;
import afirmado.persistence.repository.SqlSignatureRepository;

import javax.swing.SwingUtilities;

/**
 * Main: Entry point of the Afirmado application.
 */
public class Main {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            // Apply shared application styling.
            UITheme.apply();

            // Initialize the central event publisher.
            EventPublisher eventPublisher =
                    new EventPublisher();

            // Initialize document repository.
            DocumentRepository documentRepository =
                    new SqlDocumentRepository("afirmado.db");

            // Initialize document management.
            DocumentManagement documentManagement =
                    new DocumentManagement(
                            documentRepository,
                            eventPublisher
                    );

            // Initialize activity repository.
            ActivityRepository activityRepository =
                    new SqlActivityRepository("afirmado.db");

            // Initialize activity management.
            ActivityManagement activityManagement =
                    new ActivityManagement(activityRepository);

            // Initialize signature repository.
            SignatureRepository signatureRepository =
                    new SqlSignatureRepository("afirmado.db");

            // Initialize the audit logger.
            AuditLogger auditLogger =
                    new AuditLogger(activityManagement);

            // Register AuditLogger as an event listener.
            eventPublisher.addListener(auditLogger);

            // TODO (Key Management):
            // Inject the shared eventPublisher into the
            // Key Management services.

            // TODO (Signing):
            // Inject the shared eventPublisher into the
            // Signing services.

            // Initialize verification service with the shared publisher
            VerificationService verificationService = new VerificationService(eventPublisher);
            
            // Initialize verification workflow service
            VerificationWorkflowService verificationWorkflowService = new VerificationWorkflowService(
                    documentManagement,
                    verificationService
            );

            // Launch the main application window.
            MainFrame mainFrame = new MainFrame(
                    documentManagement,
                    signatureRepository,
                    activityManagement
            );

            mainFrame.setVisible(true);
        });
    }
}
