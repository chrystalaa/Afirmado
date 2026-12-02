
package afirmado.ui;

import afirmado.ui.panels.NavigationPanel;
import afirmado.ui.panels.VerificationPanel;
import afirmado.ui.panels.ReportPanel;
import afirmado.ui.panels.SigningPanel;
import afirmado.ui.panels.HistoryPanel;
import afirmado.ui.panels.KeyManagementPanel;
import afirmado.core.document.DocumentManagement;
import afirmado.core.signature.ActivityManagement;

import afirmado.events.EventPublisher;

import java.awt.BorderLayout;
import java.awt.CardLayout;
import java.awt.Dimension;

import javax.swing.BorderFactory;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;


/**
 * MainFrame: Serves as the primary application window
 * and manages navigation between feature panels.
 */
public class MainFrame extends JFrame {

    private final CardLayout cardLayout;
    private final JPanel contentPanel;
    private final NavigationPanel navigationPanel;

    private final EventPublisher eventPublisher;
    private final DocumentManagement documents;
    private final ActivityManagement activities;

    // available application screens
    private static final String[] PAGES = {
        "Sign Document",
        "Verify Signature",
        "Key Management",
        "Reports",
        "History",
        "Audit Logs"
    };

    public MainFrame(
            EventPublisher eventPublisher,
            DocumentManagement documents,
            ActivityManagement activities) {

        this.eventPublisher = eventPublisher;
        this.documents = documents;
        this.activities = activities;
        

        // window configuration
        setTitle("Afirmado");
        setSize(1200, 800);
        setMinimumSize(new Dimension(900, 600));
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        setLayout(new BorderLayout());

        // screen container
        cardLayout = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(UITheme.BACKGROUND);

        // initialize navigation
        navigationPanel = new NavigationPanel(
            PAGES,
            this::showPage
        );

        // register application screens
        initializePanels();

        // register application event observers
        initializeObservers();

        // assemble main window
        add(navigationPanel, BorderLayout.WEST);
        add(contentPanel, BorderLayout.CENTER);

        // display initial screen
        showPage(PAGES[0]);
    }

    /**
     * Registers the application's feature panels.
     */
    private void initializePanels() {

        for (String page : PAGES) {

            JPanel panel = switch (page) {

                case "Sign Document" -> new SigningPanel();
                case "Verify Signature" -> new VerificationPanel();
                case "Reports" -> new ReportPanel();
                case "History" -> new HistoryPanel(documents, activities);
                case "Key Management" -> new KeyManagementPanel();
                default -> createPlaceholder(page);
            };

            contentPanel.add(panel, page);
        }
    }

    /**
     * Displays the selected application screen.
     *
     * @param page the name of the screen to display
     */
    public void showPage(String page) {
        cardLayout.show(contentPanel, page);
    }

    /**
     * Creates a temporary panel for an unfinished feature.
     *
     * @param page the screen name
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

    /**
     * Registers application-level event observers.
     */
    private void initializeObservers() {
        eventPublisher.addListener(event -> {
            System.out.println("Application event received: " + event);
        });
    }
}
