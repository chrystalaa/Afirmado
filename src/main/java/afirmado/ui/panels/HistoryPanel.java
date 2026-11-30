
package afirmado.ui.panels;

import afirmado.core.document.DocumentManagement;
import afirmado.core.signature.ActivityManagement;
import afirmado.ui.UITheme;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JTabbedPane;
import javax.swing.SwingConstants;
import javax.swing.plaf.basic.BasicTabbedPaneUI;

import java.awt.BorderLayout;
import java.awt.Graphics;

public class HistoryPanel extends JPanel {

    private final DocumentPanel documentPanel;
    private final SignatureHistoryPanel signatureHistoryPanel;

    public HistoryPanel(
            DocumentManagement documents,
            ActivityManagement activities) {

        setLayout(new BorderLayout());
        setBackground(UITheme.BACKGROUND);

        // Initialize both panels.
        documentPanel = new DocumentPanel(documents);
        signatureHistoryPanel = new SignatureHistoryPanel(activities);

        // Create and style tabs.
        JTabbedPane tabs = new JTabbedPane(
            SwingConstants.TOP
        );

        tabs.setFont(UITheme.BUTTON_FONT);
        tabs.setBackground(UITheme.BACKGROUND);
        tabs.setForeground(UITheme.TEXT);
        tabs.setBorder(BorderFactory.createEmptyBorder());

        tabs.setUI(new BasicTabbedPaneUI() {

            @Override
            protected void installDefaults() {
                super.installDefaults();

                tabAreaInsets.left = UITheme.SPACING_MEDIUM;
                contentBorderInsets.set(1, 0, 0, 0);
            }

            @Override
            protected void paintTabBackground(
                    Graphics g,
                    int tabPlacement,
                    int tabIndex,
                    int x,
                    int y,
                    int w,
                    int h,
                    boolean isSelected) {

                g.setColor(
                    isSelected
                        ? UITheme.SURFACE
                        : UITheme.BACKGROUND
                );

                g.fillRect(x, y, w, h);
            }

            @Override
            protected void paintTabBorder(
                    Graphics g,
                    int tabPlacement,
                    int tabIndex,
                    int x,
                    int y,
                    int w,
                    int h,
                    boolean isSelected) {

                g.setColor(
                    isSelected
                        ? UITheme.ACCENT
                        : UITheme.BORDER
                );

                g.drawLine(x, y + h - 1, x + w, y + h - 1);
            }

            @Override
            protected void paintContentBorder(
                    Graphics g,
                    int tabPlacement,
                    int selectedIndex) {

                g.setColor(UITheme.BORDER);

                int x = 0;
                int y = calculateTabAreaHeight(
                    tabPlacement,
                    runCount,
                    maxTabHeight
                );

                g.drawLine(
                    x, y, tabs.getWidth(), y
                );
            }
        });

        tabs.addTab("Documents", documentPanel);
        tabs.addTab("Signature History", signatureHistoryPanel);

        add(tabs, BorderLayout.CENTER);
    }
}
