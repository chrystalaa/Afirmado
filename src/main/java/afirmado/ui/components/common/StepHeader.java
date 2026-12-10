package afirmado.ui.components.common;

import afirmado.ui.UITheme;
import static afirmado.ui.components.common.FormStyle.*;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

/**
 * Displays a numbered heading for a step in a multi-step form.
 */
public class StepHeader extends JPanel {
    public StepHeader(String stepNumber, String title) {
        super(new FlowLayout(FlowLayout.LEFT, 8, 0));
        setOpaque(false);

        RoundedPanel badge = new RoundedPanel(12, TEAL_BADGE_BG, TEAL_BADGE_BG, false);
        badge.setPreferredSize(new Dimension(22, 22));
        badge.setLayout(new GridBagLayout());
        JLabel num = new JLabel(stepNumber);
        num.setFont(new Font("SansSerif", Font.BOLD, 11));
        num.setForeground(TEAL_PRIMARY);
        badge.add(num);

        JLabel label = new JLabel(title);
        label.setFont(new Font("SansSerif", Font.BOLD, 13));
        label.setForeground(UITheme.TEXT);

        add(badge);
        add(label);
    }
}
