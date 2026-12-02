
package afirmado.ui.components.documents;

import afirmado.core.document.DocumentStatus;
import afirmado.ui.UITheme;

import java.awt.Color;
import java.time.format.DateTimeFormatter;

// Handles document status labels, colors, and date formatting.
final class StatusStyle {

    static final DateTimeFormatter DATE_TIME =
        DateTimeFormatter.ofPattern("MMM dd, yyyy hh:mm a");

    private StatusStyle() {
        // Prevent instantiation.
    }

    // Returns the display label for a document status.
    static String label(DocumentStatus status) {

        return switch (status) {
            case READY_FOR_SIGNING -> "Ready for Signing";
            case READY_FOR_VERIFICATION -> "Ready for Verification";
        };
    }

    // Returns the corresponding status color.
    static Color color(DocumentStatus status) {

        return switch (status) {
            case READY_FOR_SIGNING -> UITheme.WARNING;
            case READY_FOR_VERIFICATION -> UITheme.SUCCESS;
        };
    }
}
