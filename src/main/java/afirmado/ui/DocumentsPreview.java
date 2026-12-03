
package afirmado.ui;

import afirmado.core.document.DocumentManagement;
import afirmado.persistence.repository.SqlDocumentRepository;
import afirmado.persistence.repository.SqlSignatureRepository;
import afirmado.ui.panels.DocumentPanel;

import javax.swing.JFrame;
import javax.swing.SwingUtilities;

// runs the documents screen independently for testing
// uses a separate database file
public class DocumentsPreview {

    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {

            // apply shared application styling
            UITheme.apply();

            // initialize separate repositories
            String databasePath = "afirmado-preview.db";

            DocumentManagement documents =
                new DocumentManagement(
                    new SqlDocumentRepository(databasePath),
                    new SqlSignatureRepository(databasePath)
                );

            // insert dummy data if the database is empty
            populateTestDocuments(documents);

            // initialize documents panel
            DocumentPanel documentPanel =
                new DocumentPanel(documents);

            // configure preview window
            JFrame frame = new JFrame("Documents Preview");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.add(documentPanel);
            frame.setSize(900, 550);
            frame.setLocationRelativeTo(null);
            frame.setVisible(true);
        });
    }

    private static void populateTestDocuments(
            DocumentManagement documents) {

        // prevent duplicate test records
        if (!documents.listDocuments().isEmpty()) {
            return;
        }

        // add unsigned test documents
        documents.addDocument(new byte[1024]);
        documents.addDocument(new byte[512]);
        documents.addDocument(new byte[2048]);
        documents.addDocument(new byte[4096]);
    }
}
