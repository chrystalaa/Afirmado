package afirmado.ui.components.common;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JButton;
import java.awt.Cursor;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/**
 * Provides a rounded button with hover and press feedback.
 */
public class ModernButton extends JButton {
    private final Color normalBg;
    private final Color hoverBg;
    private final Color borderColor;
    private boolean hovered = false;

    public ModernButton(String text, Color normalBg, Color hoverBg, Color textColor, Color borderColor) {
        super(text);
        this.normalBg = normalBg;
        this.hoverBg = hoverBg;
        this.borderColor = borderColor;

        setForeground(textColor);
        setFont(new Font("SansSerif", Font.BOLD, 13));
        setContentAreaFilled(false);
        setFocusPainted(false);
        setBorderPainted(false);
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        // Mouse hover detection
        addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                hovered = true;
                repaint();
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hovered = false;
                repaint();
            }
        });
    }

    @Override
    // Paints rounded button background and border
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color fill = hovered ? hoverBg : normalBg;
        if (getModel().isPressed()) {
            fill = fill.darker();
        }

        g2.setColor(fill);
        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);

        g2.setColor(borderColor);
        g2.setStroke(new BasicStroke(1f));
        g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);

        g2.dispose();
        super.paintComponent(g);
    }
}
