package afirmado.ui.components.signing;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;
import afirmado.ui.UITheme;
import afirmado.ui.components.common.RoundedPanel;
import static afirmado.ui.components.common.FormStyle.*;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.border.EmptyBorder;

/** Selectable algorithm card used by the signing form. */
public class AlgorithmCard extends JPanel {
    private boolean selected = false;       // being chosen
    private boolean hovered = false;        // mouse positioned over
    private final JLabel codeLbl;

    // reusable template for rsa or ecdsa
    public AlgorithmCard(String shortName, String fullName, String badgeText, String description) {
        setOpaque(false);
        setLayout(new BorderLayout(0, 8));
        setBorder(new EmptyBorder(14, 18, 14, 18));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JPanel topRow = new JPanel(new BorderLayout(8, 0));
        topRow.setOpaque(false);

        codeLbl = new JLabel(shortName);
        codeLbl.setFont(new Font("SansSerif", Font.BOLD, 17));
        codeLbl.setForeground(UITheme.TEXT);

        RoundedPanel pill = new RoundedPanel(10, new Color(241, 245, 249), new Color(226, 232, 240), false);
        pill.setLayout(new FlowLayout(FlowLayout.CENTER, 8, 2));
        JLabel pillLbl = new JLabel(badgeText);
        pillLbl.setFont(new Font("Monospaced", Font.BOLD, 11));
        pillLbl.setForeground(UITheme.TEXT_SECONDARY);
        pill.add(pillLbl);

        topRow.add(codeLbl, BorderLayout.WEST);
        topRow.add(pill, BorderLayout.EAST);

        JPanel bottomStack = new JPanel();
        bottomStack.setLayout(new BoxLayout(bottomStack, BoxLayout.Y_AXIS));
        bottomStack.setOpaque(false);

        JLabel subTitle = new JLabel(fullName);
        subTitle.setFont(new Font("SansSerif", Font.BOLD, 12));
        subTitle.setForeground(UITheme.TEXT);

        JLabel descLbl = new JLabel(description);
        descLbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
        descLbl.setForeground(UITheme.TEXT_SECONDARY);

        bottomStack.add(subTitle);
        bottomStack.add(Box.createVerticalStrut(3));
        bottomStack.add(descLbl);

        add(topRow, BorderLayout.NORTH);
        add(bottomStack, BorderLayout.SOUTH);

        // mouse detection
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

    // controls whether an algorithm card is selected
    public void setSelected(boolean selected) {
        this.selected = selected;
        codeLbl.setForeground(selected ? TEAL_PRIMARY : UITheme.TEXT);
        repaint();
    }

    @Override
    // controls the card's background and border
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color bg = selected ? TEAL_SOFT_BG : (hovered ? new Color(248, 250, 252) : Color.WHITE);
        g2.setColor(bg);
        g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 12, 12);

        g2.setColor(selected ? TEAL_PRIMARY : BORDER_SUBTLE);
        g2.setStroke(new BasicStroke(selected ? 2.0f : 1.1f));
        g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);

        g2.dispose();
        super.paintComponent(g);
    }
}
