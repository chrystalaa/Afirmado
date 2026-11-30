
package afirmado.ui.components.documents;

import afirmado.core.document.Document;
import afirmado.core.document.StoredDocument;
import afirmado.ui.UITheme;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import java.awt.BorderLayout;
import java.awt.Desktop;
import java.awt.Font;
import java.awt.GridLayout;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public class DocumentDetailsPanel extends JPanel {

    private static final String EMPTY = "-";

    private final List<JLabel> valueLabels = new ArrayList<>();

    private final JLabel idValue = new JLabel();
    private final JLabel statusValue = new JLabel();
    private final JLabel createdValue = new JLabel();
    private final JLabel contentValue = new JLabel();
    private final JLabel signatureValue = new JLabel();

    private final JButton openButton = new JButton("Open Document");

    private StoredDocument selectedDocument;

    public DocumentDetailsPanel() {

        setLayout(new BorderLayout(
            UITheme.SPACING_SMALL,
            UITheme.SPACING_MEDIUM
        ));

        setBackground(UITheme.SURFACE);

        setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UITheme.BORDER),
            BorderFactory.createEmptyBorder(
                UITheme.SPACING_MEDIUM,
                UITheme.SPACING_MEDIUM,
                UITheme.SPACING_MEDIUM,
                UITheme.SPACING_MEDIUM
            )
        ));

        // Document information
        JPanel grid = new JPanel(
            new GridLayout(0, 2, 8, 14)
        );

        grid.setBackground(UITheme.SURFACE);

        addRow(grid, "ID", idValue);
        addRow(grid, "Status", statusValue);
        addRow(grid, "Created", createdValue);
        addRow(grid, "Content size", contentValue);
        addRow(grid, "Signature size", signatureValue);

        // Open document button
        openButton.setEnabled(false);
        UITheme.stylePrimaryButton(openButton);

        openButton.addActionListener(e -> openDocument());

        add(grid, BorderLayout.NORTH);
        add(openButton, BorderLayout.SOUTH);

        clear();
    }

    private void addRow(
            JPanel grid,
            String name,
            JLabel value) {

        JLabel label = new JLabel(name);

        label.setFont(UITheme.BODY_FONT.deriveFont(Font.BOLD));
        label.setForeground(UITheme.TEXT_SECONDARY);

        value.setFont(UITheme.BODY_FONT);
        value.setForeground(UITheme.TEXT);

        valueLabels.add(value);

        grid.add(label);
        grid.add(value);
    }

    // Displays the selected document's information.
    public void showDocument(StoredDocument stored) {

        selectedDocument = stored;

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
                .map(s -> s.length + " bytes")
                .orElse(EMPTY)
        );

        openButton.setEnabled(true);
    }

    // Clears the displayed information.
    public void clear() {

        selectedDocument = null;

        valueLabels.forEach(label -> label.setText(EMPTY));

        statusValue.setForeground(UITheme.TEXT);

        openButton.setEnabled(false);
    }

    // Opens the selected document using the system's default application.
    private void openDocument() {

        if (selectedDocument == null) {
            return;
        }

        Path temporaryFile = null;

        try {

            // Creates a temporary file containing the stored document.
            temporaryFile = Files.createTempFile(
                "afirmado-document-",
                ".tmp"
            );

            Files.write(
                temporaryFile,
                selectedDocument.document().getContent()
            );

            if (Desktop.isDesktopSupported()
                    && Desktop.getDesktop().isSupported(
                        Desktop.Action.OPEN)) {

                Desktop.getDesktop().open(
                    temporaryFile.toFile()
                );

            } else {

                JOptionPane.showMessageDialog(
                    this,
                    "Opening documents is not supported on this system.",
                    "Open Document",
                    JOptionPane.WARNING_MESSAGE
                );
            }

        } catch (IOException e) {

            JOptionPane.showMessageDialog(
                this,
                "Could not open document: " + e.getMessage(),
                "Document Error",
                JOptionPane.ERROR_MESSAGE
            );
        }
    }
}
