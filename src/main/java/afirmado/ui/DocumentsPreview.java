
package afirmado.ui;

import afirmado.core.document.DocumentManagement;
import afirmado.persistence.repository.SqlDocumentRepository;
import afirmado.ui.panels.DocumentStoragePanel;

import javax.swing.JFrame;
import javax.swing.JOptionPane;
import javax.swing.SwingUtilities;

/**
 * Launches a standalone preview of the document storage panel using a separate preview
 * database.
 */
public class DocumentsPreview {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            try {
                UITheme.apply();

                DocumentManagement documents =
                        new DocumentManagement(
                                new SqlDocumentRepository("afirmado-preview.db")
                        );

                populateTestDocuments(documents);

                DocumentStoragePanel documentPanel =
                        new DocumentStoragePanel(documents);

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

        if (!documents.listDocuments().isEmpty()) {
            return;
        }

        documents.addDocument(new byte[1024]);
        documents.addDocument(new byte[512]);
        documents.addDocument(new byte[2048]);
        documents.addDocument(new byte[4096]);
    }
}
