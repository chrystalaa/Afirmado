package afirmado.ui.panels;

import afirmado.ui.UITheme;
import afirmado.core.verification.VerificationReport;

import java.awt.*;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.Objects;
import javax.swing.*;

/**
 * ReportPanel: Displays information of a verification operation.
 */
public class ReportPanel extends JPanel{
    private final JLabel resultLabel;

    private final JTextField documentNameField;
    private final JTextField algorithmField;
    private final JTextField keyIdField;
    private final JTextField documentHashField;
    private final JTextField timestampField;

    private final JTextArea descriptionArea;

    private final JButton exportButton;

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss z")
                    .withZone(ZoneId.systemDefault());

    public ReportPanel() {

        setLayout(new BorderLayout(0, 20));
        setBackground(UITheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(
                24, 24, 24, 24));

        // Initialize display components
        resultLabel = new JLabel("No verification report available");
        resultLabel.setFont(UITheme.HEADING_FONT);
        resultLabel.setForeground(UITheme.TEXT_SECONDARY);

        documentNameField = createDisplayField();
        algorithmField = createDisplayField();
        keyIdField = createDisplayField();
        documentHashField = createDisplayField();
        timestampField = createDisplayField();

        descriptionArea = new JTextArea(3, 20);
        descriptionArea.setEditable(false);
        descriptionArea.setLineWrap(true);
        descriptionArea.setWrapStyleWord(true);
        descriptionArea.setFont(UITheme.BODY_FONT);

        exportButton = new JButton("Export Report");
        UITheme.stylePrimaryButton(exportButton);

        // Export functionality is pending.
        exportButton.setEnabled(false);

        // Assemble the panel
        add(createHeader(), BorderLayout.NORTH);
        add(createReportDetails(), BorderLayout.CENTER);
        add(createActionButtons(), BorderLayout.SOUTH);

        clearReport();
    }

    /**
     * Creates the report heading.
     */
    private JPanel createHeader() {

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);

        JLabel title = new JLabel("Verification Report");
        title.setFont(UITheme.TITLE_FONT);

        header.add(title);
        header.add(Box.createVerticalStrut(12));
        header.add(resultLabel);

        return header;
    }

    /**
     * Creates the report information section.
     */
    private JPanel createReportDetails() {

        JPanel details = new JPanel(new BorderLayout(0, 16));

        details.setBackground(UITheme.SURFACE);
        details.setBorder(BorderFactory.createEmptyBorder(
                24, 24, 24, 24));

        JPanel fields = new JPanel(new GridLayout(0, 1, 0, 12));
        fields.setOpaque(false);

        fields.add(createDetailRow(
                "Document Name", documentNameField));

        fields.add(createDetailRow(
                "Signature Algorithm", algorithmField));

        fields.add(createDetailRow(
                "Public Key ID", keyIdField));

        fields.add(createDetailRow(
                "Document Hash", documentHashField));

        fields.add(createDetailRow(
                "Timestamp", timestampField));

        JPanel descriptionPanel =
                new JPanel(new BorderLayout(0, 8));

        descriptionPanel.setOpaque(false);

        descriptionPanel.add(
                new JLabel("Description"),
                BorderLayout.NORTH);

        descriptionPanel.add(
                new JScrollPane(descriptionArea),
                BorderLayout.CENTER);

        details.add(fields, BorderLayout.NORTH);
        details.add(descriptionPanel, BorderLayout.CENTER);

        return details;
    }

    /**
     * Creates a read-only field for report information.
     */
    private JTextField createDisplayField() {

        JTextField field = new JTextField();

        field.setEditable(false);
        field.setBackground(UITheme.SURFACE);
        field.setFont(UITheme.BODY_FONT);

        return field;
    }

    /**
     * Creates a labeled report information row.
     */
    private JPanel createDetailRow(
            String label, JTextField field) {

        JPanel row = new JPanel(new BorderLayout(12, 0));
        row.setOpaque(false);

        JLabel fieldLabel = new JLabel(label);
        fieldLabel.setPreferredSize(new Dimension(160, 30));

        row.add(fieldLabel, BorderLayout.WEST);
        row.add(field, BorderLayout.CENTER);

        return row;
    }

    /**
     * Creates the report action buttons.
     */
    private JPanel createActionButtons() {

        JPanel buttons = new JPanel(
                new FlowLayout(FlowLayout.RIGHT));

        buttons.setOpaque(false);

        JButton clearButton = new JButton("Clear Report");

        clearButton.addActionListener(event -> clearReport());

        buttons.add(clearButton);
        buttons.add(exportButton);

        return buttons;
    }

    /**
     * Displays the contents of a generated verification report.
     *
     * @param report the verification report to display
     */
    public void showReport(VerificationReport report) {

        Objects.requireNonNull(report, "Report is required.");

        documentNameField.setText(
                displayValue(report.getDocumentName()));

        algorithmField.setText(
                displayValue(report.getAlgorithm()));

        keyIdField.setText(
                displayValue(report.getKeyId()));

        documentHashField.setText(
                displayValue(report.getDocumentHash()));

        timestampField.setText(
                DATE_FORMAT.format(report.getTimestamp()));

        descriptionArea.setText(
                displayValue(report.getDescription()));

        // Display the appropriate verification outcome
        switch (report.getResult()) {

            case VALID:
                resultLabel.setText("Valid Digital Signature");
                resultLabel.setForeground(UITheme.SUCCESS);
                break;

            case INVALID:
                resultLabel.setText("Invalid Digital Signature");
                resultLabel.setForeground(UITheme.ERROR);
                break;

            case ERROR:
                resultLabel.setText("Verification Error");
                resultLabel.setForeground(UITheme.WARNING);
                break;
        }

        // TODO: Enable export once exporting is implemented.
    }

    /**
     * Clears the currently displayed verification report.
     */
    public void clearReport() {

        resultLabel.setText("No verification report available");
        resultLabel.setForeground(UITheme.TEXT_SECONDARY);

        documentNameField.setText("");
        algorithmField.setText("");
        keyIdField.setText("");
        documentHashField.setText("");
        timestampField.setText("");

        descriptionArea.setText("");

        exportButton.setEnabled(false);
    }

    /**
     * Provides a display value for optional report attributes.
     */
    private String displayValue(String value) {

        return value == null || value.isBlank()
                ? "Not available"
                : value;
    }
}
