
package afirmado.ui;

import afirmado.core.document.DocumentManagement;
import afirmado.core.keymanagement.KeyManagementService;
import afirmado.audit.ActivityManagement;
import afirmado.persistence.repository.SignatureRepository;
import afirmado.persistence.repository.ReportRepository;

import afirmado.core.signing.HashingService;
import afirmado.core.signing.SignatureServiceSelector;
import afirmado.core.signing.SigningWorkflowService;

import afirmado.core.verification.VerificationWorkflowService;
import afirmado.events.EventPublisher;

import afirmado.ui.panels.KeyManagementPanel;
import afirmado.ui.panels.NavigationPanel;
import afirmado.ui.panels.ReportPanel;
import afirmado.ui.panels.SigningPanel;
import afirmado.ui.panels.VerificationPanel;
import afirmado.ui.panels.RecordsManagementPanel;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.ImageIcon;
import java.net.URL;

/**
 * Hosts the main application window, initializes its screens and switches between them
 * using card-based navigation.
 */
public class MainFrame extends JFrame {

    private final CardLayout cardLayout;
    private final JPanel contentPanel;
    private final NavigationPanel navigationPanel;

    private final DocumentManagement documents;
    private final SignatureRepository signatures;
    private final ActivityManagement activities;

    private final VerificationWorkflowService verificationWorkflow;
    private final ReportPanel reportPanel;

    // Shared signing workflow
    private final SigningWorkflowService signingWorkflow;
    private final EventPublisher eventPublisher;

    private final KeyManagementService keyMang;

    private static final String[] PAGES = {
        "Sign Document",
        "Verify Signature",
        "Key Management",
        "Reports",
        "Records Management"
    };

    public MainFrame(
            DocumentManagement documents,
            SignatureRepository signatures,
            ActivityManagement activities,
            VerificationWorkflowService verificationWorkflow,
            KeyManagementService keyMang,
            ReportRepository reportRepository,
            SignatureServiceSelector signatureServiceSelector,
            EventPublisher eventPublisher
        ) {

        this.documents = documents;
        this.signatures = signatures;
        this.activities = activities;
        this.verificationWorkflow = verificationWorkflow;
        this.keyMang = keyMang;
        this.eventPublisher = eventPublisher;
        this.reportPanel = new ReportPanel(reportRepository, eventPublisher);

        // Create the signing workflow and its dependencies.
        this.signingWorkflow = new SigningWorkflowService(
            documents,
            new HashingService(),
            signatureServiceSelector,
            eventPublisher
        );

        setTitle("Afirmado");
        // Set the application window icon.
        URL logoUrl = getClass().getResource("/images/afirmado-logo.png");

        if (logoUrl != null) {
            setIconImage(new ImageIcon(logoUrl).getImage());
        }
        setSize(1200, 800);
        setMinimumSize(new Dimension(900, 600));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        setLayout(new BorderLayout());

        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(UITheme.BACKGROUND);

        navigationPanel = new NavigationPanel(
            PAGES,
            this::showPage
        );

        initializePanels();

        add(navigationPanel, BorderLayout.WEST);
        add(contentPanel, BorderLayout.CENTER);

        showPage(PAGES[0]);
    }

    private void initializePanels() {

        for (String page : PAGES) {

            JPanel panel = switch (page) {

                case "Sign Document" ->
                    new SigningPanel(signingWorkflow, documents, keyMang, eventPublisher);

                case "Verify Signature" ->
                    new VerificationPanel(
                        verificationWorkflow,
                        report -> reportPanel.refreshHistory()
                    );

                case "Reports" ->
                    reportPanel;

                case "Key Management" ->
                    new KeyManagementPanel(keyMang);

                case "Records Management" ->
                    new RecordsManagementPanel(
                        documents,
                        signatures,
                        activities,
                        eventPublisher
                    );

                default ->
                    createPlaceholder(page);
            };

            contentPanel.add(panel, page);
        }
    }

    public void showPage(String page) {
        cardLayout.show(contentPanel, page);
        if ("Records Management".equals(page)) {
            for (java.awt.Component component : contentPanel.getComponents()) {
                if (component instanceof RecordsManagementPanel records) {
                    records.refreshCurrentTab();
                }
            }
        }
    }

    /**
     * Creates a temporary panel for an unfinished feature.
     *
     * @param page the name of the screen
     * @return the placeholder panel
     */
    private JPanel createPlaceholder(String page) {

        JPanel panel = new JPanel(new BorderLayout());

        panel.setBackground(UITheme.BACKGROUND);
        panel.setBorder(BorderFactory.createEmptyBorder(
            24, 24, 24, 24
        ));

        JLabel title = new JLabel(page);
        title.setFont(UITheme.TITLE_FONT);
        title.setForeground(UITheme.TEXT);

        JLabel description = new JLabel(
            "This feature is currently under development.",
            SwingConstants.CENTER
        );

        description.setFont(UITheme.BODY_FONT);
        description.setForeground(UITheme.TEXT_SECONDARY);

        panel.add(title, BorderLayout.NORTH);
        panel.add(description, BorderLayout.CENTER);

        return panel;
    }
}