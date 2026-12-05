package afirmado.exceptions.keymanagement;

import javax.swing.*;
import javax.swing.border.EmptyBorder;

import afirmado.core.keymanagement.KeyManagementService;

import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.security.PrivateKey;
import java.util.Arrays;

/**
 * Login popup UI only. Drawn over an owner component with PopupFactory
 * (no new window). All logic lives in the placeholder listeners below.
 */
public class LoginPopup {

    private final Component owner;
    private final JPanel card = new JPanel(new GridBagLayout());
    private final JTextField userField = new JTextField(16);
    private final JTextField algoField = new JTextField(16);
    private final JPasswordField passField = new JPasswordField(16);
    private final JLabel statusLabel = new JLabel(" ");
    private final JButton loginBtn = new JButton("Login");
    private final JButton cancelBtn = new JButton("Cancel");

    private KeyManagementService keyMang;

    private Popup popup;

    public LoginPopup(Component owner, String username, String algo, KeyManagementService keyMang) {
        this.owner = owner;
        this.keyMang = keyMang;

        userField.setEditable(false);
        algoField.setEditable(false);
        setUsername(username);
        setAlgo(algo);
        buildCard();
        wireListeners();
    }

    // ------------------------------------------------------------------ UI

    private void buildCard() {
        card.setBackground(Color.WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(new Color(160, 160, 160)),
                new EmptyBorder(20, 24, 20, 24)));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx = 0; c.gridy = 0;
        card.add(new JLabel("Username:"), c);
        c.gridx = 1;
        card.add(userField, c);

        c.gridx = 0; c.gridy = 1;
        card.add(new JLabel("Algorithm:"), c);
        c.gridx = 1;
        card.add(algoField, c);

        c.gridx = 0; c.gridy = 2;
        card.add(new JLabel("Password:"), c);
        c.gridx = 1;
        card.add(passField, c);


        c.gridx = 0; c.gridy = 3; c.gridwidth = 2;
        card.add(statusLabel, c);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancelBtn);
        buttons.add(loginBtn);
        c.gridy = 4;
        card.add(buttons, c);
    }

    /**LISTENERS */

    private void wireListeners() {
        ActionListener loginAction = e -> onLogin();

        // One listener for every "submit" trigger
        for (JTextField f : new JTextField[] { userField, passField, algoField }) {
            f.addActionListener(loginAction);
        }
        loginBtn.addActionListener(loginAction);
        cancelBtn.addActionListener(e -> onCancel());

        // Escape -> cancel (InputMap maps the key to the name, ActionMap maps the name to the action)
        card.getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW)
            .put(KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), "cancel");
        card.getActionMap().put("cancel", new AbstractAction() {
            @Override public void actionPerformed(ActionEvent e) { onCancel(); }
        });
    }

    private void onLogin() {
        String username = userField.getText().trim();
        String algo = algoField.getText().trim();
        char[] password = passField.getPassword();

        setStatus("Logging in...", false);
        try {
            PrivateKey privKey = keyMang.getPrivateKey(username, password, algo);
            // TODO: store/use privKey (e.g. setKey(privKey))
            setStatus("Login successful", false);
            System.out.println(privKey);
            close();
        } catch (IOException | GeneralSecurityException e) {
            setStatus("Invalid username, password, or algorithm", true);
        } finally {
            Arrays.fill(password, '\0');   // always clear, success or failure
            passField.setText("");
        }
    }

    private void onCancel() {

        // TODO: any cleanup / callbacks before closing
        close();
    }


    // Set username based on key alias
    public void setUsername(String username) {
        userField.setText(username == null ? "" : username);
    }

    public void setAlgo(String algo) {
        algoField.setText(algo == null ? "" : algo);
    }

    /** Updates the status label. Red when isError is true. */
    public void setStatus(String message, boolean isError) {
        statusLabel.setForeground(isError ? new Color(190, 30, 30) : new Color(60, 60, 60));
        statusLabel.setText(message == null || message.isEmpty() ? " " : message);
    }

    /** Shows the popup centered over the owner component. */
    public void open() {
        if (popup != null) return;

        passField.setText("");
        setStatus("Editing key details requires verification.", false);

        Dimension size = card.getPreferredSize();
        Point p = owner.getLocationOnScreen();           // popup coords are screen coords
        int x = p.x + (owner.getWidth() - size.width) / 2;
        int y = p.y + (owner.getHeight() - size.height) / 2;

        popup = PopupFactory.getSharedInstance().getPopup(owner, card, x, y);
        popup.show();
        SwingUtilities.invokeLater(passField::requestFocusInWindow);
    }

    public void close() {
        if (popup != null) {
            popup.hide();
            popup = null;
        }
    }
}