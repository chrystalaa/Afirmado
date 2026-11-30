package afirmado.ui.panels;

import static org.junit.jupiter.api.Assertions.*;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

import javax.swing.*;
import java.awt.*;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.*;   // Callable, FutureTask, TimeUnit

/** Tests the verification form through its action buttons and visible status. */
class VerificationPanelTest {
    @TempDir 
    Path tempDir;

    private VerificationPanel panel;

    @BeforeEach 
    void setUp() throws Exception {
        panel = onEdt(VerificationPanel::new);
    }
    
    @Test 
    void testInitWithEmptyFieldsAndDefaultAlgorithm() throws Exception{
        onEdt(() -> {
            assertEquals("", field("documentField", JTextField.class).getText());
            assertEquals("", field("signatureField", JTextField.class).getText());
            assertEquals("", field("publicKeyField", JTextField.class).getText());
            assertEquals("SHA256withRSA", algorithmBox().getSelectedItem());
            assertEquals("No verification performed yet.", status());
            return null;
        });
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
     * Retrieves the signature algorithm selection component.
     */
    private JComboBox<?> algorithmBox() throws Exception {
        return field("algorithmBox", JComboBox.class);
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
