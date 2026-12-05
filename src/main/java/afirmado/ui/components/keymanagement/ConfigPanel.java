package afirmado.ui.components.keymanagement;

import afirmado.core.keymanagement.KeyManagementService;

import javax.swing.*;
import java.awt.*;
import java.util.Arrays;

public class ConfigPanel extends JPanel {

    private final String keyId;
    private final String algo;
    private char[] password;
    private final KeyManagementService keyMang;
    private final KeyActionPopup popup;
    private final KeyTable keyTable;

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

        JLabel header = new JLabel("Configure Key: " + keyId + " (" + algo + ")");
        header.setFont(header.getFont().deriveFont(Font.BOLD, 14f));
        c.gridy = 0;
        add(header, c);

        JButton renameBtn = new JButton("Rename Key ID");
        JButton changePassBtn = new JButton("Change Password");
        JButton exportBtn = new JButton("Export Key");
        JButton deleteBtn = new JButton("Delete Key");
        deleteBtn.setForeground(new Color(190, 30, 30));

        c.gridy = 1; add(renameBtn, c);
        c.gridy = 2; add(changePassBtn, c);
        c.gridy = 3; add(exportBtn, c);
        c.gridy = 4; add(deleteBtn, c);

        JButton cancelBtn = new JButton("Cancel");
        cancelBtn.addActionListener(e -> onCancel());

        JPanel footer = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 4));
        footer.setOpaque(false);
        footer.add(cancelBtn);
        c.gridy = 5;
        add(footer, c);

        deleteBtn.addActionListener(e -> onDelete());
    }

    private void onDelete() {
        int confirm = JOptionPane.showConfirmDialog(
                this, "Delete key '" + keyId + "' permanently?",
                "Confirm Delete", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION) {
            // keyMang.deleteKey(keyId, password, algo);
            keyTable.refresh();
            onCancel();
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
