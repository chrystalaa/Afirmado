package afirmado.ui.components.keymanagement;

import afirmado.core.keymanagement.KeyManagementService;

import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionListener;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Arrays;
import java.util.function.Consumer;

/**
 * Prompts for a key password and verifies private-key access before continuing with
 * key-management actions.
 */
public class LoginPanel extends JPanel {

    public record LoginResult(String username, String algo, char[] password) {}

    private final JTextField userField = new JTextField(16);
    private final JTextField algoField = new JTextField(16);
    private final JPasswordField passField = new JPasswordField(16);
    private final JLabel statusLabel = new JLabel(" ");
    private final JButton loginBtn = new JButton("Login");
    private final JButton cancelBtn = new JButton("Cancel");

    private final KeyManagementService keyMang;
    private final KeyActionPopup popup;
    private final Consumer<LoginResult> onSuccess;

    public LoginPanel(String username, String algo, KeyManagementService keyMang,
                      KeyActionPopup popup, Consumer<LoginResult> onSuccess) {
        super(new GridBagLayout());
        this.keyMang = keyMang;
        this.popup = popup;
        this.onSuccess = onSuccess;

        setOpaque(false);
        userField.setEditable(false);
        algoField.setEditable(false);
        userField.setText(username == null ? "" : username);
        algoField.setText(algo == null ? "" : algo);

        buildUI();
        wireListeners();
        setStatus("Editing key details requires verification.", false);

        SwingUtilities.invokeLater(passField::requestFocusInWindow);
    }

    private void buildUI() {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(5, 5, 5, 5);
        c.fill = GridBagConstraints.HORIZONTAL;

        c.gridx = 0; c.gridy = 0;
        add(new JLabel("Username:"), c);
        c.gridx = 1;
        add(userField, c);

        c.gridx = 0; c.gridy = 1;
        add(new JLabel("Algorithm:"), c);
        c.gridx = 1;
        add(algoField, c);

        c.gridx = 0; c.gridy = 2;
        add(new JLabel("Password:"), c);
        c.gridx = 1;
        add(passField, c);

        c.gridx = 0; c.gridy = 3; c.gridwidth = 2;
        add(statusLabel, c);

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(cancelBtn);
        buttons.add(loginBtn);
        c.gridy = 4;
        add(buttons, c);
    }

    private void wireListeners() {
        ActionListener loginAction = e -> onLogin();
        for (JTextField f : new JTextField[]{userField, passField, algoField}) {
            f.addActionListener(loginAction);
        }
        loginBtn.addActionListener(loginAction);
        cancelBtn.addActionListener(e -> onCancel());
    }

    private void onLogin() {
        String username = userField.getText().trim();
        String algo = algoField.getText().trim();
        char[] password = passField.getPassword();

        setStatus("Authenticating...", false);
        try {
            keyMang.getPrivateKey(username, password);
            setStatus("Login successful", false);
            onSuccess.accept(new LoginResult(username, algo, password.clone()));
        } catch (IOException | GeneralSecurityException e) {
            setStatus("Invalid password or malformed key.", true);
        } finally {
            Arrays.fill(password, '\0');
            passField.setText("");
        }
    }

    private void onCancel() {
        popup.close();
    }

    public void setStatus(String message, boolean isError) {
        statusLabel.setForeground(isError ? new Color(190, 30, 30) : new Color(60, 60, 60));
        statusLabel.setText(message == null || message.isEmpty() ? " " : message);
    }
}
