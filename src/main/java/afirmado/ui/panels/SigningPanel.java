
package afirmado.ui.panels;

import java.awt.BorderLayout;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;

import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import afirmado.ui.UITheme;

public class SigningPanel extends JPanel {

    // UI components
    private JLabel titleLabel;
    private JLabel documentLabel;
    private JLabel algorithmLabel;
    private JLabel keyLabel;
    private JLabel statusLabel;

    private JTextField documentField;
    private JComboBox<String> algorithmComboBox;
    private JComboBox<String> keyComboBox;

    private JButton browseButton;
    private JButton signButton;

    public SigningPanel() {
        initializeComponents();
        setupLayout();
    }

    // Creates the components used in the Signing Panel
    private void initializeComponents() {

        titleLabel = new JLabel("Sign a Document");
        documentLabel = new JLabel("Document");
        algorithmLabel = new JLabel("Signature Algorithm");
        keyLabel = new JLabel("Private Key");
        statusLabel = new JLabel("Select a document and signing options.");

        documentField = new JTextField();
        documentField.setEditable(false);

        algorithmComboBox = new JComboBox<>(
            new String[]{"RSA", "ECDSA"}
        );

        keyComboBox = new JComboBox<>();

        browseButton = new JButton("Browse");
        signButton = new JButton("Sign Document");
    }

    // Arranges the components in the panel
    private void setupLayout() {

        setLayout(new BorderLayout(20, 20));
        setBackground(UITheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        // Title
        titleLabel.setFont(UITheme.TITLE_FONT);
        titleLabel.setForeground(UITheme.TEXT);
        add(titleLabel, BorderLayout.NORTH);

        // Form panel
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(UITheme.BACKGROUND);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(12, 8, 12, 8);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // Document selection
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.weightx = 0;
        formPanel.add(documentLabel, gbc);

        gbc.gridx = 1;
        gbc.weightx = 1;
        formPanel.add(documentField, gbc);

        gbc.gridx = 2;
        gbc.weightx = 0;
        formPanel.add(browseButton, gbc);

        // Algorithm selection
        gbc.gridx = 0;
        gbc.gridy = 1;
        formPanel.add(algorithmLabel, gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 2;
        formPanel.add(algorithmComboBox, gbc);

        // Private key selection
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 1;
        formPanel.add(keyLabel, gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 2;
        formPanel.add(keyComboBox, gbc);

        add(formPanel, BorderLayout.CENTER);

        // Bottom panel
        JPanel bottomPanel = new JPanel(new BorderLayout(15, 10));
        bottomPanel.setBackground(UITheme.BACKGROUND);

        statusLabel.setForeground(UITheme.TEXT_SECONDARY);

        bottomPanel.add(statusLabel, BorderLayout.CENTER);
        bottomPanel.add(signButton, BorderLayout.EAST);

        add(bottomPanel, BorderLayout.SOUTH);
    }
}
