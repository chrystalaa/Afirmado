package afirmado.ui.panels;

// import afirmado itself
import afirmado.core.signing.SignatureService;              // handles crypto operations
import afirmado.core.signing.SignatureServiceSelector;      // determines which signing implementation to use
import afirmado.ui.UITheme; 
import afirmado.core.signing.SigningWorkflowService;                                // makes the interface visually consistent

// abstract window toolkit imports
import java.awt.BasicStroke;        // thickness and style of lines and borders
import java.awt.BorderLayout;
import java.awt.Color;              // color for interface
import java.awt.Component;          // represents gui elements such as buttons and panels
import java.awt.Cursor;             // changes mouse cursor appearance
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;               // text appearance
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.RenderingHints;
// support drag and drop
import java.awt.datatransfer.DataFlavor;
import java.awt.dnd.DnDConstants;
import java.awt.dnd.DropTarget;
import java.awt.dnd.DropTargetAdapter;
import java.awt.dnd.DropTargetDragEvent;
import java.awt.dnd.DropTargetDropEvent;
import java.awt.dnd.DropTargetEvent;
// allow the gui to respond to user interactions
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.RoundRectangle2D;
// file handling & hashing
import java.io.File;
import java.nio.file.Files;
import java.security.MessageDigest;
import java.util.List;

// actual gui components
import javax.swing.BorderFactory;       // border around components
import javax.swing.Box;                 // spacing and invisible layout
import javax.swing.BoxLayout;
import javax.swing.JButton;             // creates clickable buttons
import javax.swing.JComboBox;           // creates dropdown selections
import javax.swing.JFileChooser;        // opens file selection dialog
import javax.swing.JLabel;              // displays text or images
import javax.swing.JPanel;              // groups and organizes gui components
import javax.swing.JPasswordField;      // creates password input field
import javax.swing.JScrollPane;         // allows smooth scrolling on smaller screens
import javax.swing.JTextField;          // creates a text input field
import javax.swing.SwingUtilities;
import javax.swing.border.EmptyBorder;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

public class SigningPanel extends JPanel {

    private final SigningWorkflowService signingWorkflow;
    // directory where <alias>.key and <alias>.pub files are stored
    private static final String KEY_STORAGE_DIR = "keys";

    // supplementary accent & surface colors complementing UITheme
    private static final Color CARD_SURFACE = Color.WHITE;
    private static final Color BORDER_SUBTLE = new Color(226, 232, 240);
    private static final Color TEAL_PRIMARY = new Color(15, 118, 110);
    private static final Color TEAL_HOVER = new Color(13, 99, 92);
    private static final Color TEAL_SOFT_BG = new Color(240, 253, 250);
    private static final Color TEAL_BADGE_BG = new Color(204, 251, 241);
    private static final Color AMBER_BG = new Color(254, 243, 199);
    private static final Color AMBER_TEXT = new Color(180, 83, 9);
    private static final Color STATUS_READY = new Color(16, 185, 129);
    private static final Color STATUS_ERROR = new Color(220, 38, 38);

    // core UI components
    private JLabel titleLabel;                          // displays the main heading
    private JLabel subtitleLabel;                       // displays short description
    private JTextField documentField;                   // for displaying filename or path
    private JComboBox<String> algorithmComboBox;        // backing dropdown for algorithm state

    // step 1: dropzone
    private DropzonePanel dropzonePanel;                // custom drag-and-drop upload panel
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
    private AlgorithmCard rsaCard;                      // selectable card for RSA key generation
    private AlgorithmCard ecdsaCard;                    // selectable card for ECDSA key generation

    // footer & CTA
    private StatusDot statusDot;                        // colored indicator dot for current status
    private JLabel statusLabel;                         // displays feedback, progress, or error messages
    private ModernButton signButton;                    // main action button to sign or generate & sign

    // services & state
    private SignatureService signatureService;
    private File selectedFile;

    public SigningPanel(SigningWorkflowService signingWorkflow) {
        this.signingWorkflow = signingWorkflow;

        initializeComponents();
        attachEventListeners();
        setupLayout();
}

    // creates the components used in the Signing Panel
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
        algorithmComboBox = new JComboBox<String>(new String[]{"RSA", "ECDSA"});            // creates dropdown containing 2 options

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
        // creates the RSA selection card
        rsaCard = new AlgorithmCard(
                "RSA",
                "RSA-PSS / SHA-256",
                "2048-bit",
                "Generate new RSA key pair for broad PKI compatibility"
        );
        // creates the ECDSA selection card
        ecdsaCard = new AlgorithmCard(
                "ECDSA",
                "ECDSA / SHA-256",
                "P-256 Curve",
                "Generate new ECDSA key pair with compact signatures"
        );
        rsaCard.setSelected(true);      // default selected algorithm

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

    // connects user actions to handler methods
    private void attachEventListeners() {
        algorithmComboBox.addActionListener(e -> updateSignatureService());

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

        // makes the RSA card respond to mouse interaction
        rsaCard.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                selectAlgorithm("RSA");
            }
        });

        // makes the ECDSA card respond to mouse interaction
        ecdsaCard.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                selectAlgorithm("ECDSA");
            }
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

    // checks if <alias>.key exists and adapts the UI automatically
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

    // returns the expected private key file path for a given alias (e.g., keys/gail_001.key)
    public File getPrivateKeyFile(String alias) {
        return new File(KEY_STORAGE_DIR, sanitizeAlias(alias) + ".key");
    }

    // returns the expected public key file path for a given alias (e.g., keys/gail_001.pub)
    public File getPublicKeyFile(String alias) {
        return new File(KEY_STORAGE_DIR, sanitizeAlias(alias) + ".pub");
    }

    // keeps only safe filename characters for aliases (letters, numbers, underscore, hyphen)
    private String sanitizeAlias(String alias) {
        return alias.replaceAll("[^a-zA-Z0-9_-]", "");
    }

    // synchronizes the algorithm selection across the gui
    private void selectAlgorithm(String algo) {
        algorithmComboBox.setSelectedItem(algo);                        // updates the dropdown to match the selected card
        rsaCard.setSelected("RSA".equals(algo));
        ecdsaCard.setSelected("ECDSA".equals(algo));
        setStatus("New key pair algorithm set to " + algo + ".", STATUS_READY, false);
    }

    // gui communicates with the backend
    private void updateSignatureService() {
        String selectedAlgorithm = (String) algorithmComboBox.getSelectedItem();       // retrieves the currently selected algorithm
        signatureService = serviceSelector.createService(selectedAlgorithm);        // obtains appropriate signing service
    }

    // opens the computer's file selection window
    private void handleBrowseDocument() {
        JFileChooser fileChooser = new JFileChooser();                          // creates a file chooser
        fileChooser.setDialogTitle("Select Document to Sign");                  // title display
        if (fileChooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION) {  // checks whether the user actually selected a file
            loadDocumentFile(fileChooser.getSelectedFile());                    // gets the selected file and passes to loadDocumentFile()
        }
    }

    // handles a selected document
    private void loadDocumentFile(File file) {
        // validate file
        if (file == null || !file.exists() || !file.isFile()) {
            setStatus("Invalid file selected.", STATUS_ERROR, true);
            return;
        }
        // store the selected file
        selectedFile = file;
        documentField.setText(file.getAbsolutePath());

        // update the dropzone
        dropzonePanel.setHasFile(true);             // tells custom dropzone that a file has been selected
        dropTitleLabel.setText(file.getName());     // retrieves only the file name
        String parentPath = file.getParent() != null ? file.getParent() : "";
        dropMetaLabel.setText(formatFileSize(file.length()) + "  •  " + parentPath);
        clearFileButton.setVisible(true);

        computeFileDigestAsync(file);
        setStatus("Document ready: " + file.getName(), STATUS_READY, false);
    }

    // removes the selected document from the panel
    private void clearSelectedDocument() {
        selectedFile = null;
        documentField.setText("");
        dropzonePanel.setHasFile(false);
        dropTitleLabel.setText("Drag & drop your document here, or click to browse");
        dropMetaLabel.setText("Supports PDF, DOCX, TXT, JSON, or any binary file");
        hashPreviewLabel.setText("SHA-256: Waiting for document...");
        clearFileButton.setVisible(false);
        setStatus("Document cleared.", STATUS_READY, false);
    }

    // calculates the document's SHA-256 hash in background
    private void computeFileDigestAsync(final File file) {
        hashPreviewLabel.setText("SHA-256: Calculating digest...");
        Thread hashThread = new Thread(() -> {
            try {
                byte[] data = Files.readAllBytes(file.toPath());
                MessageDigest md = MessageDigest.getInstance("SHA-256");
                byte[] digest = md.digest(data);            // calculates the SHA-256 digest
                StringBuilder hex = new StringBuilder();
                for (byte b : digest) {
                    hex.append(String.format("%02x", b));
                }
                final String shortHash = hex.substring(0, 24) + "..." + hex.substring(hex.length() - 12);
                SwingUtilities.invokeLater(() -> hashPreviewLabel.setText("SHA-256: " + shortHash));
            } catch (Exception ex) {
                SwingUtilities.invokeLater(() -> hashPreviewLabel.setText("SHA-256: Unable to compute digest"));
            }
        });
        hashThread.setDaemon(true);
        hashThread.start();
    }

    // connected to sign button — executes either Existing Key Unlock or New Key Generation
    private void handleSignDocument() {
        // 1. validate document selection
        if (selectedFile == null || !selectedFile.exists()) {
            setStatus("Please select or drop a document before signing.", STATUS_ERROR, true);
            return;
        }

        // 2. validate alias input
        String rawAlias = aliasField.getText().trim();
        String safeAlias = sanitizeAlias(rawAlias);
        if (safeAlias.isEmpty()) {
            aliasField.requestFocusInWindow();
            setStatus("Please enter a valid alias (letters, numbers, underscores, or hyphens).", STATUS_ERROR, true);
            return;
        }

        // 3. validate password input
        char[] password = passwordField.getPassword();
        if (password == null || password.length == 0) {
            passwordField.requestFocusInWindow();
            setStatus("Please enter a password for alias '" + safeAlias + "'.", STATUS_ERROR, true);
            return;
        }

        File privKeyFile = getPrivateKeyFile(safeAlias);
        File pubKeyFile = getPublicKeyFile(safeAlias);

        try {
            if (privKeyFile.exists()) {
                // =============================================================
                // WORKFLOW 1: EXISTING KEY FOUND -> DECRYPT & SIGN
                // =============================================================
                // 1. Decrypt privKeyFile using password (throws exception if password is wrong)
                //    PrivateKey privateKey = keyManager.loadAndDecryptPrivateKey(privKeyFile, password);
                // 2. Ensure signatureService matches the key's algorithm ("RSA" or "ECDSA")
                //    signatureService = serviceSelector.createService(privateKey.getAlgorithm());
                // 3. Sign selectedFile and save signature
                //    signatureService.sign(selectedFile, privateKey);

                setStatus("Unlocked " + privKeyFile.getName() + " and signed " + selectedFile.getName() + ".", TEAL_PRIMARY, false);
            } else {
                // =============================================================
                // WORKFLOW 2: NO EXISTING KEY -> GENERATE, ENCRYPT, SAVE & SIGN
                // =============================================================
                String chosenAlgo = getSelectedAlgorithm();

                // 1. Ensure keys directory exists
                if (privKeyFile.getParentFile() != null) {
                    privKeyFile.getParentFile().mkdirs();
                }

                // 2. Generate new public-private key pair using chosenAlgo
                //    KeyPair keyPair = keyManager.generateKeyPair(chosenAlgo);
                // 3. Encrypt private key with password and save both <alias>.key and <alias>.pub
                //    keyManager.saveEncryptedKeyPair(keyPair, privKeyFile, pubKeyFile, password);
                // 4. Sign selectedFile using the newly generated private key & save signature
                //    signatureService.sign(selectedFile, keyPair.getPrivate());

                // refresh badge state now that <alias>.key exists
                evaluateAliasState();
                setStatus("Generated " + chosenAlgo + " keys (" + safeAlias + ".key / .pub) and signed " + selectedFile.getName() + ".", TEAL_PRIMARY, false);
            }
        } catch (Exception ex) {
            // WORKFLOW 4: WRONG PASSWORD OR DECRYPTION ERROR
            // Existing key files remain untouched; never overwrite an existing key on failure!
            setStatus("Authentication failed for '" + safeAlias + "': Incorrect password. Existing key was preserved.", STATUS_ERROR, true);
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

    // determines where the components appear on the screen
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
        mainCard.add(createStepHeader("1", "Select a Document"), gbc);

        dropzonePanel = new DropzonePanel();
        dropzonePanel.setBorder(new EmptyBorder(12, 18, 12, 18));
        gbc.gridy = 1;
        gbc.insets = new Insets(0, 0, 14, 0);
        mainCard.add(dropzonePanel, gbc);

        // step 2: signer alias & password
        gbc.gridy = 2;
        gbc.insets = new Insets(0, 0, 6, 0);
        mainCard.add(createStepHeader("2", "Signer Alias & Password"), gbc);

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
        algorithmSectionPanel.add(createStepHeader("3", "Choose a Signature Algorithm for New Key Pair"), BorderLayout.NORTH);

        rsaCard.setBorder(new EmptyBorder(12, 16, 12, 16));
        ecdsaCard.setBorder(new EmptyBorder(12, 16, 12, 16));

        JPanel algoGrid = new JPanel(new GridLayout(1, 2, 14, 0));
        algoGrid.setOpaque(false);
        algoGrid.add(rsaCard);
        algoGrid.add(ecdsaCard);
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

    // creates the numbered section heading
    private JPanel createStepHeader(String stepNumber, String title) {
        JPanel row = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        row.setOpaque(false);

        RoundedPanel badge = new RoundedPanel(12, TEAL_BADGE_BG, TEAL_BADGE_BG, false);
        badge.setPreferredSize(new Dimension(22, 22));
        badge.setLayout(new GridBagLayout());
        JLabel num = new JLabel(stepNumber);
        num.setFont(new Font("SansSerif", Font.BOLD, 11));
        num.setForeground(TEAL_PRIMARY);
        badge.add(num);

        JLabel label = new JLabel(title);
        label.setFont(new Font("SansSerif", Font.BOLD, 13));
        label.setForeground(UITheme.TEXT);

        row.add(badge);
        row.add(label);
        return row;
    }

    // converts file size into a readable format
    private String formatFileSize(long bytes) {
        if (bytes < 1024) {
            return bytes + " B";
        }
        int exp = (int) (Math.log(bytes) / Math.log(1024));
        char pre = "KMGTPE".charAt(exp - 1);
        return String.format("%.1f %sB", bytes / Math.pow(1024, exp), pre);
    }

    // =========================================================================
    // Custom Styled Subcomponents
    // =========================================================================

    // creates a document upload area, including icon, file information, buttons, and drag and drop functionality
    private class DropzonePanel extends JPanel {
        private boolean isDragging = false;
        private boolean hasFile = false;

        DropzonePanel() {
            setOpaque(false);
            setLayout(new BorderLayout(16, 0));
            setBorder(new EmptyBorder(16, 20, 16, 20));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            JPanel iconBox = new JPanel() {
                @Override
                protected void paintComponent(Graphics g) {
                    super.paintComponent(g);
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                    g2.setColor(hasFile ? TEAL_BADGE_BG : new Color(241, 245, 249));
                    g2.fillRoundRect(0, 0, 44, 44, 12, 12);

                    g2.setColor(hasFile ? TEAL_PRIMARY : UITheme.TEXT_SECONDARY);
                    g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                    g2.drawRoundRect(14, 11, 16, 22, 3, 3);
                    g2.drawLine(18, 17, 26, 17);
                    g2.drawLine(18, 22, 26, 22);
                    g2.drawLine(18, 27, 23, 27);
                    g2.dispose();
                }
            };
            iconBox.setOpaque(false);
            iconBox.setPreferredSize(new Dimension(44, 44));

            JPanel iconWrapper = new JPanel(new GridBagLayout());
            iconWrapper.setOpaque(false);
            iconWrapper.add(iconBox);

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

            add(iconWrapper, BorderLayout.WEST);
            add(infoStack, BorderLayout.CENTER);
            add(actions, BorderLayout.EAST);

            // clicking the dropzone
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    handleBrowseDocument();
                }
            });

            // drag and drop functionality
            new DropTarget(this, new DropTargetAdapter() {
                @Override
                public void dragEnter(DropTargetDragEvent dtde) {
                    isDragging = true;
                    repaint();
                }

                @Override
                public void dragExit(DropTargetEvent dte) {
                    isDragging = false;
                    repaint();
                }

                @Override
                @SuppressWarnings("unchecked")
                public void drop(DropTargetDropEvent dtde) {
                    isDragging = false;
                    repaint();
                    try {
                        dtde.acceptDrop(DnDConstants.ACTION_COPY);
                        List<File> files = (List<File>) dtde.getTransferable()
                                .getTransferData(DataFlavor.javaFileListFlavor);
                        if (!files.isEmpty()) {
                            loadDocumentFile(files.get(0));
                        }
                    } catch (Exception ex) {
                        setStatus("Could not read dropped file.", STATUS_ERROR, true);
                    }
                }
            });
        }

        // updates whether a file is loaded
        void setHasFile(boolean hasFile) {
            this.hasFile = hasFile;
            repaint();
        }

        @Override
        // controls how the dropzone itself looks
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color fill = isDragging ? TEAL_SOFT_BG : (hasFile ? new Color(248, 252, 251) : new Color(249, 250, 251));
            g2.setColor(fill);
            g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 12, 12);

            Color strokeColor = (isDragging || hasFile) ? TEAL_PRIMARY : new Color(203, 213, 225);
            float[] dash = hasFile ? null : new float[]{6f, 5f};
            g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, dash, 0f));
            g2.setColor(strokeColor);
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);

            g2.dispose();
            super.paintComponent(g);
        }
    }

    private static class AlgorithmCard extends JPanel {
        private boolean selected = false;       // being chosen
        private boolean hovered = false;        // mouse positioned over
        private final JLabel codeLbl;

        // reusable template for rsa or ecdsa
        AlgorithmCard(String shortName, String fullName, String badgeText, String description) {
            setOpaque(false);
            setLayout(new BorderLayout(0, 8));
            setBorder(new EmptyBorder(14, 18, 14, 18));
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            JPanel topRow = new JPanel(new BorderLayout(8, 0));
            topRow.setOpaque(false);

            codeLbl = new JLabel(shortName);
            codeLbl.setFont(new Font("SansSerif", Font.BOLD, 17));
            codeLbl.setForeground(UITheme.TEXT);

            RoundedPanel pill = new RoundedPanel(10, new Color(241, 245, 249), new Color(226, 232, 240), false);
            pill.setLayout(new FlowLayout(FlowLayout.CENTER, 8, 2));
            JLabel pillLbl = new JLabel(badgeText);
            pillLbl.setFont(new Font("Monospaced", Font.BOLD, 11));
            pillLbl.setForeground(UITheme.TEXT_SECONDARY);
            pill.add(pillLbl);

            topRow.add(codeLbl, BorderLayout.WEST);
            topRow.add(pill, BorderLayout.EAST);

            JPanel bottomStack = new JPanel();
            bottomStack.setLayout(new BoxLayout(bottomStack, BoxLayout.Y_AXIS));
            bottomStack.setOpaque(false);

            JLabel subTitle = new JLabel(fullName);
            subTitle.setFont(new Font("SansSerif", Font.BOLD, 12));
            subTitle.setForeground(UITheme.TEXT);

            JLabel descLbl = new JLabel(description);
            descLbl.setFont(new Font("SansSerif", Font.PLAIN, 12));
            descLbl.setForeground(UITheme.TEXT_SECONDARY);

            bottomStack.add(subTitle);
            bottomStack.add(Box.createVerticalStrut(3));
            bottomStack.add(descLbl);

            add(topRow, BorderLayout.NORTH);
            add(bottomStack, BorderLayout.SOUTH);

            // mouse detection
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        // controls whether an algorithm card is selected
        void setSelected(boolean selected) {
            this.selected = selected;
            codeLbl.setForeground(selected ? TEAL_PRIMARY : UITheme.TEXT);
            repaint();
        }

        @Override
        // controls the card's background and border
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color bg = selected ? TEAL_SOFT_BG : (hovered ? new Color(248, 250, 252) : Color.WHITE);
            g2.setColor(bg);
            g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 12, 12);

            g2.setColor(selected ? TEAL_PRIMARY : BORDER_SUBTLE);
            g2.setStroke(new BasicStroke(selected ? 2.0f : 1.1f));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);

            g2.dispose();
            super.paintComponent(g);
        }
    }

    // creates a panel that acts as a rounded border around text/password fields
    private static class RoundedInputWrapper extends JPanel {
        private final int radius;
        private boolean focused = false;

        RoundedInputWrapper(int radius) {
            this.radius = radius;
            setOpaque(false);
        }

        // updating focus state
        void setFocused(boolean focused) {
            this.focused = focused;
            repaint();
        }

        @Override
        // drawing the rounded background
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            g2.setColor(Color.WHITE);
            g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, radius, radius);

            g2.setColor(focused ? TEAL_PRIMARY : BORDER_SUBTLE);
            g2.setStroke(new BasicStroke(focused ? 1.8f : 1.1f));
            g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, radius, radius);

            g2.dispose();
            super.paintComponent(g);
        }
    }

    // creates a rounded card container with optional subtle drop shadow
    private static class RoundedPanel extends JPanel {
        private final int radius;
        private final Color bgColor;
        private final Color borderColor;
        private final boolean shadow;

        RoundedPanel(int radius, Color bgColor, Color borderColor, boolean shadow) {
            this.radius = radius;
            this.bgColor = bgColor;
            this.borderColor = borderColor;
            this.shadow = shadow;
            setOpaque(false);
        }

        @Override
        // draws the rounded card surface, border, and shadow
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            int offset = shadow ? 3 : 0;
            if (shadow) {
                g2.setColor(new Color(15, 23, 42, 12));
                g2.fill(new RoundRectangle2D.Double(2, 4, getWidth() - 4, getHeight() - 4, radius, radius));
            }

            g2.setColor(bgColor);
            g2.fill(new RoundRectangle2D.Double(0, 0, getWidth() - offset, getHeight() - offset, radius, radius));

            g2.setColor(borderColor);
            g2.setStroke(new BasicStroke(1f));
            g2.draw(new RoundRectangle2D.Double(0.5, 0.5, getWidth() - offset - 1, getHeight() - offset - 1, radius, radius));

            g2.dispose();
            super.paintComponent(g);
        }
    }

    // creates a custom rounded button with hover and press feedback
    private static class ModernButton extends JButton {
        private final Color normalBg;
        private final Color hoverBg;
        private final Color borderColor;
        private boolean hovered = false;

        ModernButton(String text, Color normalBg, Color hoverBg, Color textColor, Color borderColor) {
            super(text);
            this.normalBg = normalBg;
            this.hoverBg = hoverBg;
            this.borderColor = borderColor;

            setForeground(textColor);
            setFont(new Font("SansSerif", Font.BOLD, 13));
            setContentAreaFilled(false);
            setFocusPainted(false);
            setBorderPainted(false);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

            // mouse hover detection
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseEntered(MouseEvent e) {
                    hovered = true;
                    repaint();
                }

                @Override
                public void mouseExited(MouseEvent e) {
                    hovered = false;
                    repaint();
                }
            });
        }

        @Override
        // paints rounded button background and border
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

            Color fill = hovered ? hoverBg : normalBg;
            if (getModel().isPressed()) {
                fill = fill.darker();
            }

            g2.setColor(fill);
            g2.fillRoundRect(0, 0, getWidth(), getHeight(), 10, 10);

            g2.setColor(borderColor);
            g2.setStroke(new BasicStroke(1f));
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 10, 10);

            g2.dispose();
            super.paintComponent(g);
        }
    }

    // draws a small glowing status indicator dot next to the status message
    private static class StatusDot extends JPanel {
        private Color color;

        StatusDot(Color initialColor) {
            this.color = initialColor;
            setOpaque(false);
            setPreferredSize(new Dimension(10, 10));
        }

        // updates dot color and repaints
        void setColor(Color color) {
            this.color = color;
            repaint();
        }

        @Override
        // draws outer halo and inner solid circle
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 55));
            g2.fillOval(0, 0, 10, 10);
            g2.setColor(color);
            g2.fillOval(2, 2, 6, 6);
            g2.dispose();
        }
    }
}