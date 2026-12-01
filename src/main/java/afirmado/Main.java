package afirmado;

import afirmado.ui.MainFrame;
import afirmado.ui.UITheme;

import afirmado.core.document.DocumentManagement;
import afirmado.core.signature.ActivityManagement;

import afirmado.persistence.repository.DocumentRepository;
import afirmado.persistence.repository.ActivityRepository;
import afirmado.persistence.repository.SqlDocumentRepository;
import afirmado.persistence.repository.SqlActivityRepository;

import afirmado.events.EventPublisher;

import javax.swing.SwingUtilities;

/**
 * Main: Entry point of the Afirmado application.
 */

public class Main {
    public static void main(String[] args) {

        SwingUtilities.invokeLater(() -> {
            // apply shared application styling
            UITheme.apply();

            // initialize shared app event publisher
            EventPublisher eventPublisher = new EventPublisher();

            // initialize document repository
            DocumentRepository documentRepository = new SqlDocumentRepository("afirmado.db");

            // initialize document management
            DocumentManagement documentManagement = new DocumentManagement(documentRepository);


            // initialize activity repository
            ActivityRepository activityRepository = new SqlActivityRepository("afirmado.db");

            // initialize activity management
            ActivityManagement activityManagement = new ActivityManagement(activityRepository);

            // Launch the main application window
            MainFrame mainFrame = new MainFrame(
                eventPublisher,
                documentManagement,
                activityManagement
            );
            mainFrame.setVisible(true);
        });

    }
    
}
