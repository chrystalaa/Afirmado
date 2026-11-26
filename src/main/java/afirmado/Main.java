package afirmado;

import afirmado.ui.MainFrame;
import afirmado.ui.UITheme;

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

            // Launch the main application window
            MainFrame mainFrame = new MainFrame();
            mainFrame.setVisible(true);
        });

    }
    
}
