package afirmado.core.verification;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Objects;

/**
 * ReportExportService: Formats and exports
 * verification reports as plain text files.
 */
public class ReportExportService {

    /**
     * Converts a verification report into readable text.
     */
    public String format(VerificationReport report) {

        Objects.requireNonNull(report, "Report is required.");

        return """
                AFIRMADO
                Digital Signature Verification Report
                =====================================

                Result: %s
                Document: %s
                Algorithm: %s
                Key Alias: %s
                Document Hash (SHA-256): %s
                Timestamp: %s

                VERIFICATION FINDINGS
                -------------------------------------
                %s
                """.formatted(
                    report.getResult(),
                    displayValue(report.getDocumentName()),
                    displayValue(report.getAlgorithm()),
                    displayValue(report.getKeyId()),
                    displayValue(report.getDocumentHash()),
                    report.getTimestamp(),
                    displayValue(report.getDescription())
                );
    }

    /**
     * Writes the formatted report to the selected file.
     */
    public void export(VerificationReport report, Path path)
            throws IOException {

        Files.writeString(path, format(report));
    }

    /**
     * Handles unavailable report attributes.
     */
    private String displayValue(String value) {

        return value == null || value.isBlank()
                ? "Not available"
                : value;
    }
}