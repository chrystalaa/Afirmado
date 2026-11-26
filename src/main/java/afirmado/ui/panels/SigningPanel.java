
package afirmado.ui.panels;

import afirmado.core.signing.SignatureService;
import afirmado.core.signing.SignatureServiceSelector;
import afirmado.ui.UITheme;

// comes from Java AWT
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

public class SigningPanel extends JPanel {

    // UI components
    private JLabel titleLabel;
    private JLabel documentLabel;
    private JLabel algorithmLabel;
    private JLabel keyLabel;
    private JLabel statusLabel;

    // represents input or selection components
    private JTextField documentField;
    private JComboBox<String> algorithmComboBox;
    private SignatureServiceSelector serviceSelector;
    private SignatureService signatureService;
    private JComboBox<String> keyComboBox;

    private JButton browseButton;
    private JButton signButton;

    // constructor is executed whenever we create a new SigningPanel object
    public SigningPanel() {
        setLayout(new BorderLayout());
        setBackground(UITheme.BACKGROUND);

        // initializes the selector
        serviceSelector = new SignatureServiceSelector();

        // creates the components used in the Signing Panel
        initializeComponents();

        // updates the service whenever the user changes the selected algorithm
        algorithmComboBox.addActionListener(
            e -> updateSignatureService()
        );

        // selects the initial signature service
        updateSignatureService();

        // arranges the components in the panel
        setupLayout();
    }

    // Updates the signature service based on the selected algorithm
    private void updateSignatureService() {

        String selectedAlgorithm =
            (String) algorithmComboBox.getSelectedItem();

        signatureService =
            serviceSelector.createService(selectedAlgorithm);
    }

    // creates the components used in the Signing Panel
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

    // arranges the components in the panel
    private void setupLayout() {

        setLayout(new BorderLayout(20, 20));
        setBackground(UITheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(30, 30, 30, 30));

        // title
        titleLabel.setFont(UITheme.TITLE_FONT);
        titleLabel.setForeground(UITheme.TEXT);
        add(titleLabel, BorderLayout.NORTH);

        // form panel
        JPanel formPanel = new JPanel(new GridBagLayout());
        formPanel.setBackground(UITheme.BACKGROUND);

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(12, 8, 12, 8);
        gbc.anchor = GridBagConstraints.WEST;
        gbc.fill = GridBagConstraints.HORIZONTAL;

        // document selection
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

        // algorithm selection
        gbc.gridx = 0;
        gbc.gridy = 1;
        formPanel.add(algorithmLabel, gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 2;
        formPanel.add(algorithmComboBox, gbc);

        // private key selection
        gbc.gridx = 0;
        gbc.gridy = 2;
        gbc.gridwidth = 1;
        formPanel.add(keyLabel, gbc);

        gbc.gridx = 1;
        gbc.gridwidth = 2;
        formPanel.add(keyComboBox, gbc);

        add(formPanel, BorderLayout.CENTER);

        // bottom panel
        JPanel bottomPanel = new JPanel(new BorderLayout(15, 10));
        bottomPanel.setBackground(UITheme.BACKGROUND);

        statusLabel.setForeground(UITheme.TEXT_SECONDARY);

        bottomPanel.add(statusLabel, BorderLayout.CENTER);
        bottomPanel.add(signButton, BorderLayout.EAST);

        add(bottomPanel, BorderLayout.SOUTH);
    }
}
