
package afirmado.ui.components.documents;

import afirmado.ui.UITheme;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JToolBar;
import javax.swing.BorderFactory;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Insets;
import java.util.function.Consumer;

/**
 * Provides document filtering, refresh and deletion controls.
 */
public class DocumentToolbar extends JToolBar {

    // Determines which group of documents the table displays.
    public enum Filter {
        ALL("All Documents"),
        READY_FOR_SIGNING("Without Signature"),
        READY_FOR_VERIFICATION("With Signature");

        private final String label;

        Filter(String label) {
            this.label = label;
        }

        @Override
        public String toString() {
            return label;
        }
    }

    private final JButton deleteButton = new JButton("Delete");

    public DocumentToolbar(
            Runnable onRefresh,
            Runnable onDelete,
            Consumer<Filter> onFilterChanged) {

        setFloatable(false);
        setRollover(false);

        setLayout(new java.awt.FlowLayout(
            java.awt.FlowLayout.LEFT,
            UITheme.SPACING_MEDIUM,
            UITheme.SPACING_SMALL
        ));

        setBackground(UITheme.SURFACE);

        setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(
                0, 0, 1, 0, UITheme.BORDER
            ),
            BorderFactory.createEmptyBorder(
                UITheme.SPACING_SMALL,
                UITheme.SPACING_MEDIUM,
                UITheme.SPACING_SMALL,
                UITheme.SPACING_MEDIUM
            )
        ));

        // Section label
        JLabel titleLabel = new JLabel("Documents");
        titleLabel.setFont(UITheme.BUTTON_FONT);
        titleLabel.setForeground(UITheme.TEXT);

        // Filter label
        JLabel filterLabel = new JLabel("Filter:");
        filterLabel.setFont(UITheme.BODY_FONT);
        filterLabel.setForeground(UITheme.TEXT_SECONDARY);

        // Document filter dropdown
        JComboBox<Filter> filterBox =
            new JComboBox<>(Filter.values());

        filterBox.setFont(UITheme.BODY_FONT);
        filterBox.setBackground(UITheme.SURFACE);
        filterBox.setForeground(UITheme.TEXT);
        filterBox.setPreferredSize(new Dimension(190, 38));
        filterBox.setFocusable(false);

        filterBox.addActionListener(e -> {
            Filter selected = (Filter) filterBox.getSelectedItem();

            if (selected != null) {
                onFilterChanged.accept(selected);
            }
        });

        // Refresh button
        JButton refreshButton = new JButton("Refresh");
        stylePrimaryButton(refreshButton);
        refreshButton.addActionListener(e -> onRefresh.run());

        // Delete button
        styleDeleteButton(deleteButton);
        deleteButton.setEnabled(false);
        deleteButton.addActionListener(e -> onDelete.run());

        add(titleLabel);
        addSeparator(new Dimension(UITheme.SPACING_MEDIUM, 1));
        add(filterLabel);
        add(filterBox);
        addSeparator(new Dimension(UITheme.SPACING_MEDIUM, 1));
        add(refreshButton);
        add(deleteButton);
    }

    /**
     * Styles the primary action button.
     */
    private void stylePrimaryButton(JButton button) {

        button.setFont(UITheme.BUTTON_FONT);
        button.setForeground(Color.WHITE);
        button.setBackground(UITheme.ACCENT);
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setBorderPainted(false);

        button.setCursor(
            new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR)
        );

        button.setMargin(new Insets(8, 16, 8, 16));
        button.setPreferredSize(new Dimension(105, 38));
    }

    /**
     * Styles the destructive action button.
     */
    private void styleDeleteButton(JButton button) {

        button.setFont(UITheme.BUTTON_FONT);
        button.setForeground(UITheme.ERROR);
        button.setBackground(UITheme.SURFACE);
        button.setOpaque(true);
        button.setFocusPainted(false);

        button.setBorder(
            BorderFactory.createLineBorder(UITheme.BORDER)
        );

        button.setCursor(
            new java.awt.Cursor(java.awt.Cursor.HAND_CURSOR)
        );

        button.setMargin(new Insets(8, 16, 8, 16));
        button.setPreferredSize(new Dimension(100, 38));

    }

    /**
     * Enables or disables the Delete button.
     *
     * @param enabled whether the action is enabled
     */
    public void setDeleteEnabled(boolean enabled) {
        deleteButton.setEnabled(enabled);
    }
}
