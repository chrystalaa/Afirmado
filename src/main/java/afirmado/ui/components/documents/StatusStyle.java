
package afirmado.ui.components.documents;

import afirmado.core.document.DocumentStatus;
import afirmado.ui.UITheme;

import java.awt.Color;
import java.time.format.DateTimeFormatter;

/**
 * Defines display labels, colors and date formatting for document statuses.
 */
final class StatusStyle {

    static final DateTimeFormatter DATE_TIME =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private StatusStyle() {
        // Prevent instantiation.
    }

    /**
     * Returns the display label for a document status.
     *
     * @param status the document status to match or display
     * @return the display label for the status
     */
    static String label(DocumentStatus status) {

        return switch (status) {
            case READY_FOR_SIGNING -> "Ready for signing";
            case READY_FOR_VERIFICATION -> "Ready for verification";
        };
    }

    /**
     * Returns the corresponding status color.
     *
     * @param status the document status to match or display
     * @return the color associated with the status
     */
    static Color color(DocumentStatus status) {

        return switch (status) {
            case READY_FOR_SIGNING -> UITheme.WARNING;
            case READY_FOR_VERIFICATION -> UITheme.SUCCESS;
        };
    }
}


