package afirmado;

import javax.swing.SwingUtilities;

import afirmado.audit.ActivityManagement;
import afirmado.audit.AuditLogger;
import afirmado.core.document.DocumentManagement;
import afirmado.core.keymanagement.KeyManagementService;
import afirmado.core.signing.HashingService;
import afirmado.core.signing.SignatureServiceSelector;
import afirmado.core.verification.VerificationService;
import afirmado.core.verification.VerificationWorkflowService;
import afirmado.events.EventPublisher;
import afirmado.persistence.repository.ActivityRepository;
import afirmado.persistence.repository.DocumentRepository;
import afirmado.persistence.repository.ReportRepository;
import afirmado.persistence.repository.SignatureRepository;
import afirmado.persistence.repository.SqlActivityRepository;
import afirmado.persistence.repository.SqlDocumentRepository;
import afirmado.persistence.repository.SqlReportRepository;
import afirmado.persistence.repository.SqlSignatureRepository;
import afirmado.ui.MainFrame;
import afirmado.ui.UITheme;

/**
 * Starts Afirmado, initializes shared services and repositories, and opens the Swing
 * interface.
 */
public class Main {

    /**
     * Initializes and launches the desktop application.
     *
     * @param args command-line arguments (not used)
     */
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UITheme.apply();

            String databasePath = "afirmado.db";

            EventPublisher eventPublisher = new EventPublisher();

            SignatureServiceSelector signatureServiceSelector =
                    new SignatureServiceSelector();

            DocumentRepository documentRepository =
                    new SqlDocumentRepository(databasePath);

            SignatureRepository signatureRepository =
                    new SqlSignatureRepository(databasePath);

            ActivityRepository activityRepository =
                    new SqlActivityRepository(databasePath);

            ReportRepository reportRepository =
                    new SqlReportRepository(databasePath);

            DocumentManagement documentManagement =
                    new DocumentManagement(
                            documentRepository,
                            signatureRepository,
                            eventPublisher
                    );

            ActivityManagement activityManagement =
                    new ActivityManagement(activityRepository);

            AuditLogger auditLogger =
                    new AuditLogger(activityManagement);

            eventPublisher.addListener(auditLogger);

            VerificationService verificationService =
                    new VerificationService(
                            eventPublisher,
                            new HashingService(),
                            signatureServiceSelector,
                            reportRepository
                    );

            KeyManagementService keyMang = new KeyManagementService(eventPublisher);

            VerificationWorkflowService verificationWorkflowService =
                    new VerificationWorkflowService(
                            documentManagement,
                            verificationService,
                            keyMang::getPublicKey,
                            eventPublisher
                    );

            MainFrame mainFrame = new MainFrame(
                    documentManagement,
                    signatureRepository,
                    activityManagement,
                    verificationWorkflowService,
                    keyMang,
                    reportRepository,
                    signatureServiceSelector,
                    eventPublisher
            );

            mainFrame.setVisible(true);
        });
    }
}
