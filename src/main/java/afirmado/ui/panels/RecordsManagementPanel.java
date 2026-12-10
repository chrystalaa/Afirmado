
package afirmado.ui.panels;

import afirmado.audit.ActivityManagement;
import afirmado.core.document.DocumentManagement;
import afirmado.persistence.repository.SignatureRepository;
import afirmado.ui.UITheme;

import java.awt.BorderLayout;
import java.awt.Dimension;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;

/**
 * Groups the document, signature and audit history screens into a tabbed interface.
 */
public class RecordsManagementPanel extends JPanel {

    private final JTabbedPane tabbedPane;

    public RecordsManagementPanel(
            DocumentManagement documents,
            SignatureRepository signatures,
            ActivityManagement activities) {

        setLayout(new BorderLayout());

        setBackground(UITheme.BACKGROUND);

        tabbedPane = new JTabbedPane();

        // Add the three Records Management sections.
        tabbedPane.addTab(
            "Document Storage",
            new DocumentStoragePanel(documents)
        );

        tabbedPane.addTab(
            "Signature Storage",
            new SignatureStoragePanel(signatures)
        );

        tabbedPane.addTab(
            "Audit Logs",
            new AuditLogPanel(activities)
        );

        // Apply tab styling.
        styleTabs();

        add(tabbedPane, BorderLayout.CENTER);
    }

    // Applies consistent styling to the navigation tabs.
    private void styleTabs() {

        tabbedPane.setFont(UITheme.BUTTON_FONT);

        tabbedPane.setBackground(UITheme.BACKGROUND);
        tabbedPane.setForeground(UITheme.TEXT);

        tabbedPane.setOpaque(true);

        tabbedPane.setTabLayoutPolicy(
            JTabbedPane.WRAP_TAB_LAYOUT
        );

        tabbedPane.setBorder(
            BorderFactory.createEmptyBorder()
        );

        tabbedPane.setPreferredSize(
            new Dimension(0, 0)
        );

        tabbedPane.setFocusable(false);

        tabbedPane.addChangeListener(e -> {

            tabbedPane.repaint();
        });
    }
}
