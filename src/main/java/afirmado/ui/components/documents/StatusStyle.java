
package afirmado.ui.components.documents;

import afirmado.core.document.DocumentStatus;
import afirmado.ui.UITheme;

import java.awt.Color;
import java.time.format.DateTimeFormatter;

// Internal helper for document status presentation.
final class StatusStyle {

    static final DateTimeFormatter DATE_TIME =
        DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private StatusStyle() {}

    static String label(DocumentStatus status) {
        return switch (status) {
            case READY_FOR_SIGNING -> "Ready for signing";
            case READY_FOR_VERIFICATION -> "Ready for verification";
        };
    }

    static Color color(DocumentStatus status) {
        return switch (status) {
            case READY_FOR_SIGNING -> UITheme.WARNING;
            case READY_FOR_VERIFICATION -> UITheme.SUCCESS;
        };
    }
}
