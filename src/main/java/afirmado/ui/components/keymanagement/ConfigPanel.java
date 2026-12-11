package afirmado.ui.components.keymanagement;

import afirmado.core.keymanagement.KeyManagementService;
import afirmado.ui.UITheme;

import javax.swing.*;
import java.awt.*;
import java.io.IOException;
import java.security.GeneralSecurityException;
import java.util.Arrays;

/**
 * Provides controls for renaming, changing the password of and deleting a selected key
 * pair.
 */
public class ConfigPanel extends JPanel {

    private String keyId;
    private final String algo;
    private char[] password;
    private final KeyManagementService keyMang;
    private final KeyActionPopup popup;
    private final KeyTable keyTable;
    private static JLabel statusText;

    public ConfigPanel(String keyId, String algo, char[] password, KeyManagementService keyMang, KeyActionPopup popup, KeyTable keyTable) {
        super(new GridBagLayout());
        this.keyId = keyId;
        this.algo = algo;
        this.password = password;
        this.keyMang = keyMang;
        this.popup = popup;
        this.keyTable = keyTable;

        setOpaque(false);
        buildUI();
    }

    private void buildUI() {
        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(6, 6, 6, 6);
        c.fill = GridBagConstraints.HORIZONTAL;
        c.gridx = 0;

        JLabel header = new JLabel("Configure Key");
        header.setFont(header.getFont().deriveFont(Font.BOLD, 14f));
        c.gridy = 0;

        statusText = new JLabel("");
        statusText.setFont(UITheme.BODY_FONT);

        add(header, c);

        c.gridx = 1;
        add(statusText, c);

        JButton renameBtn = new JButton("Rename Key ID");
        JButton changePassBtn = new JButton("Change Password");
        JButton deleteBtn = new JButton("Delete Key");
        deleteBtn.addActionListener(e -> onDelete());
        deleteBtn.setForeground(new Color(190, 30, 30));

        JTextField nameField = new JTextField(32);
        JPasswordField passField = new JPasswordField(32);

        renameBtn.addActionListener(e -> onRename(keyId, nameField.getText()));
        changePassBtn.addActionListener(e -> onChangePass(keyId, algo, password, passField.getPassword()));

        c.gridx = 1; c.gridy = 1; add(nameField, c);
        c.gridx = 0; c.gridy = 1; add(renameBtn, c);
        c.gridx = 1; c.gridy = 2; add(passField, c);
        c.gridx = 0; c.gridy = 2; add(changePassBtn, c);
        c.gridx = 2; c.gridy = 3; add(deleteBtn, c);

        JButton cancelBtn = new JButton("Done");
        cancelBtn.addActionListener(e -> onCancel());

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        footer.setOpaque(false);
        footer.add(cancelBtn);
        c.gridy = 5;
        add(footer, c);

    }

    private void onDelete() {
        if (JOptionPane.showConfirmDialog(this, "Delete key '" + keyId + "' permanently?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        try {
            keyMang.deleteKey(keyId, password);
            keyTable.refresh();
            onCancel();
        } catch (GeneralSecurityException e) {
            statusText.setText("Wrong password.");
        } catch (IOException | IllegalArgumentException e) {
            statusText.setText(e.getMessage());
        }
    }

    private void onRename(String alias, String newAlias) {
        if (newAlias.isEmpty()) {
            statusText.setText("Invalid name!");
            return;
        }
        
        try {
            keyMang.changeAlias(alias, newAlias, password);
            this.keyId = newAlias; 
            keyTable.refresh();
            statusText.setText("Renamed.");
        } catch (GeneralSecurityException e) {
            statusText.setText("Wrong password.");
        } catch (IOException | IllegalArgumentException e) {
            statusText.setText(e.getMessage());
        }
    }

    private void onChangePass(String alias, String algo, char[] oldPass, char[] newPass) {
        try {
            keyMang.changePassword(alias, oldPass, newPass);
            Arrays.fill(password, '\0');
            password = newPass.clone();    // later operations need the new password
            statusText.setText("Password changed.");
        } catch (GeneralSecurityException e) {
            statusText.setText("Wrong current password.");
        } catch (IOException | IllegalArgumentException e) {
            statusText.setText(e.getMessage());
        }
    }

    private void onCancel() {
        cleanup();
        popup.close();
    }

    private void cleanup() {
        if (password != null) {
            Arrays.fill(password, '\0');
            password = null;
        }
    }
}
