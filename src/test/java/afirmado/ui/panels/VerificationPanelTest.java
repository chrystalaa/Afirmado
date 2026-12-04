package afirmado.ui.panels;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

import afirmado.core.document.DocumentManagement;
import afirmado.core.verification.VerificationService;
import afirmado.core.verification.VerificationWorkflowService;
import afirmado.events.EventPublisher;
import afirmado.persistence.repository.SqlDocumentRepository;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.concurrent.*;   // Callable, FutureTask, TimeUnit

/** Tests the verification form through its action buttons and visible status. */
class VerificationPanelTest {
    @TempDir 
    Path tempDirectory;

    private VerificationPanel panel;
            
    @BeforeEach 
    void setUp() throws Exception {

        // initialize the shared event publisher
        EventPublisher eventPublisher = new EventPublisher();

        // initialize document management using a temporary database
        DocumentManagement documentManagement =
                new DocumentManagement(
                        new SqlDocumentRepository(
                                tempDirectory.resolve("test.db").toString()
                        ),
                        eventPublisher
                );

        // initialize cryptographic verification
        VerificationService verificationService =
                new VerificationService(eventPublisher);

        // initialize the verification workflow
        VerificationWorkflowService workflowService =
                new VerificationWorkflowService(
                        documentManagement,
                        verificationService
                );

        // initialize the panel on the Event Dispatch Thread
        panel = onEdt(() ->
                new VerificationPanel(
                        workflowService,
                        report -> {
                            // No report handling required for this test.
                        }
                )
        );
    }
    
    /**
     * Ensures that the verification form initially has
     * empty file fields and no selected key alias.
     */
    @Test 
    void testInitWithEmptyFieldsAndDefaultAlgorithm() throws Exception{
        onEdt(() -> {
            assertEquals("", field("documentField", JTextField.class).getText());
            assertEquals("", field("signatureField", JTextField.class).getText());
            assertNull(keyAliasBox().getSelectedItem());
            return null;
        });
    }

    /** Ensures that supported signature file extensions are accepted. */
    @Test
    void testAcceptValidSignatureExtension() {
        assertTrue(VerificationPanel.isSignatureFile(
                new File("document.sig")));

        assertTrue(VerificationPanel.isSignatureFile(
                new File("document.SIG")));

        assertTrue(VerificationPanel.isSignatureFile(
                new File("document.pdf.sig")));
    }

    /** Ensures that unsupported signature file extensions are rejected. */
    @Test
    void testRejectInvalidSignatureExtension() {
        assertFalse(VerificationPanel.isSignatureFile(
                new File("document.pdf")));

        assertFalse(VerificationPanel.isSignatureFile(
                new File("document.txt")));

        assertFalse(VerificationPanel.isSignatureFile(
                new File("document")));

        assertFalse(VerificationPanel.isSignatureFile(
                new File("document.sig.txt")));
    }


    // helper methods

    /**
     * Retrieves a private GUI component from VerificationPanel
     * using Java Reflection.
     */
    private <T> T field(String name, Class<T> type) throws Exception {
        Field member = VerificationPanel.class.getDeclaredField(name);

        member.setAccessible(true);

        return type.cast(member.get(panel));
    }

    /**
     * Retrieves the key alias selection component.
     */
    private JComboBox<?> keyAliasBox() throws Exception {
        return field("keyAliasBox", JComboBox.class);
    }

    /**
     * Retrieves the current verification status message.
     */
    private String status() throws Exception {
        return field("statusLabel", JLabel.class).getText();
    }
    
    /**
     * Executes a Swing operation on the Event Dispatch Thread and returns its result.
     */
    private static <T> T onEdt(Callable<T> action) throws Exception {
        if (SwingUtilities.isEventDispatchThread()) { return action.call(); }

        FutureTask<T> task = new FutureTask<>(action);

        SwingUtilities.invokeAndWait(task);

        return task.get();
    }



}
