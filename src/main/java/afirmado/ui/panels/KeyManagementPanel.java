package afirmado.ui.panels;

import afirmado.core.keymanagement.KeyManagementService;
import afirmado.ui.components.keymanagement.ConfigPanel;
import afirmado.ui.components.keymanagement.KeyActionPopup;
import afirmado.ui.components.keymanagement.LoginPanel;
import afirmado.ui.UITheme;
import afirmado.ui.components.keymanagement.KeyTable;

import java.awt.*;
import java.awt.event.*;

import javax.swing.*;
import javax.swing.border.Border;

/**
 * Displays and filters local key pairs and opens controls for managing a selected key.
 */
public class KeyManagementPanel extends JPanel {

    private final String keystoreDir = "src/main/java/afirmado/persistence/keystore/";
    private final KeyTable keyTable = new KeyTable(keystoreDir);
    private final JTextField searchField = new JTextField();
    private final KeyManagementService keyMang;

    // Buttons
    private JButton editBtn;
    private JButton refreshBtn;

    private final Border BORDER_ACCENT = BorderFactory.createCompoundBorder(
                                         BorderFactory.createLineBorder(UITheme.PRIMARY, 1, true),
                                         BorderFactory.createEmptyBorder(6,8,6,8)
                                        );

    // Page constructor
    public KeyManagementPanel(KeyManagementService keyMang) {
        this.keyMang = keyMang;

        setLayout(new BorderLayout(0, 20));
        setBackground(UITheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        add(buildHeader(), BorderLayout.NORTH);

        JPanel contentPanel = new JPanel(new BorderLayout(0, 12));
        contentPanel.setOpaque(false);
        contentPanel.add(buildSearchBar(), BorderLayout.NORTH);
        contentPanel.add(keyTable, BorderLayout.CENTER);

        add(contentPanel, BorderLayout.CENTER);
    }

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        header.add(buildTitleText(), BorderLayout.WEST);
        header.add(buildButtonPanel(), BorderLayout.EAST);

        return header;
    }

    private JPanel buildTitleText() {
        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setOpaque(false);

        JLabel title = new JLabel("Key Management");
        title.setFont(UITheme.TITLE_FONT);

        JLabel description = new JLabel("View and edit locally stored keys.");
        description.setForeground(UITheme.TEXT_SECONDARY);

        titlePanel.add(title);
        titlePanel.add(Box.createVerticalStrut(8));
        titlePanel.add(description);

        return titlePanel;
    }

    private JButton createButton(String text, ActionListener action) {
        JButton button = new JButton(text);
        UITheme.stylePrimaryButton(button);
        if (action != null) {
            button.addActionListener(action);
        }
        return button;
    }

    // Major action buttons
    private JPanel buildButtonPanel() {
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonPanel.setOpaque(false);

        editBtn = createButton("Configure Key", e -> openConfigurePopup());
        refreshBtn = createButton("Refresh Table", e -> keyTable.refresh());

        // Disabled until a row is selected
        editBtn.setEnabled(false);

        keyTable.setSelectionListener(key -> {
            boolean selected = key != null;
            editBtn.setEnabled(selected);
        });

        buttonPanel.add(editBtn);
        buttonPanel.add(refreshBtn);

        return buttonPanel;
    }

    private void openConfigurePopup() {
        String[] key = keyTable.getSelectedKey();
        if (key == null) return;

        String keyId = key[0];
        String algo = key[1];

        KeyActionPopup popup = new KeyActionPopup(this);

        LoginPanel loginPanel = new LoginPanel(keyId, algo, keyMang,popup,
                result -> {
                    ConfigPanel configPanel = new ConfigPanel(
                            result.username(),
                            result.algo(),
                            result.password(),
                            keyMang,
                            popup,
                            keyTable
                    );
                    popup.showContent(configPanel);
                }
        );

        popup.showContent(loginPanel);
    }

    private JPanel buildSearchBar() {
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setOpaque(false);

        searchField.setFont(UITheme.BODY_FONT);
        searchField.setForeground(UITheme.ACCENT);
        searchField.setBackground(Color.WHITE);
        searchField.setBorder(BORDER_ACCENT);

        JLabel searchLabel = new JLabel("Search Key ID:");
        searchLabel.setFont(UITheme.BODY_FONT.deriveFont(Font.BOLD, 16f));
        searchLabel.setForeground(UITheme.TEXT_SECONDARY);

        searchField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                filterByKeyId(searchField.getText().trim());
            }
        });

        bar.add(searchLabel, BorderLayout.WEST);
        bar.add(searchField, BorderLayout.CENTER);
        return bar;
    }

    private void filterByKeyId(String text) {
        keyTable.filterByKeyId(text);
    }
}
