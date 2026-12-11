package afirmado.ui.panels;

import afirmado.ui.UITheme;
import afirmado.events.AppEvent;
import afirmado.events.AppEventType;
import afirmado.events.EventPublisher;

import afirmado.core.verification.VerificationReport;
import afirmado.core.verification.ReportExportService;

import afirmado.persistence.repository.ReportRepository;
import afirmado.exceptions.verification.ReportStorageException;
import afirmado.ui.components.reports.ReportTableModel;

import java.awt.*;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.io.File;
import java.io.IOException;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import javax.swing.*;
import javax.swing.filechooser.FileNameExtensionFilter;

/**
 * Displays saved verification reports and details for the selected report.
 *
 * Delegates plain-text export to ReportExportService.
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

    private VerificationReport currentReport;

    private final ReportExportService reportExportService = new ReportExportService();
    private final ReportRepository reportRepository;
    private final EventPublisher eventPublisher;
    private final ReportTableModel reportTableModel = new ReportTableModel();
    private final JTable reportTable = new JTable(reportTableModel);

    
    public ReportPanel(ReportRepository reportRepository) {
        this(reportRepository, new EventPublisher());
    }

    public ReportPanel(ReportRepository reportRepository, EventPublisher eventPublisher) {
        this.eventPublisher = Objects.requireNonNull(eventPublisher);
        this.reportRepository = Objects.requireNonNull(
            reportRepository,
            "Report repository is required.");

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

        exportButton.setEnabled(false);
        exportButton.addActionListener(event -> exportReport());

        // Separate report history from the selected report details
        JSplitPane splitPane = new JSplitPane(
                JSplitPane.VERTICAL_SPLIT,
                createReportHistory(),
                new JScrollPane(createReportDetails())
        );

        splitPane.setResizeWeight(0.35);
        splitPane.setContinuousLayout(true);
        splitPane.setBorder(BorderFactory.createEmptyBorder());

        // Assemble the panel
        add(createHeader(), BorderLayout.NORTH);
        add(splitPane, BorderLayout.CENTER);
        add(createActionButtons(), BorderLayout.SOUTH);

        clearReport();
        refreshHistory();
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
                "Key Alias", keyIdField));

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

        JButton clearButton = new JButton("Clear Selection");

        clearButton.addActionListener(event -> {
            reportTable.clearSelection();
            clearReport();
        });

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
        this.currentReport = report;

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

        exportButton.setEnabled(true);
    }

    /**
     * Clears the currently displayed verification report.
     */
    public void clearReport() {
        currentReport = null;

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
     * Allows the user to export the currently displayed report.
     */
    private void exportReport() {

        if (currentReport == null) { return; }

        JFileChooser fileChooser = new JFileChooser();

        fileChooser.setDialogTitle("Export Verification Report");
        fileChooser.setSelectedFile(new File("verification-report.txt"));
        fileChooser.setFileFilter(new FileNameExtensionFilter("Text Report (*.txt)", "txt"));
        fileChooser.setAcceptAllFileFilterUsed(false);

        // Stop if the user cancels the export
        if (fileChooser.showSaveDialog(this)
                != JFileChooser.APPROVE_OPTION) {
            return;
        }

        File outputFile = fileChooser.getSelectedFile();

        // Enforce the .txt file extension
        if (!outputFile.getName()
                .toLowerCase(Locale.ROOT).endsWith(".txt")) {

            outputFile = new File(
                    outputFile.getPath() + ".txt");
        }

        // Confirm before overwriting an existing file
        if (outputFile.exists()) {
            int choice = JOptionPane.showConfirmDialog(
                    this,
                    "The file already exists. Overwrite it?",
                    "Confirm Overwrite",
                    JOptionPane.YES_NO_OPTION
            );

            if (choice != JOptionPane.YES_OPTION) {
                return;
            }
        }

        try {
            reportExportService.export(
                    currentReport,
                    outputFile.toPath());
            eventPublisher.publish(new AppEvent(AppEventType.REPORT_EXPORTED,
                    "Report exported", null, currentReport.getDocumentName(),
                    "Verification report exported successfully"));
            JOptionPane.showMessageDialog(
                    this,
                    "Verification report exported successfully.",
                    "Export Successful",
                    JOptionPane.INFORMATION_MESSAGE
            );
        } catch (IOException e) {
            JOptionPane.showMessageDialog(
                    this,
                    "Unable to export report: " + e.getMessage(),
                    "Export Failed",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }

    /**
     * Creates the report history table and handles
     * report selection.
     */
    private JPanel createReportHistory() {

        JPanel history = new JPanel(new BorderLayout(0, 12));

        history.setBackground(UITheme.SURFACE);
        history.setBorder(BorderFactory.createEmptyBorder(
                16, 16, 16, 16));

        JLabel title = new JLabel("Report History");
        title.setFont(UITheme.HEADING_FONT);

        reportTable.setFont(UITheme.BODY_FONT);
        reportTable.setRowHeight(36);
        reportTable.setFillsViewportHeight(true);

        reportTable.setSelectionMode(
                ListSelectionModel.SINGLE_SELECTION);

        reportTable.getTableHeader()
                .setReorderingAllowed(false);

        // Display the selected report
        reportTable.getSelectionModel()
                .addListSelectionListener(event -> {

            if (!event.getValueIsAdjusting()) {
                displaySelectedReport();
            }
        });

        JScrollPane scrollPane = new JScrollPane(reportTable);

        scrollPane.setPreferredSize(new Dimension(0, 180));

        history.add(title, BorderLayout.NORTH);
        history.add(scrollPane, BorderLayout.CENTER);

        return history;
    }

    /**
     * Provides a display value for optional report attributes.
     */
    private String displayValue(String value) {
        return value == null || value.isBlank()
                ? "Not available"
                : value;
    }

    /**
     * Displays the report selected from the history table.
     */
    private void displaySelectedReport() {

        int selectedRow = reportTable.getSelectedRow();

        if (selectedRow < 0) {
            clearReport();
            return;
        }

        int modelRow =
                reportTable.convertRowIndexToModel(selectedRow);

        VerificationReport report =
                reportTableModel.getReportAt(modelRow);

        showReport(report);
    }

    /**
     * Retrieves persisted reports and updates
     * the report history table.
     */
    public void refreshHistory() {

        try {

            List<VerificationReport> reports =
                    reportRepository.findAll();

            reportTable.clearSelection();

            reportTableModel.setReports(reports);

            if (!reports.isEmpty()) {

                // Automatically select the latest saved report
                reportTable.setRowSelectionInterval(0, 0);

            } else {

                clearReport();
            }

        } catch (ReportStorageException e) {

            JOptionPane.showMessageDialog(
                    this,
                    "Unable to retrieve report history: "
                            + e.getMessage(),
                    "Report History Error",
                    JOptionPane.ERROR_MESSAGE
            );
        }
    }
}
