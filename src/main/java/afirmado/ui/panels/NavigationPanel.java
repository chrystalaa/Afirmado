package afirmado.ui.panels;

import java.awt.*;
import java.net.URL;
import java.util.function.Consumer;
import javax.swing.*;

import afirmado.ui.UITheme;

/**
 * NavigationPanel: Provides sidebar navigation between the app's primary screens.
 */
public class NavigationPanel extends JPanel {
    
    private final ButtonGroup buttonGroup;

    public NavigationPanel(String[] pages, Consumer<String> onNavigate){

        this.buttonGroup = new ButtonGroup();

        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBackground(UITheme.PRIMARY);
        setPreferredSize(new Dimension(230, 0));

        setBorder(BorderFactory.createEmptyBorder(
                24, 16, 24, 16));

        // Application logo
        URL logoUrl = getClass().getResource("/images/afirmado-lettering.png");

        if (logoUrl != null) {

            Image originalLogo = new ImageIcon(logoUrl).getImage();

            int originalWidth = originalLogo.getWidth(null);
            int originalHeight = originalLogo.getHeight(null);

            // Desired display width
            int logoWidth = 200;

            // Calculate height while preserving the original aspect ratio
            int logoHeight = (int) Math.round(
                (double) logoWidth * originalHeight / originalWidth
            );

            JPanel logoPanel = new JPanel() {

                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(
                        RenderingHints.KEY_INTERPOLATION,
                        RenderingHints.VALUE_INTERPOLATION_BICUBIC
                    );
                    g2.setRenderingHint(
                        RenderingHints.KEY_RENDERING,
                        RenderingHints.VALUE_RENDER_QUALITY
                    );

                    // Center the logo within the panel
                    int x = (getWidth() - logoWidth) / 2;
                    int y = (getHeight() - logoHeight) / 2;

                    g2.drawImage(originalLogo, x, y, logoWidth, logoHeight, this);
                    g2.dispose();
                }
            };

            logoPanel.setOpaque(false);
            logoPanel.setAlignmentX(Component.LEFT_ALIGNMENT);
            logoPanel.setPreferredSize(new Dimension(logoWidth, logoHeight));
            logoPanel.setMaximumSize(new Dimension(Integer.MAX_VALUE, logoHeight));

            add(logoPanel);
            add(Box.createVerticalStrut(12));
        }

        // Application name
        JLabel title = new JLabel("AFIRMADO");
        title.setFont(UITheme.TITLE_FONT);
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel subtitleLabel = new JLabel("Digital Signature System");
        subtitleLabel.setFont(new Font("Segoe UI Semibold", Font.PLAIN, 13));
        subtitleLabel.setForeground(UITheme.TEXT_SECONDARY);

        subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitleLabel.setHorizontalAlignment(SwingConstants.CENTER);
        subtitleLabel.setMaximumSize(
            new Dimension(Integer.MAX_VALUE, subtitleLabel.getPreferredSize().height)
        );

        add(subtitleLabel);
        add(Box.createVerticalStrut(32));

        // Navigation buttons
        for (int i = 0; i < pages.length; i++) {

            JToggleButton button = createNavigationButton(pages[i], onNavigate);

            buttonGroup.add(button);
            add(button);

            if (i == 0) {
                button.setSelected(true);
            }

            add(Box.createVerticalStrut(8));
        }
        add(Box.createVerticalGlue());

        JLabel version = new JLabel("Version 1.0");
        version.setForeground(UITheme.TEXT_LIGHT);
        version.setAlignmentX(Component.LEFT_ALIGNMENT);

        add(version);
    }

    /**
     * Creates a navigation button for a specific screen.
     *
     * @param page the screen associated with the button
     * @param onNavigate the navigation callback
     * @return the configured navigation button
     */
    private JToggleButton createNavigationButton(
            String page,
            Consumer<String> onNavigate) {

        JToggleButton button = new JToggleButton(page);

        button.setFont(UITheme.BUTTON_FONT);
        button.setForeground(UITheme.TEXT_LIGHT);
        button.setBackground(UITheme.PRIMARY);

        button.setHorizontalAlignment(SwingConstants.LEFT);
        button.setContentAreaFilled(false);
        button.setOpaque(true);

        button.setMaximumSize(
                new Dimension(Integer.MAX_VALUE, 44));

        button.setAlignmentX(Component.LEFT_ALIGNMENT);
        button.setCursor(
                Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        button.setBorder(BorderFactory.createEmptyBorder(
                10, 12, 10, 12));

        // Update styling when selected or deselected
        button.addItemListener(event -> {
            if (button.isSelected()) {
                button.setBackground(UITheme.ACCENT);
                button.setForeground(Color.WHITE);
            } else {
                button.setBackground(UITheme.PRIMARY);
                button.setForeground(UITheme.TEXT_LIGHT);
            }
        });

        // Notify the application of the selected page
        button.addActionListener(event ->
                onNavigate.accept(page));

        return button;
    }
}
