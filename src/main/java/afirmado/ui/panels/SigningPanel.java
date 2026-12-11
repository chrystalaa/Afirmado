package afirmado.ui.panels;

import static afirmado.ui.components.common.FormStyle.AMBER_TEXT;
import static afirmado.ui.components.common.FormStyle.BORDER_SUBTLE;
import static afirmado.ui.components.common.FormStyle.CARD_SURFACE;
import static afirmado.ui.components.common.FormStyle.STATUS_ERROR;
import static afirmado.ui.components.common.FormStyle.STATUS_READY;
import static afirmado.ui.components.common.FormStyle.TEAL_HOVER;
import static afirmado.ui.components.common.FormStyle.TEAL_PRIMARY;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.security.PrivateKey;
import java.util.Arrays;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.SwingWorker;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import afirmado.core.document.DocumentManagement;
import afirmado.core.document.StoredDocument;
import afirmado.core.keymanagement.KeyManagementService;
import afirmado.core.signing.HashingService;
import afirmado.core.signing.SignatureServiceSelector.AlgorithmInfo;
import afirmado.core.signing.SigningResult;
import afirmado.core.signing.SigningWorkflowService;
import afirmado.ui.UITheme;
import afirmado.ui.components.common.FileDropzone;
import afirmado.ui.components.common.ModernButton;
import afirmado.ui.components.common.RoundedInputWrapper;
import afirmado.ui.components.common.RoundedPanel;
import afirmado.ui.components.common.StatusDot;
import afirmado.ui.components.common.StepHeader;
import afirmado.ui.components.signing.AlgorithmCard;

/**
 * Guides users through document selection, key selection or creation, signing and
 * detached signature export.
 */
public class SigningPanel extends JPanel {

    private final SigningWorkflowService signingWorkflow;
    private final DocumentManagement documentManagement;
    private final KeyManagementService keyMang;

    private long selectedDocumentId = -1;
    
    // directory where <alias>.key and <alias>.pub files are stored
    private static final String PRIVATE_KEY_STORAGE_DIR = "src/main/java/afirmado/persistence/keystore/private";
    private static final String PUBLIC_KEY_STORAGE_DIR = "src/main/java/afirmado/persistence/keystore/public";
    
    // core UI components
    private JLabel titleLabel;                          // displays the main heading
    private JLabel subtitleLabel;                       // displays short description
    private JTextField documentField;                   // for displaying filename or path
    private JComboBox<String> algorithmComboBox;        // backing dropdown for algorithm state

    // step 1: dropzone
    private FileDropzone dropzonePanel;                // custom drag-and-drop upload panel
    private JLabel dropTitleLabel;                      // main instruction or selected filename
    private JLabel dropMetaLabel;                       // supported file types or file size/path
    private JLabel hashPreviewLabel;                    // displays live SHA-256 digest preview
    private ModernButton browseButton;                  // allows user to select a document through file chooser
    private ModernButton clearFileButton;               // button that clears currently selected document

    // step 2: signer alias & password
    private RoundedInputWrapper aliasContainer;         // custom rounded border container for alias
    private JTextField aliasField;                      // where the user enters their key alias (e.g. gail_001)
    private JLabel aliasStatusBadge;                    // shows whether <alias>.key already exists or is new
    private JLabel passwordPromptLabel;                 // dynamic instruction above password input
    private RoundedInputWrapper passwordContainer;      // custom rounded border container for password
    private JPasswordField passwordField;               // where the user enters their password
    private JButton togglePasswordButton;               // hiding and showing the entered password
    private boolean passwordVisible = false;            // tracks whether password text is shown
    private boolean aliasHasExistingKey = false;        // tracks whether <alias>.key exists on disk

    // step 3: conditional algorithm cards (shown only when alias does NOT have an existing key)
    private JPanel algorithmSectionPanel;               // wrapper panel toggled based on alias existence
    private final Map<String, AlgorithmCard> 
            algorithmCards = new LinkedHashMap<>();    // selectable card for registered algos

    // footer & CTA
    private StatusDot statusDot;                        // colored indicator dot for current status
    private JLabel statusLabel;                         // displays feedback, progress, or error messages
    private ModernButton signButton;                    // main action button to sign or generate & sign

    // services & state
    private File selectedFile;

    public SigningPanel(
            SigningWorkflowService signingWorkflow,
            DocumentManagement documentManagement,
            KeyManagementService keyMang
        ) {

        this.signingWorkflow = signingWorkflow;
        this.documentManagement = documentManagement;
        this.keyMang = keyMang;


        initializeComponents();
        attachEventListeners();
        setupLayout();
    }

    /**
     * creates the components used in the Signing Panel
     */
    private void initializeComponents() {
        // header using UITheme font and text colors
        titleLabel = new JLabel("Sign a Document");
        titleLabel.setFont(UITheme.TITLE_FONT);
        titleLabel.setForeground(UITheme.TEXT);

        // subtitle
        subtitleLabel = new JLabel("Select a document, enter your alias and password, and sign.");
        subtitleLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        subtitleLabel.setForeground(UITheme.TEXT_SECONDARY);

        // backing controls for existing service integration
        documentField = new JTextField();
        documentField.setEditable(false);                                                   // prevents manually editing its contents
        algorithmComboBox = new JComboBox<>(
            signingWorkflow.getSupportedSignatureAlgorithms().toArray(String[]::new)          // creates dropdown for registered algorithms
        );

        // step 1: dropzone elements with provided information about document selection
        dropTitleLabel = new JLabel("Drag & drop your document here, or click to browse");
        dropTitleLabel.setFont(new Font("SansSerif", Font.BOLD, 14));
        dropTitleLabel.setForeground(UITheme.TEXT);

        dropMetaLabel = new JLabel("Supports PDF, DOCX, TXT, JSON, or any binary file");
        dropMetaLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        dropMetaLabel.setForeground(UITheme.TEXT_SECONDARY);

        hashPreviewLabel = new JLabel("SHA-256: Waiting for document...");
        hashPreviewLabel.setFont(new Font("Monospaced", Font.PLAIN, 11));
        hashPreviewLabel.setForeground(UITheme.TEXT_SECONDARY);

        // custom style button for browsing
        browseButton = new ModernButton("Choose File", Color.WHITE, new Color(241, 245, 249), UITheme.TEXT, BORDER_SUBTLE);
        browseButton.setPreferredSize(new Dimension(118, 34));

        // button that allows the user to remove the currently selected document
        clearFileButton = new ModernButton("Clear", Color.WHITE, new Color(254, 242, 242), STATUS_ERROR, BORDER_SUBTLE);
        clearFileButton.setPreferredSize(new Dimension(74, 34));
        clearFileButton.setVisible(false);

        // step 2: alias input & live key status badge
        aliasField = new JTextField();
        aliasField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        aliasField.setForeground(UITheme.TEXT);
        aliasField.setBorder(new EmptyBorder(6, 12, 6, 8));
        aliasField.setOpaque(false);
        aliasField.setToolTipText("Enter your key alias (e.g., gail_001)");

        // badge indicating if <alias>.key exists or will be newly generated
        aliasStatusBadge = new JLabel("Enter alias");
        aliasStatusBadge.setFont(new Font("SansSerif", Font.BOLD, 11));
        aliasStatusBadge.setForeground(UITheme.TEXT_SECONDARY);
        aliasStatusBadge.setBorder(new EmptyBorder(0, 8, 0, 12));

        aliasContainer = new RoundedInputWrapper(10);
        aliasContainer.setLayout(new BorderLayout());
        aliasContainer.setPreferredSize(new Dimension(200, 40));
        aliasContainer.add(aliasField, BorderLayout.CENTER);
        aliasContainer.add(aliasStatusBadge, BorderLayout.EAST);

        // dynamic prompt above password input
        passwordPromptLabel = new JLabel("Password:");
        passwordPromptLabel.setFont(new Font("SansSerif", Font.PLAIN, 12));
        passwordPromptLabel.setForeground(UITheme.TEXT_SECONDARY);

        // password input field
        passwordField = new JPasswordField();
        passwordField.setFont(new Font("SansSerif", Font.PLAIN, 14));
        passwordField.setForeground(UITheme.TEXT);
        passwordField.setBorder(new EmptyBorder(6, 12, 6, 8));
        passwordField.setOpaque(false);             // background transparent
        passwordField.setEchoChar('\u2022');        // hides password with bullet character

        // creates the button that toggles password visibility
        togglePasswordButton = new JButton("Show");
        togglePasswordButton.setFont(new Font("SansSerif", Font.BOLD, 12));
        togglePasswordButton.setForeground(TEAL_PRIMARY);
        togglePasswordButton.setContentAreaFilled(false);
        togglePasswordButton.setBorderPainted(false);
        togglePasswordButton.setFocusPainted(false);
        togglePasswordButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        togglePasswordButton.setBorder(new EmptyBorder(0, 8, 0, 12));

        // wraps password field and show/hide button inside a rounded border
        passwordContainer = new RoundedInputWrapper(10);
        passwordContainer.setLayout(new BorderLayout());
        passwordContainer.setPreferredSize(new Dimension(200, 40));
        passwordContainer.add(passwordField, BorderLayout.CENTER);
        passwordContainer.add(togglePasswordButton, BorderLayout.EAST);

        // step 3: side-by-side algorithm cards (shown only when alias has NO existing key)
        // dynamically create a card for each supported algorithm
        for (int i = 0; i < algorithmComboBox.getItemCount(); i++) {
            String algorithm = algorithmComboBox.getItemAt(i);
            AlgorithmInfo info = signingWorkflow.getAlgorithmInfo(algorithm);
            AlgorithmCard card = new AlgorithmCard(
                algorithm,
                info.title(),
                info.parameters(),
                info.description()
            );

            card.setSelected(i == 0);
            algorithmCards.put(algorithm, card);
        }

        // footer & primary CTA button
        statusDot = new StatusDot(STATUS_READY);
        statusLabel = new JLabel("Ready — Select a document, enter an alias, and provide a password.");
        statusLabel.setFont(new Font("SansSerif", Font.PLAIN, 13));
        statusLabel.setForeground(UITheme.TEXT_SECONDARY);

        // creates main signing button
        signButton = new ModernButton("Sign Your Document", TEAL_PRIMARY, TEAL_HOVER, Color.WHITE, TEAL_PRIMARY);
        signButton.setFont(new Font("SansSerif", Font.BOLD, 14));
        signButton.setPreferredSize(new Dimension(225, 42));
    }

    /**
     * connects user actions to handler methods
     */
    private void attachEventListeners() {
        // checks whether <alias>.key exists whenever the user types or edits the alias
        aliasField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                evaluateAliasState();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                evaluateAliasState();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                evaluateAliasState();
            }
        });

        // highlights alias container border on focus
        aliasField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                aliasContainer.setFocused(true);
            }

            @Override
            public void focusLost(FocusEvent e) {
                aliasContainer.setFocused(false);
            }
        });

        // attach selection behavior to every algorithm card
        algorithmCards.forEach((algorithm, card) -> {

            card.addMouseListener(new MouseAdapter() {

                @Override
                public void mousePressed(MouseEvent e) {
                    selectAlgorithm(algorithm);
                }
            });
        });

        // connect buttons to their respective methods
        browseButton.addActionListener(e -> handleBrowseDocument());            // opens the file selection window
        clearFileButton.addActionListener(e -> clearSelectedDocument());        // removes the selected document

        // highlights password container border on focus
        passwordField.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                passwordContainer.setFocused(true);
            }

            @Override
            public void focusLost(FocusEvent e) {
                passwordContainer.setFocused(false);
            }
        });

        // show/hide password
        togglePasswordButton.addActionListener(e -> {
            passwordVisible = !passwordVisible;
            passwordField.setEchoChar(passwordVisible ? (char) 0 : '\u2022');
            togglePasswordButton.setText(passwordVisible ? "Hide" : "Show");
        });

        // connects main button to signing process
        signButton.addActionListener(e -> handleSignDocument());
    }

    /**
     * clears the currently selected document
     */
    private void clearSelectedDocument() {

        // reset selected document references
        selectedFile = null;
        selectedDocumentId = -1;

        // clear document field
        documentField.setText("");

        // reset dropzone display
        dropzonePanel.setHasFile(false);
        dropTitleLabel.setText("Drag and drop your document here");
        dropMetaLabel.setText("or browse files from your computer");

        // reset hash preview
        hashPreviewLabel.setText("SHA-256: Waiting for document...");
        hashPreviewLabel.setForeground(UITheme.TEXT_SECONDARY);

        // hide clear button
        clearFileButton.setVisible(false);

        // update status
        setStatus("No document selected.", STATUS_READY, false);

        revalidate();
        repaint();
    }

    /**
     * checks if {@code <alias>}.key exists and adapts the UI automatically
     */
    private void evaluateAliasState() {
        String rawAlias = aliasField.getText().trim();

        if (rawAlias.isEmpty()) {
            aliasHasExistingKey = false;
            aliasStatusBadge.setText("Enter alias");
            aliasStatusBadge.setForeground(UITheme.TEXT_SECONDARY);
            passwordPromptLabel.setText("Password:");
            algorithmSectionPanel.setVisible(false);
            signButton.setText("Sign Your Document");
            revalidate();
            repaint();
            return;
        }

        // sanitize alias to prevent path traversal characters
        String safeAlias = sanitizeAlias(rawAlias);
        File privateKeyFile = getPrivateKeyFile(safeAlias);

        if (privateKeyFile.exists() && privateKeyFile.isFile()) {
            // WORKFLOW 1: existing key pair found -> hide algorithm cards, unlock & sign
            aliasHasExistingKey = true;
            aliasStatusBadge.setText("Existing key found (" + safeAlias + ".key)");
            aliasStatusBadge.setForeground(TEAL_PRIMARY);
            passwordPromptLabel.setText("Enter password to decrypt " + safeAlias + ".key:");
            algorithmSectionPanel.setVisible(false);
            signButton.setText("Unlock Key & Sign");
        } else {
            // WORKFLOW 2: no existing key found -> reveal RSA/ECDSA cards, generate & sign
            aliasHasExistingKey = false;
            aliasStatusBadge.setText("New alias — will generate key pair");
            aliasStatusBadge.setForeground(AMBER_TEXT);
            passwordPromptLabel.setText("Create a password to encrypt " + safeAlias + ".key:");
            algorithmSectionPanel.setVisible(true);
            signButton.setText("Generate Key Pair & Sign");
        }

        revalidate();
        repaint();
    }

    /**
     * returns the expected private key file path for a given alias (e.g., keys/gail_001.key)
     */
    public File getPrivateKeyFile(String alias) {
        return new File(PRIVATE_KEY_STORAGE_DIR, sanitizeAlias(alias) + ".key");
    }

    /**
     * returns the expected public key file path for a given alias (e.g., keys/gail_001.pub)
     */
    public File getPublicKeyFile(String alias) {
        return new File(PUBLIC_KEY_STORAGE_DIR, sanitizeAlias(alias) + ".pub");
    }

    /**
     * keeps only safe filename characters for aliases (letters, numbers, underscore, hyphen)
     */
    private String sanitizeAlias(String alias) {
        return alias.replaceAll("[^a-zA-Z0-9_-]", "");
    }

    /**
     * synchronizes the selected algorithm with the backing dropdown and selection cards
     */
    private void selectAlgorithm(String algo) {
        if (!algorithmCards.containsKey(algo)) { return; }

        algorithmComboBox.setSelectedItem(algo);
        algorithmCards.forEach((algorithm, card) -> card.setSelected(algorithm.equals(algo)));

        setStatus(
            "New key pair algorithm set to " + algo + ".",
            STATUS_READY,
            false
        );
    }

    /**
     * opens the computer's file selection window
     */
    private void handleBrowseDocument() {
        JFileChooser fileChooser = new JFileChooser();                          // creates a file chooser
        fileChooser.setDialogTitle("Select Document to Sign");                  // title display
        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {  // checks whether the user actually selected a file
            loadDocumentFile(fileChooser.getSelectedFile());                    // gets the selected file and passes to loadDocumentFile()
        }
    }

    /**
     * Handles a selected document
     */
    private void loadDocumentFile(File file) {

        // Validate file
        if (file == null || !file.exists() || !file.isFile()) {
            setStatus("Invalid file selected.", STATUS_ERROR, true);
            return;
        }

        try {
            // Import the document into the application's document storage
            StoredDocument storedDocument =
                documentManagement.importFile(file.toPath());

            // Save its generated database ID
            selectedDocumentId = storedDocument.id();

            // Store the selected file
            selectedFile = file;
            documentField.setText(file.getAbsolutePath());

            // Update the dropzone
            dropzonePanel.setHasFile(true);
            dropTitleLabel.setText(file.getName());

            String parentPath = file.getParent() != null
                ? file.getParent()
                : "";

            dropMetaLabel.setText(
                formatFileSize(file.length()) + "  •  " + parentPath
            );

            clearFileButton.setVisible(true);

            computeFileDigestAsync(file);

            setStatus(
                "Document ready: " + file.getName(),
                STATUS_READY,
                false
            );

        } catch (Exception e) {
            selectedDocumentId = -1;

            setStatus(
                "Could not import document: " + e.getMessage(),
                STATUS_ERROR,
                true
            );
        }
    }

    /**
     * computes the document's SHA-256 hash in the background
     */
    private void computeFileDigestAsync(File file) {

        // show that hashing is in progress
        hashPreviewLabel.setText("SHA-256: Computing...");
        hashPreviewLabel.setForeground(UITheme.TEXT_SECONDARY);

        SwingWorker<String, Void> worker = new SwingWorker<>() {

            @Override
            protected String doInBackground() throws Exception {

                // read the document's original bytes
                byte[] documentData = Files.readAllBytes(file.toPath());

                // generate its SHA-256 hash
                HashingService hashingService = new HashingService();
                byte[] hash = hashingService.hash(documentData);

                // convert the hash into hexadecimal format
                return HexFormat.of().formatHex(hash);
            }

            @Override
            protected void done() {
                try {
                    String hash = get();

                    // display the computed SHA-256 hash
                    hashPreviewLabel.setText("SHA-256: " + hash);
                    hashPreviewLabel.setForeground(UITheme.TEXT_SECONDARY);

                } catch (Exception e) {
                    hashPreviewLabel.setText("SHA-256: Unable to calculate");
                    hashPreviewLabel.setForeground(STATUS_ERROR);

                    setStatus(
                        "Could not calculate document hash.",
                        STATUS_ERROR,
                        true
                    );
                }
            }
        };

        worker.execute();
    }


    /**
     * Connected to sign button — executes either Existing Key Unlock or New Key Generation
     */
    private void handleSignDocument() {

        // 1. Validate document
        if (selectedFile == null || !selectedFile.exists()) {
            setStatus("Please select a document.", STATUS_ERROR, true);
            return;
        }

        // 2. Validate alias
        String rawAlias = aliasField.getText().trim();
        String safeAlias = sanitizeAlias(rawAlias);

        if (safeAlias.isEmpty()) {
            setStatus("Please enter a valid alias.", STATUS_ERROR, true);
            return;
        }

        // 3. Validate password
        char[] password = passwordField.getPassword();

        if (password == null || password.length == 0) {
            setStatus("Please enter your password.", STATUS_ERROR, true);
            return;
        }

        File privKeyFile = getPrivateKeyFile(safeAlias);

        try {

            if (privKeyFile.exists()) {

                // WORKFLOW 1: EXISTING KEY

                PrivateKey privateKey = keyMang.getPrivateKey(
                    safeAlias, password
                );

                SigningResult result = signingWorkflow.signDocument(
                    selectedDocumentId, safeAlias, privateKey
                );

                boolean exported = exportSignature(result);

                if (exported) {
                    setStatus(
                        "Successfully signed and exported "
                            + selectedFile.getName() + ".",
                        TEAL_PRIMARY,
                        false
                    );
                } else {
                    setStatus(
                        "Document signed successfully. Signature was not exported.",
                        STATUS_READY,
                        false
                    );
                }

            } else {

                // WORKFLOW 2: NEW KEY

                String chosenAlgo = getSelectedAlgorithm();

                if (chosenAlgo == null || chosenAlgo.isBlank()) {
                    setStatus(
                        "Please select a signature algorithm.",
                        STATUS_ERROR,
                        true
                    );
                    return;
                }

                String keyAlgorithm = signingWorkflow.resolveKeyAlgorithm(chosenAlgo);

                System.out.println("STEP 1: Generating keys...");

                // Pass a copy because key generation clears the supplied password.
                char[] passwordForGeneration = password.clone();

                keyMang.createPersistentKey(
                    safeAlias,
                    passwordForGeneration,
                    keyAlgorithm
                );

                System.out.println("STEP 1 SUCCESS");

                System.out.println("STEP 2: Retrieving private key...");

                PrivateKey privateKey = keyMang.getPrivateKey(
                    safeAlias, password
                );

                System.out.println("STEP 2 SUCCESS");

                System.out.println("STEP 3: Signing document...");

                SigningResult result = signingWorkflow.signDocument(
                    selectedDocumentId, safeAlias, privateKey
                );

                System.out.println("STEP 3 SUCCESS");

                boolean exported = exportSignature(result);

                evaluateAliasState();

                if (exported) {
                    setStatus(
                        "Generated " + chosenAlgo
                            + " keys, signed, and exported "
                            + selectedFile.getName() + ".",
                        TEAL_PRIMARY,
                        false
                    );
                } else {
                    setStatus(
                        "Keys generated and document signed. "
                            + "Signature was not exported.",
                        STATUS_READY,
                        false
                    );
                }
            }

        } catch (Exception ex) {

            ex.printStackTrace();

            String errorMessage = "Signing failed. Please try again.";

            if (ex.getMessage() != null) {

                String exceptionMessage = ex.getMessage().toLowerCase();

                if (exceptionMessage.contains("not properly padded")) {
                    errorMessage = "Incorrect password. Unable to access the selected key.";
                }
                else if (exceptionMessage.contains("already signed")) {
                    errorMessage = "This key alias has already signed this document. Please select a different document or alias.";
                }
            }

            setStatus(
                errorMessage,
                STATUS_ERROR,
                true
            );
        } finally {

            Arrays.fill(password, '\0');
        }
    }



    /**
     * Lets the user choose a destination and base filename while keeping the
     * signature extension fixed. Returns null when export is cancelled.
     */
    private File chooseSignatureExportFile() {
        JTextField filenameField = new JTextField(selectedFile.getName(), 24);
        JLabel extensionLabel = new JLabel(".sig");
        JPanel filenameRow = new JPanel(new BorderLayout(6, 0));
        filenameRow.add(filenameField, BorderLayout.CENTER);
        filenameRow.add(extensionLabel, BorderLayout.EAST);

        JTextField folderField = new JTextField(
                selectedFile.getAbsoluteFile().getParent(), 24);
        folderField.setEditable(false);
        JButton browseFolder = new JButton("Browse...");
        browseFolder.addActionListener(e -> {
            JFileChooser folderChooser = new JFileChooser(new File(folderField.getText()));
            folderChooser.setDialogTitle("Select Export Folder");
            folderChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            if (folderChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {
                folderField.setText(folderChooser.getSelectedFile().getAbsolutePath());
            }
        });

        JPanel folderRow = new JPanel(new BorderLayout(6, 0));
        folderRow.add(folderField, BorderLayout.CENTER);
        folderRow.add(browseFolder, BorderLayout.EAST);

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.add(new JLabel("File name"));
        form.add(filenameRow);
        form.add(new JLabel("Save to folder"));
        form.add(folderRow);

        Object[] options = {"Save", "Cancel"};
        while (JOptionPane.showOptionDialog(
                this, form, "Export Digital Signature",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE,
                null, options, options[0]) == 0) {
            String filename = filenameField.getText().trim();
            if (filename.isEmpty() || filename.equals(".") || filename.equals("..")
                    || filename.chars().anyMatch(c -> c < 32 || "<>:\"/\\|?*".indexOf(c) >= 0)) {
                JOptionPane.showMessageDialog(this,
                        "Enter a valid file name without path separators.",
                        "Invalid File Name", JOptionPane.WARNING_MESSAGE);
                continue;
            }

            File folder = new File(folderField.getText());
            if (!folder.isDirectory()) {
                JOptionPane.showMessageDialog(this,
                        "Select an existing destination folder.",
                        "Invalid Folder", JOptionPane.WARNING_MESSAGE);
                continue;
            }

            return new File(folder, filename + ".sig");
        }
        return null;
    }

    private boolean exportSignature(SigningResult result) {
        File outputFile = chooseSignatureExportFile();
        if (outputFile == null) {
            return false;
        }

        // Ask before overwriting an existing file.
        if (outputFile.exists()) {
            int overwrite = JOptionPane.showConfirmDialog(
                this,
                "This file already exists. Do you want to replace it?",
                "Confirm Overwrite",
                JOptionPane.YES_NO_OPTION
            );

            if (overwrite != JOptionPane.YES_OPTION) {
                return false;
            }
        }

        try {
            Files.write(
                outputFile.toPath(),
                result.signature(),
                java.nio.file.StandardOpenOption.CREATE,
                java.nio.file.StandardOpenOption.TRUNCATE_EXISTING
            );

            return true;

        } catch (IOException ex) {
            setStatus(
                "Signature was created, but export failed: " + ex.getMessage(),
                STATUS_ERROR,
                true
            );

            return false;
        }
    }

    // getter helpers for backend integration
    public String getEnteredAlias() {
        return sanitizeAlias(aliasField.getText().trim());
    }

    public char[] getEnteredPassword() {
        return passwordField.getPassword();
    }

    public String getSelectedAlgorithm() {
        return (String) algorithmComboBox.getSelectedItem();
    }

    public boolean hasExistingKeyForAlias() {
        return aliasHasExistingKey;
    }

    // updates status display
    private void setStatus(String message, Color indicatorColor, boolean isError) {
        statusDot.setColor(indicatorColor);
        statusLabel.setText(message);
        statusLabel.setForeground(isError ? STATUS_ERROR : UITheme.TEXT_SECONDARY);
    }

    /**
     * determines where the components appear on the screen
     */
    private void setupLayout() {
        // configure main panel
        setLayout(new BorderLayout(0, 14));
        setBackground(UITheme.BACKGROUND);
        setBorder(new EmptyBorder(20, 32, 20, 32));

        // header section
        JPanel headerPanel = new JPanel();
        headerPanel.setLayout(new BoxLayout(headerPanel, BoxLayout.Y_AXIS));
        headerPanel.setOpaque(false);
        titleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        subtitleLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        headerPanel.add(titleLabel);
        headerPanel.add(Box.createVerticalStrut(4));
        headerPanel.add(subtitleLabel);

        // places the entire section at the top of the signing panel
        add(headerPanel, BorderLayout.NORTH);

        // main card container
        JPanel centerAnchor = new JPanel(new BorderLayout());
        centerAnchor.setOpaque(false);

        RoundedPanel mainCard = new RoundedPanel(14, CARD_SURFACE, BORDER_SUBTLE, true);
        mainCard.setLayout(new GridBagLayout());
        mainCard.setBorder(new EmptyBorder(18, 24, 18, 24));

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.weightx = 1.0;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        gbc.anchor = GridBagConstraints.WEST;

        // step 1: select a document
        gbc.gridy = 0;
        gbc.insets = new Insets(0, 0, 6, 0);
        mainCard.add(new StepHeader("1", "Select a Document"), gbc);

        dropzonePanel = createDocumentDropzone();
        dropzonePanel.setBorder(new EmptyBorder(12, 18, 12, 18));
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 14, 0);
        mainCard.add(dropzonePanel, gbc);

        // step 2: signer alias & password
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 6, 0);
        mainCard.add(new StepHeader("2", "Signer Alias & Password"), gbc);

        // side-by-side grid for Alias (left) and Password (right) so the layout stays compact
        JPanel credentialsGrid = new JPanel(new GridLayout(1, 2, 14, 0));
        credentialsGrid.setOpaque(false);

        // left column: Alias
        JPanel aliasColumn = new JPanel(new BorderLayout(0, 4));
        aliasColumn.setOpaque(false);
        JLabel aliasPrompt = new JLabel("Key Alias (e.g., gail_001):");
        aliasPrompt.setFont(new Font("SansSerif", Font.PLAIN, 12));
        aliasPrompt.setForeground(UITheme.TEXT_SECONDARY);
        aliasColumn.add(aliasPrompt, BorderLayout.NORTH);
        aliasColumn.add(aliasContainer, BorderLayout.CENTER);

        // right column: Password
        JPanel passwordColumn = new JPanel(new BorderLayout(0, 4));
        passwordColumn.setOpaque(false);
        passwordColumn.add(passwordPromptLabel, BorderLayout.NORTH);
        passwordColumn.add(passwordContainer, BorderLayout.CENTER);

        credentialsGrid.add(aliasColumn);
        credentialsGrid.add(passwordColumn);

        gbc.gridy = 3;
        gbc.insets = new Insets(0, 0, 14, 0);
        mainCard.add(credentialsGrid, gbc);

        // step 3: choose a signature algorithm (shown only when alias does NOT have an existing key)
        algorithmSectionPanel = new JPanel(new BorderLayout(0, 6));
        algorithmSectionPanel.setOpaque(false);
        algorithmSectionPanel.add(new StepHeader("3", "Choose a Signature Algorithm for New Key Pair"), BorderLayout.NORTH);

        // dynamically arrange algorithm cards in two columns
        JPanel algoGrid = new JPanel(
            new GridLayout(0, 2, 14, 10)
        );
        algoGrid.setOpaque(false);
        for (AlgorithmCard card : algorithmCards.values()) {
            card.setBorder(new EmptyBorder(12, 16, 12, 16));
            algoGrid.add(card);
        }

        algorithmSectionPanel.add(algoGrid, BorderLayout.CENTER);
        algorithmSectionPanel.setVisible(false);        // hidden until a new/unknown alias is typed

        gbc.gridy = 4;
        gbc.insets = new Insets(0, 0, 16, 0);
        mainCard.add(algorithmSectionPanel, gbc);

        // bottom row: status on left, primary CTA button on bottom right
        JPanel footerBar = new JPanel(new BorderLayout(16, 0));
        footerBar.setOpaque(false);
        footerBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(1, 0, 0, 0, BORDER_SUBTLE),
                new EmptyBorder(14, 0, 0, 0)
        ));

        JPanel statusGroup = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 10));
        statusGroup.setOpaque(false);
        statusGroup.add(statusDot);
        statusGroup.add(statusLabel);

        footerBar.add(statusGroup, BorderLayout.CENTER);
        footerBar.add(signButton, BorderLayout.EAST);

        gbc.gridy = 5;
        gbc.insets = new Insets(0, 0, 0, 0);
        mainCard.add(footerBar, gbc);

        centerAnchor.add(mainCard, BorderLayout.NORTH);

        // wrap in a borderless scroll pane so the bottom button is never clipped on any screen size
        JScrollPane scrollPane = new JScrollPane(centerAnchor);
        scrollPane.setBorder(null);
        scrollPane.setOpaque(false);
        scrollPane.getViewport().setOpaque(false);
        scrollPane.getVerticalScrollBar().setUnitIncrement(16);

        add(scrollPane, BorderLayout.CENTER);
    }

    /** Assembles signing-specific labels and actions for the reusable dropzone. */
    private FileDropzone createDocumentDropzone() {
        JPanel infoStack = new JPanel();
        infoStack.setLayout(new BoxLayout(infoStack, BoxLayout.Y_AXIS));
        infoStack.setOpaque(false);
        infoStack.add(dropTitleLabel);
        infoStack.add(Box.createVerticalStrut(3));
        infoStack.add(dropMetaLabel);
        infoStack.add(Box.createVerticalStrut(6));
        infoStack.add(hashPreviewLabel);

        JPanel actions = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 8));
        actions.setOpaque(false);
        actions.add(clearFileButton);
        actions.add(browseButton);

        return new FileDropzone(infoStack, actions,
                this::handleBrowseDocument,
                this::loadDocumentFile,
                () -> setStatus("Could not read dropped file.", STATUS_ERROR, true));
    }

    /**
     * converts file size into a readable format
     */
    private String formatFileSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        char pre = "KMGTPE".charAt(exp - 1);
        return String.format("%.1f %sB", bytes / Math.pow(1024, exp), pre);
    }
}
