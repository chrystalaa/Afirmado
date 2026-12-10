package afirmado.ui.components.common;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;

/**
 * Displays a small status indicator with an adjustable color.
 */
public class StatusDot extends JPanel {
    private Color color;

    public StatusDot(Color initialColor) {
        this.color = initialColor;
        setOpaque(false);
        setPreferredSize(new Dimension(10, 10));
    }

    // Updates dot color and repaints
    public void setColor(Color color) {
        this.color = color;
        repaint();
    }

    @Override
    // Draws outer halo and inner solid circle
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 55));
        g2.fillOval(0, 0, 10, 10);
        g2.setColor(color);
        g2.fillOval(2, 2, 6, 6);
        g2.dispose();
    }
}
