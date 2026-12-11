package afirmado.ui.components.documents;

import afirmado.core.document.Document;
import afirmado.core.document.DocumentStatus;
import afirmado.core.document.StoredDocument;
import afirmado.core.signature.SignatureRecord;
import java.util.List;
import afirmado.ui.UITheme;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridLayout;

/**
 * Displays metadata and status for a selected stored document.
 */
public class DocumentDetailsPanel extends JPanel {

    private static final String EMPTY = "-";

    private final JLabel idValue = new JLabel();
    private final JLabel filenameValue = new JLabel();
    private final JLabel statusValue = new JLabel();
    private final JLabel createdValue = new JLabel();
    private final JLabel contentValue = new JLabel();
    private final JLabel signatureValue = new JLabel();

    public DocumentDetailsPanel() {
        setLayout(new BorderLayout(0, UITheme.SPACING_MEDIUM));
        setBackground(UITheme.SURFACE);

        setBorder(BorderFactory.createEmptyBorder(
                UITheme.SPACING_MEDIUM,
                UITheme.SPACING_MEDIUM,
                UITheme.SPACING_MEDIUM,
                UITheme.SPACING_MEDIUM
        ));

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

        JPanel grid = new JPanel(new GridLayout(6, 2, 16, 18));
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
        addRow(grid, "Original File Name", filenameValue);
        addRow(grid, "Status", statusValue);
        addRow(grid, "Date Created", createdValue);
        addRow(grid, "Content Size", contentValue);
        addRow(grid, "Total Signature Size", signatureValue);

        add(header, BorderLayout.NORTH);
        add(grid, BorderLayout.CENTER);

        clear();
    }

    private void addRow(JPanel grid, String name, JLabel value) {
        JLabel label = new JLabel(name);
        label.setFont(UITheme.BODY_FONT.deriveFont(Font.BOLD));
        label.setForeground(UITheme.TEXT_SECONDARY);

        value.setFont(UITheme.BODY_FONT);
        value.setForeground(UITheme.TEXT);
        value.setHorizontalAlignment(SwingConstants.RIGHT);

        grid.add(label);
        grid.add(value);
    }

    public void showDocument(StoredDocument stored) {
        showDocument(stored, List.of());
    }

    public void showDocument(StoredDocument stored, List<SignatureRecord> signatures) {
        if (stored == null) {
            clear();
            return;
        }

        Document document = stored.document();

        idValue.setText(String.valueOf(stored.id()));
        filenameValue.putClientProperty("html.disable", Boolean.TRUE);
        filenameValue.setText(document.getOriginalName().orElse("Name unavailable"));

        DocumentStatus status = signatures.isEmpty() ? document.getStatus()
                : DocumentStatus.READY_FOR_VERIFICATION;
        statusValue.setText(StatusStyle.label(status));
        statusValue.setForeground(StatusStyle.color(status));

        createdValue.setText(
                document.getCreatedAt().format(StatusStyle.DATE_TIME)
        );

        contentValue.setText(document.getContent().length + " bytes");

        signatureValue.setText(signatures.isEmpty()
                ? document.getSignature().map(signature -> signature.length + " bytes").orElse(EMPTY)
                : signatures.stream().mapToLong(record -> record.signature().length).sum() + " bytes");
    }

    public void clear() {
        idValue.setText(EMPTY);
        filenameValue.setText(EMPTY);
        statusValue.setText(EMPTY);
        createdValue.setText(EMPTY);
        contentValue.setText(EMPTY);
        signatureValue.setText(EMPTY);

        statusValue.setForeground(UITheme.TEXT);
    }
}
