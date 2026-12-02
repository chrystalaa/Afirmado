
package afirmado.ui.components.documents;

import afirmado.core.document.DocumentStatus;
import afirmado.core.document.StoredDocument;
import afirmado.ui.UITheme;

import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.BorderFactory;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.util.Optional;
import java.util.function.Consumer;

public class DocumentTable extends JTable {

    private final DocumentTableModel model;

    public DocumentTable(DocumentTableModel model) {
        super(model);
        this.model = model;

        // Table behavior
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setAutoCreateRowSorter(true);
        setFillsViewportHeight(true);

        // Table appearance
        setRowHeight(44);
        setFont(UITheme.BODY_FONT);
        setBackground(UITheme.SURFACE);
        setForeground(UITheme.TEXT);

        setSelectionBackground(UITheme.ACCENT);
        setSelectionForeground(Color.WHITE);

        setGridColor(UITheme.BORDER);
        setShowGrid(true);
        setShowHorizontalLines(true);
        setShowVerticalLines(false);
        setIntercellSpacing(new Dimension(0, 1));

        setBorder(BorderFactory.createEmptyBorder());

        // Header appearance
        styleTableHeader();

        // Cell appearance
        centerTableContents();
        updateRenderers();
    }

    // Styles the table header.
    private void styleTableHeader() {

        JTableHeader header = getTableHeader();

        header.setBackground(UITheme.SURFACE);
        header.setForeground(UITheme.TEXT);
        header.setFont(UITheme.BUTTON_FONT);
        header.setPreferredSize(new Dimension(0, 46));
        header.setReorderingAllowed(false);
        header.setBorder(
            BorderFactory.createMatteBorder(
                0, 0, 1, 0, UITheme.BORDER
            )
        );

        DefaultTableCellRenderer headerRenderer =
            new DefaultTableCellRenderer();

        headerRenderer.setHorizontalAlignment(
            SwingConstants.CENTER
        );

        headerRenderer.setBackground(UITheme.SURFACE);
        headerRenderer.setForeground(UITheme.TEXT);
        headerRenderer.setFont(UITheme.BUTTON_FONT);
        headerRenderer.setOpaque(true);

        headerRenderer.setBorder(
            BorderFactory.createEmptyBorder(0, 10, 0, 10)
        );

        header.setDefaultRenderer(headerRenderer);
    }

    // Centers and adds padding to every table cell.
    public void centerTableContents() {

        DefaultTableCellRenderer centerRenderer =
            new DefaultTableCellRenderer();

        centerRenderer.setHorizontalAlignment(
            SwingConstants.CENTER
        );

        centerRenderer.setBorder(
            BorderFactory.createEmptyBorder(0, 10, 0, 10)
        );

        for (int i = 0; i < getColumnCount(); i++) {
            getColumnModel()
                .getColumn(i)
                .setCellRenderer(centerRenderer);
        }
    }

    // Applies custom rendering to the Status column.
    public void updateRenderers() {

        if (model.getColumnCount() == 5) {
            getColumnModel()
                .getColumn(2)
                .setCellRenderer(new StatusRenderer());
        }
    }

    // Returns the selected document.
    public Optional<StoredDocument> getSelectedDocument() {

        int viewRow = getSelectedRow();

        if (viewRow < 0) {
            return Optional.empty();
        }

        int modelRow = convertRowIndexToModel(viewRow);

        return Optional.of(model.getDocumentAt(modelRow));
    }

    // Notifies the listener when selection changes.
    public void onSelectionChanged(
            Consumer<Optional<StoredDocument>> listener) {

        getSelectionModel().addListSelectionListener(e -> {

            if (!e.getValueIsAdjusting()) {
                listener.accept(getSelectedDocument());
            }
        });
    }

    // Custom renderer for document status.
    private class StatusRenderer extends DefaultTableCellRenderer {

        public StatusRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);

            setBorder(
                BorderFactory.createEmptyBorder(0, 10, 0, 10)
            );
        }

        @Override
        public Component getTableCellRendererComponent(
                JTable table,
                Object value,
                boolean isSelected,
                boolean hasFocus,
                int row,
                int column) {

            Component cell = super.getTableCellRendererComponent(
                table,
                value,
                isSelected,
                hasFocus,
                row,
                column
            );

            if (isSelected) {
                cell.setForeground(Color.WHITE);
            } else {

                int modelRow = table.convertRowIndexToModel(row);

                DocumentStatus status = model.getDocumentAt(modelRow)
                    .document().getStatus();

                cell.setForeground(StatusStyle.color(status));
            }

            return cell;
        }
    }
}
