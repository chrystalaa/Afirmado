package afirmado.ui.panels;

import afirmado.ui.UITheme;

import java.awt.*;
import javax.swing.*;

/**
 * VerificationPanel: Interface for selecting documents, 
 * digital signatures, and public keys for verification.
 */
public class VerificationPanel extends JPanel{

    private final JTextField documentField;
    private final JTextField signatureField;
    private final JTextField publicKeyField;

    private final JComboBox<String> algorithmBox;
    private final JLabel statusLabel;

    public VerificationPanel(){
        setLayout(new BorderLayout(0, 20));
        setBackground(UITheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(
                24, 24, 24, 24));

        // Initialize input components
        documentField = createFileField();
        signatureField = createFileField();
        publicKeyField = createFileField();

        algorithmBox = new JComboBox<>(new String[]{
                "SHA256withRSA",
                "SHA256withECDSA"
                // May add additional algoritms 
        });

        statusLabel = new JLabel("No verification performed yet.", SwingConstants.CENTER);
        statusLabel.setFont(UITheme.BODY_FONT);
        statusLabel.setForeground(UITheme.TEXT_SECONDARY);

        // Assemble panel
        add(createHeader(), BorderLayout.NORTH);
        add(createForm(), BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);
    }

    /**
     * Creates the panel heading and description.
     */

    
    private JPanel createHeader() {

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);

        JLabel title = new JLabel("Verify Signature");
        title.setFont(UITheme.TITLE_FONT);

        JLabel description = new JLabel(
                "Verify a document using its digital signature and public key.");

        description.setForeground(UITheme.TEXT_SECONDARY);

        header.add(title);
        header.add(Box.createVerticalStrut(8));
        header.add(description);

        return header;
    }

    /**
     * Creates the verification input form.
     */
    private JPanel createForm() {

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 16));

        form.setBackground(UITheme.SURFACE);
        form.setBorder(BorderFactory.createEmptyBorder(
                24, 24, 24, 24));

        form.add(createFileRow("Document", documentField));

        form.add(createFileRow(
                "Digital Signature", signatureField));

        form.add(createFileRow(
                "Public Key", publicKeyField));

        // Algorithm selection
        JPanel algorithmPanel = new JPanel(new BorderLayout(0, 8));
        algorithmPanel.setOpaque(false);

        algorithmPanel.add(
                new JLabel("Signature Algorithm"),
                BorderLayout.NORTH);

        algorithmPanel.add(algorithmBox, BorderLayout.CENTER);

        form.add(algorithmPanel);
        form.add(createActionButtons());

        return form;
    }

    /**
     * Creates a read-only field for displaying
     * the selected file path.
     */
    private JTextField createFileField() {

        JTextField field = new JTextField();

        field.setEditable(false);
        field.setBackground(UITheme.SURFACE);
        field.setFont(UITheme.BODY_FONT);

        return field;
    }

    /**
     * Creates a labeled file selection row.
     *
     * @param label the field label
     * @param field the field displaying the selected path
     * @return the configured file selection row
     */
    private JPanel createFileRow(
            String label, JTextField field) {

        JPanel row = new JPanel(new BorderLayout(8, 8));
        row.setOpaque(false);

        JButton browseButton = new JButton("Browse");

        browseButton.addActionListener(event ->
                selectFile(field));

        row.add(new JLabel(label), BorderLayout.NORTH);
        row.add(field, BorderLayout.CENTER);
        row.add(browseButton, BorderLayout.EAST);

        return row;
    }

    /**
     * Opens a file chooser and displays the selected path.
     *
     * @param field the field to update
     */
    private void selectFile(JTextField field) {

        JFileChooser fileChooser = new JFileChooser();

        int result = fileChooser.showOpenDialog(this);

        if (result == JFileChooser.APPROVE_OPTION) {
            field.setText(
                    fileChooser.getSelectedFile().getAbsolutePath());
        }
    }

    /**
     * Creates the Clear and Verify action buttons.
     */
    private JPanel createActionButtons() {

        JPanel buttons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT));

        buttons.setOpaque(false);

        JButton clearButton = new JButton("Clear");
        JButton verifyButton = new JButton("Verify Signature");

        UITheme.stylePrimaryButton(verifyButton);

        clearButton.addActionListener(event -> clearFields());
        verifyButton.addActionListener(event -> verify());

        buttons.add(clearButton);
        buttons.add(verifyButton);

        return buttons;
    }

    /**
     * Validates the required verification inputs.
     *
     * Actual cryptographic verification will be integrated
     * with VerificationService during development.
     */
    private void verify() {

        if (documentField.getText().isBlank()
                || signatureField.getText().isBlank()
                || publicKeyField.getText().isBlank()) {

            statusLabel.setForeground(UITheme.ERROR);

            statusLabel.setText(
                    "Please select all required files.");

            return;
        }

        // TODO: Load document and signature data.
        // TODO: Retrieve or import the public key.
        // TODO: Call VerificationService.
        // TODO: Display the generated VerificationReport.

        statusLabel.setForeground(UITheme.TEXT_SECONDARY);

        statusLabel.setText(
                "Inputs selected. Verification integration is pending.");
    }

    /**
     * Resets the verification form to its initial state.
     */
    private void clearFields() {

        documentField.setText("");
        signatureField.setText("");
        publicKeyField.setText("");

        algorithmBox.setSelectedIndex(0);

        statusLabel.setForeground(UITheme.TEXT_SECONDARY);
        statusLabel.setText("No verification performed yet.");
    }
}
