package afirmado.ui.panels;

import afirmado.core.verification.VerificationReport;
import afirmado.core.verification.VerificationWorkflowService;
import afirmado.ui.UITheme;
import afirmado.ui.components.common.FileDropzone;
import afirmado.ui.components.common.ModernButton;
import afirmado.ui.components.common.RoundedInputWrapper;
import afirmado.ui.components.common.RoundedPanel;
import afirmado.ui.components.common.StatusDot;
import afirmado.ui.components.common.StepHeader;
import static afirmado.ui.components.common.FormStyle.*;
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
import javax.swing.border.EmptyBorder;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Guides users through document and detached signature selection, local key selection
 * and verification.
 *
 * Delegates verification to the shared workflow service.
 */
public class VerificationPanel extends JPanel {

    private static final Path KEYSTORE_DIRECTORY =
            Path.of("src/main/java/afirmado/persistence/keystore");

    private final VerificationWorkflowService workflowService;
    private final Consumer<VerificationReport> onReportGenerated;
    private final KeyStoreScanner keyStoreScanner = new KeyStoreScanner(
            KEYSTORE_DIRECTORY.resolve("public"),
            KEYSTORE_DIRECTORY.resolve("private"));

    // Retain component names for the existing panel tests.
    private final JTextField documentField;
    private final JTextField signatureField;
    private final JComboBox<String> keyAliasBox;
    private final JButton documentBrowseButton;
    private final JButton signatureBrowseButton;
    private final JButton refreshButton;
    private final JButton clearButton;
    private final JButton verifyButton;
    private final JLabel statusLabel;
    private final StatusDot statusDot;
    private final FileDropzone documentDropzone;
    private final FileDropzone signatureDropzone;

    public VerificationPanel(
            VerificationWorkflowService workflowService,
            Consumer<VerificationReport> onReportGenerated) {

        this.workflowService = Objects.requireNonNull(workflowService);
        this.onReportGenerated = Objects.requireNonNull(onReportGenerated);

        setLayout(new BorderLayout(0, 14));
        setBackground(UITheme.BACKGROUND);
        setBorder(new EmptyBorder(20, 32, 20, 32));

        documentField = createFileField("No document selected");
        signatureField = createFileField("No signature selected");
        keyAliasBox = new JComboBox<>();
        keyAliasBox.setFont(UITheme.BODY_FONT);
        keyAliasBox.setForeground(UITheme.TEXT);
        keyAliasBox.setBackground(UITheme.SURFACE);
        keyAliasBox.setPreferredSize(new Dimension(200, 38));
        keyAliasBox.setMinimumSize(new Dimension(100, 38));
        keyAliasBox.getAccessibleContext().setAccessibleName("Key alias");

        documentBrowseButton = new ModernButton("Choose File", CARD_SURFACE,
                new Color(241, 245, 249), UITheme.TEXT, BORDER_SUBTLE);
        signatureBrowseButton = new ModernButton("Choose File", CARD_SURFACE,
                new Color(241, 245, 249), UITheme.TEXT, BORDER_SUBTLE);
        refreshButton = new ModernButton("Refresh", CARD_SURFACE,
                new Color(241, 245, 249), UITheme.TEXT, BORDER_SUBTLE);
        clearButton = new ModernButton("Clear", CARD_SURFACE,
                new Color(241, 245, 249), UITheme.TEXT, BORDER_SUBTLE);
        verifyButton = new ModernButton("Verify Signature", TEAL_PRIMARY,
                TEAL_HOVER, Color.WHITE, TEAL_PRIMARY);
        verifyButton.setPreferredSize(new Dimension(190, 44));
        documentBrowseButton.getAccessibleContext().setAccessibleName("Choose document");
        signatureBrowseButton.getAccessibleContext().setAccessibleName("Choose signature");

        statusLabel = new JLabel("No verification performed yet.");
        statusLabel.setFont(UITheme.BODY_FONT.deriveFont(13f));
        statusLabel.setForeground(UITheme.TEXT_SECONDARY);
        statusLabel.setMinimumSize(new Dimension(0, 20));
        statusDot = new StatusDot(UITheme.TEXT_SECONDARY);

        documentDropzone = createFileDropzone("Choose or drop the original document",
                "Supports any document file", documentField, documentBrowseButton, false);
        signatureDropzone = createFileDropzone("Choose or drop the detached signature",
                "Supports digital signature files (.sig)", signatureField, signatureBrowseButton, true);

        attachEventListeners();
        add(createHeader(), BorderLayout.NORTH);

        // Keep the form at the top; do not stretch rows to fill the window.
        JPanel anchor = new JPanel(new BorderLayout());
        anchor.setOpaque(false);
        anchor.add(createForm(), BorderLayout.NORTH);

        JScrollPane scrollPane = new JScrollPane(anchor,
                ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
                ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);
        add(scrollPane, BorderLayout.CENTER);

        refreshKeyAliases();
    }

    private void attachEventListeners() {
        documentBrowseButton.addActionListener(e -> selectFile(documentField, false));
        signatureBrowseButton.addActionListener(e -> selectFile(signatureField, true));
        refreshButton.addActionListener(e -> refreshKeyAliases());
        clearButton.addActionListener(e -> clearFields());
        verifyButton.addActionListener(e -> verify());
    }

    /** Creates a header consistent with the signing page. */
    private JPanel createHeader() {
        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);

        JLabel title = new JLabel("Verify a Document");
        title.setFont(UITheme.TITLE_FONT);
        title.setForeground(UITheme.TEXT);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);

        JLabel description = new JLabel(
                "Select the original document, digital signature, and corresponding key alias.");
        description.setFont(UITheme.BODY_FONT.deriveFont(13f));
        description.setForeground(UITheme.TEXT_SECONDARY);
        description.setAlignmentX(Component.LEFT_ALIGNMENT);

        header.add(title);
        header.add(Box.createVerticalStrut(4));
        header.add(description);
        return header;
    }

    /** Builds the white card with numbered verification steps. */
    private JPanel createForm() {
        JPanel form = new RoundedPanel(14, CARD_SURFACE, BORDER_SUBTLE, true);
        form.setLayout(new GridBagLayout());
        form.setBorder(new EmptyBorder(18, 24, 18, 24));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        addFormRow(form, new StepHeader("1", "Select a Document"), gbc, 0, 6);
        addFormRow(form, documentDropzone, gbc, 1, 14);

        addFormRow(form, new StepHeader("2", "Select the Digital Signature"), gbc, 2, 6);
        addFormRow(form, signatureDropzone, gbc, 3, 14);

        addFormRow(form, new StepHeader("3", "Select the Signer's Key Alias"), gbc, 4, 6);
        addFormRow(form, createKeyAliasRow(), gbc, 5, 16);
        addFormRow(form, createActionButtons(), gbc, 6, 0);
        return form;
    }

    private void addFormRow(JPanel form, Component row,
            GridBagConstraints gbc, int y, int bottomGap) {
        gbc.gridy = y;
        gbc.insets = new Insets(0, 0, bottomGap, 0);
        form.add(row, gbc);
    }

    /** Read-only path field; the hint is painted, not stored as input. */
    private JTextField createFileField(String hint) {
        JTextField field = new JTextField() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                if (getText().isEmpty()) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setColor(UITheme.TEXT_SECONDARY);
                    g2.setFont(getFont());
                    FontMetrics fm = g2.getFontMetrics();
                    g2.drawString(hint, getInsets().left,
                            (getHeight() - fm.getHeight()) / 2 + fm.getAscent());
                    g2.dispose();
                }
            }
        };
        field.setEditable(false);
        field.setOpaque(false);
        field.setBorder(new EmptyBorder(0, 0, 0, 0));
        field.setFont(new Font(Font.MONOSPACED, Font.PLAIN, 12));
        field.setForeground(UITheme.TEXT);
        field.setColumns(12);
        field.setMinimumSize(new Dimension(0, 20));
        field.getAccessibleContext().setAccessibleName(hint);
        return field;
    }

    /** Configures a shared dropzone without embedding verification logic in it. */
    private FileDropzone createFileDropzone(String title, String description,
            JTextField field, JButton browseButton, boolean signatureOnly) {
        JPanel details = new JPanel(new GridBagLayout());
        details.setOpaque(false);
        GridBagConstraints c = new GridBagConstraints();
        c.gridx = 0;
        c.weightx = 1;
        c.fill = GridBagConstraints.HORIZONTAL;
        c.anchor = GridBagConstraints.WEST;
        c.gridy = 0;
        JLabel heading = new JLabel(title);
        heading.setFont(UITheme.BUTTON_FONT);
        heading.setForeground(UITheme.TEXT);
        details.add(heading, c);
        c.gridy = 1;
        c.insets = new Insets(3, 0, 3, 0);
        JLabel subtitle = new JLabel(description);
        subtitle.setFont(UITheme.BODY_FONT.deriveFont(12f));
        subtitle.setForeground(UITheme.TEXT_SECONDARY);
        details.add(subtitle, c);
        c.gridy = 2;
        c.insets = new Insets(0, 0, 0, 0);
        details.add(field, c);

        JPanel browseWrapper = new JPanel(new GridBagLayout());
        browseWrapper.setOpaque(false);
        browseButton.setPreferredSize(new Dimension(126, 36));
        browseWrapper.add(browseButton);
        FileDropzone dropzone = new FileDropzone(details, browseWrapper,
                () -> selectFile(field, signatureOnly),
                file -> acceptFile(file, field, signatureOnly),
                () -> {
                    if (verifyButton.isEnabled()) {
                        setStatus("Could not read the dropped file.", UITheme.ERROR);
                    }
                });
        dropzone.setBorder(new EmptyBorder(12, 18, 12, 18));
        return dropzone;
    }

    private JPanel createKeyAliasRow() {
        JPanel row = new JPanel(new BorderLayout(10, 5));
        row.setOpaque(false);
        JLabel prompt = new JLabel("Key Alias:");
        prompt.setFont(UITheme.BODY_FONT.deriveFont(12f));
        prompt.setForeground(UITheme.TEXT_SECONDARY);
        prompt.setLabelFor(keyAliasBox);

        RoundedInputWrapper input = new RoundedInputWrapper(10);
        input.setLayout(new BorderLayout());
        input.setBorder(new EmptyBorder(2, 8, 2, 8));
        keyAliasBox.setBorder(new EmptyBorder(0, 0, 0, 0));
        input.add(keyAliasBox, BorderLayout.CENTER);
        keyAliasBox.addFocusListener(new java.awt.event.FocusAdapter() {
            @Override
            public void focusGained(java.awt.event.FocusEvent e) {
                input.setFocused(true);
            }

            @Override
            public void focusLost(java.awt.event.FocusEvent e) {
                input.setFocused(false);
            }
        });
        row.add(prompt, BorderLayout.NORTH);
        row.add(input, BorderLayout.CENTER);
        row.add(refreshButton, BorderLayout.EAST);
        JLabel hint = new JLabel("The signature algorithm is detected automatically.");
        hint.setFont(UITheme.BODY_FONT.deriveFont(12f));
        hint.setForeground(UITheme.TEXT_SECONDARY);
        row.add(hint, BorderLayout.SOUTH);
        return row;
    }

    /** Footer mirrors the signing panel: status left, actions right. */
    private JPanel createActionButtons() {
        JPanel footer = new JPanel(new BorderLayout(12, 0));
        footer.setOpaque(false);
        footer.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_SUBTLE),
                new EmptyBorder(14, 0, 0, 0)));
        JPanel statusGroup = new JPanel(new BorderLayout(8, 0));
        statusGroup.setOpaque(false);
        JPanel dotWrapper = new JPanel(new GridBagLayout());
        dotWrapper.setOpaque(false);
        dotWrapper.add(statusDot);
        statusGroup.add(dotWrapper, BorderLayout.WEST);
        statusGroup.add(statusLabel, BorderLayout.CENTER);
        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        actions.setOpaque(false);
        clearButton.setPreferredSize(new Dimension(76, 44));
        actions.add(clearButton);
        actions.add(verifyButton);
        footer.add(statusGroup, BorderLayout.CENTER);
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    // Existing verification workflow and validation.

    public void refreshKeyAliases() {
        String previousAlias = (String) keyAliasBox.getSelectedItem();
        keyAliasBox.removeAllItems();
        try {
            for (KeyStoreScanner.KeyMetadata key : keyStoreScanner.scan()) {
                if (workflowService.isSupportedKeyAlgorithm(key.algorithm())) {
                    keyAliasBox.addItem(key.keyId());
                }
            }
            keyAliasBox.setSelectedIndex(-1);
            if (previousAlias != null) {
                keyAliasBox.setSelectedItem(previousAlias);
            }
            if (keyAliasBox.getItemCount() == 0) {
                setStatus("No supported key pairs available.", UITheme.WARNING);
            }
        } catch (IOException e) {
            setStatus("Could not load key aliases: " + e.getMessage(), UITheme.ERROR);
        }
    }
    

    private void selectFile(JTextField field, boolean signatureOnly) {
        // Dropzone clicks must not bypass the disabled Browse buttons.
        if (!verifyButton.isEnabled()) return;
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        if (signatureOnly) {
            fileChooser.setDialogTitle("Select Digital Signature");
            fileChooser.setFileFilter(new FileNameExtensionFilter(
                    "Digital Signature (*.sig)", "sig"));
            fileChooser.setAcceptAllFileFilterUsed(false);
        } else {
            fileChooser.setDialogTitle("Select Document to Verify");
        }
        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
            acceptFile(fileChooser.getSelectedFile(), field, signatureOnly);
        }
    }

    /** Apply identical validation to browsing and drag-and-drop. */
    private void acceptFile(File file, JTextField field, boolean signatureOnly) {
        if (!verifyButton.isEnabled()) return;
        if (signatureOnly && !isSignatureFile(file)) {
            setStatus("Please select a valid .sig file.", UITheme.ERROR);
            return;
        }
        if (!file.isFile() || !file.canRead()) {
            setStatus("Please select a readable file.", UITheme.ERROR);
            return;
        }
        field.setText(file.getAbsolutePath());
        field.setToolTipText(file.getAbsolutePath());
        field.setCaretPosition(0);
        FileDropzone dropzone = signatureOnly ? signatureDropzone : documentDropzone;
        dropzone.setHasFile(true);
        setStatus("Ready to verify when all inputs are selected.", UITheme.TEXT_SECONDARY);
    }

    /** Package-private to support the existing extension validation tests. */
    static boolean isSignatureFile(File file) {
        return file.getName().toLowerCase(Locale.ROOT).endsWith(".sig");
    }

    private void verify() {
        String keyAlias = (String) keyAliasBox.getSelectedItem();
        if (documentField.getText().isBlank() || signatureField.getText().isBlank()
                || keyAlias == null || keyAlias.isBlank()) {
            setStatus("Please select a document, signature, and key alias.", UITheme.ERROR);
            return;
        }
        Path documentPath = Path.of(documentField.getText());
        Path signaturePath = Path.of(signatureField.getText());
        setBusy(true);
        setStatus("Verifying digital signature...", UITheme.TEXT_SECONDARY);

        new SwingWorker<VerificationReport, Void>() {
            @Override
            protected VerificationReport doInBackground() throws Exception {
                return workflowService.verifyFile(documentPath, signaturePath, keyAlias);
            }

            @Override
            protected void done() {
                try {
                    VerificationReport report = get();
                    displayResult(report);
                    onReportGenerated.accept(report);
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                    setStatus("Verification interrupted.", UITheme.ERROR);
                } catch (ExecutionException e) {
                    setStatus("Verification failed: " + e.getCause().getMessage(), UITheme.ERROR);
                } finally {
                    setBusy(false);
                }
            }
        }.execute();
    }

    private void displayResult(VerificationReport report) {
        switch (report.getResult()) {
            case VALID -> setStatus("Valid digital signature. See Reports for details.", UITheme.SUCCESS);
            case INVALID -> setStatus("Invalid digital signature. See Reports for details.", UITheme.ERROR);
            case ERROR -> setStatus("Verification error. See Reports for details.", UITheme.WARNING);
        }
    }

    private void setBusy(boolean busy) {
        documentBrowseButton.setEnabled(!busy);
        signatureBrowseButton.setEnabled(!busy);
        refreshButton.setEnabled(!busy);
        keyAliasBox.setEnabled(!busy);
        clearButton.setEnabled(!busy);
        verifyButton.setEnabled(!busy);
    }

    private void setStatus(String message, Color color) {
        statusLabel.setText(message);
        statusLabel.setToolTipText(message);
        statusLabel.setForeground(color);
        statusDot.setColor(color);
    }

    private void clearFields() {
        documentField.setText("");
        documentField.setToolTipText(null);
        signatureField.setText("");
        signatureField.setToolTipText(null);
        keyAliasBox.setSelectedIndex(-1);
        documentDropzone.setHasFile(false);
        signatureDropzone.setHasFile(false);
        setStatus("No verification performed yet.", UITheme.TEXT_SECONDARY);
    }
}
