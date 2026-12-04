package afirmado.ui.panels;

import afirmado.core.verification.VerificationReport;
import afirmado.core.verification.VerificationWorkflowService;

import afirmado.ui.UITheme;
import afirmado.ui.components.keymanagement.KeyStoreScanner;

import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * VerificationPanel: Allows users to verify documents
 * using detached digital signatures and internally stored keys.
 */
public class VerificationPanel extends JPanel{

    private final VerificationWorkflowService workflowService;
    private final Consumer<VerificationReport> onReportGenerated;   // to pass report without directly coupling the two panels

    private static final Path KEYSTORE_DIRECTORY =
            Path.of("src/main/java/afirmado/persistence/keystore");

    private final KeyStoreScanner keyStoreScanner =
            new KeyStoreScanner(
                    KEYSTORE_DIRECTORY.resolve("public"),
                    KEYSTORE_DIRECTORY.resolve("private")
            );


    // input components
    private final JTextField documentField;
    private final JTextField signatureField;
    private final JComboBox<String> keyAliasBox;

    // action buttons
    private final JButton documentBrowseButton;
    private final JButton signatureBrowseButton;
    private final JButton refreshButton;
    private final JButton clearButton;
    private final JButton verifyButton;

    private final JLabel statusLabel;

    public VerificationPanel(
        VerificationWorkflowService workflowService, 
        Consumer<VerificationReport> onReportGenerated){

        this.workflowService = Objects.requireNonNull(workflowService);

        this.onReportGenerated =
                Objects.requireNonNull(onReportGenerated);

        setLayout(new BorderLayout(0, 20));
        setBackground(UITheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(
                24, 24, 24, 24));

        // initialize input components
        documentField = createFileField();
        signatureField = createFileField();
        keyAliasBox = new JComboBox<>();

        // initialize action buttons
        documentBrowseButton = new JButton("Browse");
        signatureBrowseButton = new JButton("Browse");
        refreshButton = new JButton("Refresh");
        clearButton = new JButton("Clear");
        verifyButton = new JButton("Verify Signature");

        UITheme.stylePrimaryButton(verifyButton);

        // initialize status display
        statusLabel = new JLabel(
                "No verification performed yet.",
                SwingConstants.CENTER);

        statusLabel.setFont(UITheme.BODY_FONT);
        statusLabel.setForeground(UITheme.TEXT_SECONDARY);

        // connect user actions
        attachEventListeners();

        // assemble panel
        add(createHeader(), BorderLayout.NORTH);
        add(createForm(), BorderLayout.CENTER);
        add(statusLabel, BorderLayout.SOUTH);

        // Load available key aliases.
        refreshKeyAliases();
    }

    /**
     * Connects user interactions to their handler methods.
     */
    private void attachEventListeners() {

        documentBrowseButton.addActionListener(event ->
                selectFile(documentField, false));

        signatureBrowseButton.addActionListener(event ->
                selectFile(signatureField, true));

        refreshButton.addActionListener(event ->
                refreshKeyAliases());

        clearButton.addActionListener(event ->
                clearFields());

        verifyButton.addActionListener(event ->
                verify());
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

        form.add(createFileRow(
                "Document", documentField, documentBrowseButton));

        form.add(createFileRow(
                "Digital Signature", signatureField, signatureBrowseButton));

        form.add(createKeyAliasRow());
        form.add(createActionButtons());

        return form;
    }

    /**
     * Creates a read-only field for displaying file path.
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
            String label, JTextField field, JButton browseButton) {

        JPanel row = new JPanel(new BorderLayout(8, 8));
        row.setOpaque(false);

        // browseButton.addActionListener(event ->
        //         selectFile(field));

        row.add(new JLabel(label), BorderLayout.NORTH);
        row.add(field, BorderLayout.CENTER);
        row.add(browseButton, BorderLayout.EAST);

        return row;
    }

    /**
     * Creates the internal key alias selection row.
     */
    private JPanel createKeyAliasRow() {

        JPanel row = new JPanel(
                new BorderLayout(8, 8));

        row.setOpaque(false);

        row.add(new JLabel("Key Alias"), BorderLayout.NORTH);
        row.add(keyAliasBox, BorderLayout.CENTER);
        row.add(refreshButton, BorderLayout.EAST);

        return row;
    }

    /**
     * Retrieves available aliases from the internal keystore.
     */
    public void refreshKeyAliases() {

        String previousAlias =
                (String) keyAliasBox.getSelectedItem();

        keyAliasBox.removeAllItems();

        try {

            for (KeyStoreScanner.KeyMetadata key
                    : keyStoreScanner.scan()) {

                // Include supported key algorithms only.
                if ("RSA".equals(key.algorithm())
                        || "EC".equals(key.algorithm())) {

                    keyAliasBox.addItem(key.keyId());
                }
            }

            // Require deliberate selection of a key.
            keyAliasBox.setSelectedIndex(-1);

            // Restore the previous alias if it still exists.
            if (previousAlias != null) {
                keyAliasBox.setSelectedItem(previousAlias);
            }

            if (keyAliasBox.getItemCount() == 0) {
                setStatus(
                        "No supported key pairs available.",
                        UITheme.WARNING);
            }

        } catch (IOException e) {

            setStatus(
                    "Could not load key aliases: " + e.getMessage(),
                    UITheme.ERROR);
        }
    }


    /**
     * Helper method: Checks if uploaded file is a signature file
     */
    static boolean isSignatureFile(File file) {
        return file.getName()
                .toLowerCase(Locale.ROOT)
                .endsWith(".sig");
    }

    /**
     * Opens a file chooser and displays the selected path.
     *
     * @param field the field to update
     */
    private void selectFile(
        JTextField field, boolean signatureOnly) {

        JFileChooser fileChooser = new JFileChooser();

        if (signatureOnly) {
            fileChooser.setDialogTitle(
                    "Select Digital Signature");
            fileChooser.setFileFilter(
                    new FileNameExtensionFilter(
                            "Digital Signature (*.sig)",
                            "sig"));
            fileChooser.setAcceptAllFileFilterUsed(false);
        } else {
            fileChooser.setDialogTitle(
                    "Select Document to Verify");
        }
        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            File selectedFile = fileChooser.getSelectedFile();

            // enforce the required signature file extension
            if (signatureOnly && !isSignatureFile(selectedFile)) {
                setStatus(
                        "Please select a valid .sig file.",
                        UITheme.ERROR);
                return;
            }

            field.setText(fileChooser.getSelectedFile().getAbsolutePath());
        }
    }

    /**
     * Creates the Clear and Verify action buttons.
     */
    private JPanel createActionButtons() {

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT));

        buttons.setOpaque(false);

        // JButton clearButton = new JButton("Clear");
        // JButton verifyButton = new JButton("Verify Signature");

        // UITheme.stylePrimaryButton(verifyButton);

        // clearButton.addActionListener(event -> clearFields());
        // verifyButton.addActionListener(event -> verify());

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
        String keyAlias = (String) keyAliasBox.getSelectedItem();

        // validate the required inputs
        if (documentField.getText().isBlank()
                || signatureField.getText().isBlank()
                || keyAlias == null
                || keyAlias.isBlank()) {

            setStatus(
                    "Please select a document, signature, and key alias.",
                    UITheme.ERROR);

            return;
        }

        // load document and signature data
        Path documentPath = Path.of(documentField.getText());
        Path signaturePath = Path.of(signatureField.getText());

        setBusy(true);

        setStatus(
                "Verifying digital signature...",
                UITheme.TEXT_SECONDARY);

        // Run file retrieval and cryptographic verification
        // outside the Swing event dispatch thread.
        SwingWorker<VerificationReport, Void> worker =
                new SwingWorker<>() {

            @Override
            protected VerificationReport doInBackground()
                    throws Exception {

                return workflowService.verifyFile(
                        documentPath,
                        signaturePath,
                        keyAlias
                );
            }

            @Override
            protected void done() {

                try {

                    VerificationReport report = get();

                    displayResult(report);

                    // Forward the report to the registered handler.
                    onReportGenerated.accept(report);

                } catch (InterruptedException e) {

                    Thread.currentThread().interrupt();

                    setStatus(
                            "Verification interrupted.",
                            UITheme.ERROR);

                } catch (ExecutionException e) {

                    setStatus(
                            "Verification failed: "
                                    + e.getCause().getMessage(),
                            UITheme.ERROR);

                } finally {

                    setBusy(false);
                }
            }
        };

        worker.execute();
    }

    /**
     * Displays the verification outcome.
     */
    private void displayResult(VerificationReport report) {

        switch (report.getResult()) {

            case VALID -> setStatus(
                    "Valid digital signature. See Reports for details.",
                    UITheme.SUCCESS);

            case INVALID -> setStatus(
                    "Invalid digital signature. See Reports for details.",
                    UITheme.ERROR);

            case ERROR -> setStatus(
                    "Verification error. See Reports for details.",
                    UITheme.WARNING);
        }
    }

    /**
     * Enables or disables inputs during verification.
     */
    private void setBusy(boolean busy) {

        documentBrowseButton.setEnabled(!busy);
        signatureBrowseButton.setEnabled(!busy);
        refreshButton.setEnabled(!busy);
        keyAliasBox.setEnabled(!busy);
        clearButton.setEnabled(!busy);
        verifyButton.setEnabled(!busy);
    }

    /**
     * Updates the verification status display.
     */
    private void setStatus(String message, Color color) {

        statusLabel.setText(message);
        statusLabel.setForeground(color);
    }

    /**
     * Resets the verification form to its initial state.
     */
    private void clearFields() {

        documentField.setText("");
        signatureField.setText("");
        keyAliasBox.setSelectedIndex(-1);

        setStatus(
                "No verification performed yet.",
                UITheme.TEXT_SECONDARY);
    }
}
