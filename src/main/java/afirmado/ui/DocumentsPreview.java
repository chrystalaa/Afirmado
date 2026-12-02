
package afirmado.ui;

import afirmado.core.document.DocumentManagement;
import afirmado.persistence.repository.SqlDocumentRepository;
import afirmado.ui.panels.DocumentStoragePanel;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;
import javax.swing.JOptionPane;

// Runs the Documents screen independently for testing.
// Uses a separate database file.
public class DocumentsPreview {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            try {
                // Apply shared application styling.
                UITheme.apply();

                // Initialize a separate document repository.
                DocumentManagement documents =
                    new DocumentManagement(
                        new SqlDocumentRepository("afirmado-preview.db")
                    );

                // Insert dummy data if the database is empty.
                populateTestDocuments(documents);

                // Initialize Documents panel.
                DocumentStoragePanel documentPanel =
                    new DocumentStoragePanel(documents);

                // Configure preview window.
                JFrame frame = new JFrame("Documents Preview");
                frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
                frame.add(documentPanel);
                frame.setSize(900, 550);
                frame.setLocationRelativeTo(null);
                frame.setVisible(true);

            } catch (RuntimeException exception) {
                exception.printStackTrace();

                JOptionPane.showMessageDialog(
                    null,
                    "Unable to initialize Documents Preview:\n"
                        + exception.getMessage(),
                    "Preview Error",
                    JOptionPane.ERROR_MESSAGE
                );
            }
        });
    }

    private static void populateTestDocuments(
            DocumentManagement documents) {

        // Prevent duplicate test records.
        if (!documents.listDocuments().isEmpty()) {
            return;
        }

        // Unsigned documents.
        documents.addDocument(new byte[1024]);
        documents.addDocument(new byte[512]);

        // Signed documents with dummy signature bytes.
        documents.addDocument(
            new byte[2048],
            new byte[]{1, 2, 3, 4}
        );

        documents.addDocument(
            new byte[4096],
            new byte[]{5, 6, 7, 8}
        );
    }
}
