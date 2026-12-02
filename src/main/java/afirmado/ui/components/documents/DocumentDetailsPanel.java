
package afirmado.ui.components.documents;

import afirmado.core.document.Document;
import afirmado.core.document.StoredDocument;
import afirmado.ui.UITheme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;

public class DocumentDetailsPanel extends JPanel {

    private static final String EMPTY = "-";

    private final JLabel idValue = new JLabel();
    private final JLabel statusValue = new JLabel();
    private final JLabel createdValue = new JLabel();
    private final JLabel contentValue = new JLabel();
    private final JLabel signatureValue = new JLabel();

    public DocumentDetailsPanel() {

        setLayout(new BorderLayout(
            0,
            UITheme.SPACING_MEDIUM
        ));

        setBackground(UITheme.SURFACE);

        setBorder(BorderFactory.createEmptyBorder(
            UITheme.SPACING_MEDIUM,
            UITheme.SPACING_MEDIUM,
            UITheme.SPACING_MEDIUM,
            UITheme.SPACING_MEDIUM
        ));

        // Dialog heading
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(UITheme.SURFACE);

        JLabel title = new JLabel("Document Details");
        title.setFont(UITheme.TITLE_FONT);
        title.setForeground(UITheme.PRIMARY);

        JLabel subtitle = new JLabel(
            "Information about the selected document"
        );
        subtitle.setFont(UITheme.BODY_FONT);
        subtitle.setForeground(UITheme.TEXT_SECONDARY);

        header.add(title, BorderLayout.NORTH);
        header.add(subtitle, BorderLayout.SOUTH);

        // Document information
        JPanel grid = new JPanel(
            new GridLayout(5, 2, 16, 18)
        );

        grid.setBackground(UITheme.SURFACE);

        grid.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createMatteBorder(
                1, 0, 0, 0, UITheme.BORDER
            ),
            BorderFactory.createEmptyBorder(
                UITheme.SPACING_MEDIUM,
                0,
                UITheme.SPACING_MEDIUM,
                0
            )
        ));

        addRow(grid, "Document ID", idValue);
        addRow(grid, "Status", statusValue);
        addRow(grid, "Date Created", createdValue);
        addRow(grid, "Content Size", contentValue);
        addRow(grid, "Signature Size", signatureValue);

        add(header, BorderLayout.NORTH);
        add(grid, BorderLayout.CENTER);

        clear();
    }

    // Adds a label and its corresponding value.
    private void addRow(
            JPanel grid,
            String name,
            JLabel value) {

        JLabel label = new JLabel(name);

        label.setFont(
            UITheme.BODY_FONT.deriveFont(Font.BOLD)
        );
        label.setForeground(UITheme.TEXT_SECONDARY);

        value.setFont(UITheme.BODY_FONT);
        value.setForeground(UITheme.TEXT);
        value.setHorizontalAlignment(SwingConstants.RIGHT);

        grid.add(label);
        grid.add(value);
    }

    // Displays the selected document's information.
    public void showDocument(StoredDocument stored) {

        if (stored == null) {
            clear();
            return;
        }

        Document document = stored.document();

        idValue.setText(String.valueOf(stored.id()));

        statusValue.setText(
            StatusStyle.label(document.getStatus())
        );

        statusValue.setForeground(
            StatusStyle.color(document.getStatus())
        );

        createdValue.setText(
            document.getCreatedAt().format(StatusStyle.DATE_TIME)
        );

        contentValue.setText(
            document.getContent().length + " bytes"
        );

        signatureValue.setText(
            document.getSignature()
                .map(signature -> signature.length + " bytes")
                .orElse(EMPTY)
        );
    }

    // Clears the displayed information.
    public void clear() {

        idValue.setText(EMPTY);
        statusValue.setText(EMPTY);
        createdValue.setText(EMPTY);
        contentValue.setText(EMPTY);
        signatureValue.setText(EMPTY);

        statusValue.setForeground(UITheme.TEXT);
    }
}
