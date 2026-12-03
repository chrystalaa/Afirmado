
package afirmado;

import afirmado.ui.MainFrame;
import afirmado.ui.UITheme;

import afirmado.core.document.DocumentManagement;
import afirmado.core.signature.ActivityManagement;

import afirmado.persistence.repository.DocumentRepository;
import afirmado.persistence.repository.SignatureRepository;
import afirmado.persistence.repository.ActivityRepository;

import afirmado.persistence.repository.SqlDocumentRepository;
import afirmado.persistence.repository.SqlSignatureRepository;
import afirmado.persistence.repository.SqlActivityRepository;

import javax.swing.SwingUtilities;

public class Main {

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            UITheme.apply();

            String databasePath = "afirmado.db";

            DocumentRepository documentRepository =
                new SqlDocumentRepository(databasePath);

            SignatureRepository signatureRepository =
                new SqlSignatureRepository(databasePath);

            DocumentManagement documentManagement =
                new DocumentManagement(
                    documentRepository,
                    signatureRepository
                );

            ActivityRepository activityRepository =
                new SqlActivityRepository(databasePath);

            ActivityManagement activityManagement =
                new ActivityManagement(activityRepository);

            MainFrame mainFrame = new MainFrame(
                documentManagement,
                activityManagement
            );

            mainFrame.setVisible(true);
        });
    }
}
