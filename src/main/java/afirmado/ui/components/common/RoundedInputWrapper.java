package afirmado.ui.components.common;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;
import static afirmado.ui.components.common.FormStyle.*;

/**
 * Draws a rounded input border and displays focus feedback.
 */
public class RoundedInputWrapper extends JPanel {
    private final int radius;
    private boolean focused = false;

    public RoundedInputWrapper(int radius) {
        this.radius = radius;
        setOpaque(false);
    }

    // Updating focus state
    public void setFocused(boolean focused) {
        this.focused = focused;
        repaint();
    }

    @Override
    // Drawing the rounded background
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        g2.setColor(Color.WHITE);
        g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, radius, radius);

        g2.setColor(focused ? TEAL_PRIMARY : BORDER_SUBTLE);
        g2.setStroke(new BasicStroke(focused ? 1.8f : 1.1f));
        g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, radius, radius);

        g2.dispose();
        super.paintComponent(g);
    }
}
