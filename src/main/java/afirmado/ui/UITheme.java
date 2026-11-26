package afirmado.ui;

import java.awt.Color;
import java.awt.Font;
import javax.swing.*;

/**
 * UITheme: Defines the shared visual styling
 * and resuable component styles of Afirmado.
 */

public final class UITheme {

    // Brand colors
    public static final Color PRIMARY = new Color(27, 44, 66);
    public static final Color ACCENT = new Color(34, 107, 103);
    public static final Color BACKGROUND = new Color(243, 246, 250);
    public static final Color SURFACE = Color.WHITE;

     // Text colors
    public static final Color TEXT = new Color(23, 43, 64);
    public static final Color TEXT_SECONDARY = new Color(100, 116, 139);
    public static final Color TEXT_LIGHT = new Color(203, 213, 225);

    // Status colors
    public static final Color SUCCESS = new Color(22, 130, 83);
    public static final Color ERROR = new Color(185, 40, 40);
    public static final Color WARNING = new Color(180, 110, 20);

    // Border color
    public static final Color BORDER = new Color(221, 228, 236);

    // Typography
    public static final Font TITLE_FONT =
            new Font(Font.SANS_SERIF, Font.BOLD, 26);

    public static final Font HEADING_FONT =
            new Font(Font.SANS_SERIF, Font.BOLD, 18);

    public static final Font BODY_FONT =
            new Font(Font.SANS_SERIF, Font.PLAIN, 14);

    public static final Font BUTTON_FONT =
            new Font(Font.SANS_SERIF, Font.BOLD, 14);

    // Spacing
    public static final int SPACING_SMALL = 8;
    public static final int SPACING_MEDIUM = 16;
    public static final int SPACING_LARGE = 24;

    // Prevent instantiation
    private UITheme() {
    }

    /**
     * Applies common styling to Swing components.
     * Called during application initialization.
     */
    public static void apply() {
        UIManager.put("Panel.background", BACKGROUND);
        UIManager.put("Label.foreground", TEXT);
        UIManager.put("Label.font", BODY_FONT);

        UIManager.put("Button.font", BUTTON_FONT);
        UIManager.put("ToggleButton.font", BUTTON_FONT);

        UIManager.put("TextField.font", BODY_FONT);
        UIManager.put("PasswordField.font", BODY_FONT);
        UIManager.put("TextArea.font", BODY_FONT);
        UIManager.put("ComboBox.font", BODY_FONT);

        UIManager.put("Table.font", BODY_FONT);
        UIManager.put("TableHeader.font", BUTTON_FONT);
    }

    /**
     * Applies the primary action button style.
     *
     * @param button the button to style
     */
    public static void stylePrimaryButton(JButton button) {
        button.setBackground(ACCENT);
        button.setForeground(Color.WHITE);
        button.setFont(BUTTON_FONT);
        button.setOpaque(true);

        button.setBorder(BorderFactory.createEmptyBorder(
                12, 20, 12, 20));
    }
}
