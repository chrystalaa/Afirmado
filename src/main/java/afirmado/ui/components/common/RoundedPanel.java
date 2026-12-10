package afirmado.ui.components.common;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;
import java.awt.geom.RoundRectangle2D;

/**
 * Draws a rounded panel with an optional drop shadow.
 */
public class RoundedPanel extends JPanel {
    private final int radius;
    private final Color bgColor;
    private final Color borderColor;
    private final boolean shadow;

    public RoundedPanel(int radius, Color bgColor, Color borderColor, boolean shadow) {
        this.radius = radius;
        this.bgColor = bgColor;
        this.borderColor = borderColor;
        this.shadow = shadow;
        setOpaque(false);
    }

    @Override
    // Draws the rounded card surface, border, and shadow
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        int offset = shadow ? 3 : 0;
        if (shadow) {
            g2.setColor(new Color(15, 23, 42, 12));
            g2.fill(new RoundRectangle2D.Double(2, 4, getWidth() - 4, getHeight() - 4, radius, radius));
        }

        g2.setColor(bgColor);
        g2.fill(new RoundRectangle2D.Double(0, 0, getWidth() - offset, getHeight() - offset, radius, radius));

        g2.setColor(borderColor);
        g2.setStroke(new BasicStroke(1f));
        g2.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - offset - 1, getHeight() - offset - 1, radius, radius));

        g2.dispose();
        super.paintComponent(g);
    }
}
