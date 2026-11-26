package afirmado.ui.panels;

import afirmado.ui.UITheme;

import java.awt.*;
import java.util.function.Consumer;
import javax.swing.*;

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

        // Application name
        JLabel title = new JLabel("AFIRMADO");
        title.setFont(UITheme.TITLE_FONT);
        title.setForeground(Color.WHITE);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        add(title);

        JLabel subtitle = new JLabel("Digital Signature System");
        subtitle.setForeground(UITheme.TEXT_LIGHT);
        subtitle.setAlignmentX(Component.LEFT_ALIGNMENT);

        add(subtitle);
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
