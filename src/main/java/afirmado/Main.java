package afirmado;

import afirmado.ui.MainFrame;
import afirmado.ui.UITheme;

import afirmado.core.document.DocumentManagement;
import afirmado.core.signature.ActivityManagement;

import afirmado.persistence.repository.DocumentRepository;
import afirmado.persistence.repository.ActivityRepository;

import afirmado.persistence.repository.SqlDocumentRepository;
import afirmado.persistence.repository.SqlActivityRepository;


import javax.swing.SwingUtilities;

/**
 * Main: Entry point of the Afirmado application.
 */

public class Main {
    public static void main(String[] args) {

        // 
        SwingUtilities.invokeLater(() -> {
            // Apply shared application styling
            UITheme.apply();

            // Initialize document repository
            DocumentRepository documentRepository =
                    new SqlDocumentRepository("afirmado.db");

            // Initialize document management
            DocumentManagement documentManagement =
                    new DocumentManagement(documentRepository);


            // Initialize activity repository
            ActivityRepository activityRepository =
                    new SqlActivityRepository("afirmado.db");

            // Initialize activity management
            ActivityManagement activityManagement =
                    new ActivityManagement(activityRepository);

            // Launch the main application window
            MainFrame mainFrame = new MainFrame(
                documentManagement,
                activityManagement
            );
            mainFrame.setVisible(true);
        });

    }
    
}
