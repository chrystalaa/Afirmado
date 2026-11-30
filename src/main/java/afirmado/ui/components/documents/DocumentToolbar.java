
package afirmado.ui.components.documents;

import afirmado.ui.UITheme;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JToolBar;
import javax.swing.BorderFactory;

import java.awt.Dimension;
import java.util.function.Consumer;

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
        setBackground(UITheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(
            UITheme.SPACING_SMALL,
            UITheme.SPACING_SMALL,
            UITheme.SPACING_SMALL,
            UITheme.SPACING_SMALL
        ));

        // Document filter dropdown
        JComboBox<Filter> filterBox =
            new JComboBox<>(Filter.values());

        filterBox.setFont(UITheme.BODY_FONT);
        filterBox.setBackground(UITheme.SURFACE);
        filterBox.setForeground(UITheme.TEXT);
        filterBox.setPreferredSize(new Dimension(180, 36));

        filterBox.addActionListener(e ->
            onFilterChanged.accept(
                (Filter) filterBox.getSelectedItem()
            )
        );

        // Refresh button
        JButton refreshButton = new JButton("Refresh");
        styleSecondaryButton(refreshButton);
        refreshButton.addActionListener(e -> onRefresh.run());

        // Delete button
        styleSecondaryButton(deleteButton);
        deleteButton.setEnabled(false);
        deleteButton.addActionListener(e -> onDelete.run());

        JLabel chooseLabel = new JLabel("Choose:");
        chooseLabel.setFont(UITheme.BODY_FONT);
        chooseLabel.setForeground(UITheme.TEXT);

        add(chooseLabel);
        add(filterBox);
        addSeparator();
        add(refreshButton);
        add(deleteButton);
    }

    private void styleSecondaryButton(JButton button) {
        button.setFont(UITheme.BUTTON_FONT);
        button.setForeground(UITheme.TEXT);
        button.setBackground(UITheme.SURFACE);
        button.setOpaque(true);
        button.setFocusPainted(false);
        button.setBorder(BorderFactory.createLineBorder(
            UITheme.BORDER
        ));
        button.setPreferredSize(new Dimension(100, 36));
    }

    public void setDeleteEnabled(boolean enabled) {
        deleteButton.setEnabled(enabled);
    }
}
