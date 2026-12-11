package afirmado.ui.components.keymanagement;

import javax.swing.*;
import javax.swing.border.EmptyBorder;
import java.awt.*;

/**
 * Reusable card popup container drawn over an owner component.
 * Closes strictly via explicit button callbacks (e.g., Cancel/Done).
 */
public class KeyActionPopup {

    private final Component owner;
    private final JPanel wrapper = new JPanel(new BorderLayout());
    private Popup popup;

    public KeyActionPopup(Component owner) {
        this.owner = owner;
        wrapper.setBackground(Color.WHITE);
        wrapper.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(160, 160, 160)),
                new EmptyBorder(20, 24, 20, 24)));
    }

    /**
     * Displays or swaps the content panel inside the popup and centers it over the owner.
     *
     * @param content the component to display in the popup
     */
    public void showContent(JComponent content) {
        wrapper.removeAll();
        wrapper.add(content, BorderLayout.CENTER);
        wrapper.revalidate();
        wrapper.repaint();

        if (popup != null) {
            popup.hide();
        }

        Dimension size = wrapper.getPreferredSize();
        Point p = owner.getLocationOnScreen();
        int x = p.x + (owner.getWidth() - size.width) / 2;
        int y = p.y + (owner.getHeight() - size.height) / 2;

        popup = PopupFactory.getSharedInstance().getPopup(owner, wrapper, x, y);
        popup.show();
    }

    public void close() {
        if (popup != null) {
            popup.hide();
            popup = null;
        }
    }
}
