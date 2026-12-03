
package afirmado.ui.components.documents;

import afirmado.core.document.DocumentStatus;
import afirmado.core.document.StoredDocument;
import afirmado.ui.UITheme;

import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.SwingConstants;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.JTableHeader;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.util.Optional;
import java.util.function.Consumer;

// displays documents with their current status
public class DocumentTable extends JTable {

    private final DocumentTableModel model;

    public DocumentTable(DocumentTableModel model) {
        super(model);
        this.model = model;

        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        setAutoCreateRowSorter(true);
        setFillsViewportHeight(true);
        setRowHeight(36);

        // table appearance
        setBackground(UITheme.SURFACE);
        setForeground(UITheme.TEXT);
        setFont(UITheme.BODY_FONT);
        setSelectionBackground(UITheme.ACCENT);
        setSelectionForeground(Color.WHITE);
        setGridColor(UITheme.BORDER);
        setShowGrid(true);
        setIntercellSpacing(new Dimension(1, 1));

        // header appearance
        styleTableHeader();

        // cell appearance
        centerTableContents();
        updateRenderers();
    }

    private void styleTableHeader() {

        JTableHeader header = getTableHeader();

        header.setBackground(UITheme.PRIMARY);
        header.setForeground(Color.WHITE);
        header.setFont(UITheme.BUTTON_FONT);
        header.setPreferredSize(new Dimension(0, 40));
        header.setReorderingAllowed(false);

        DefaultTableCellRenderer headerRenderer =
            new DefaultTableCellRenderer();

        headerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        headerRenderer.setBackground(UITheme.PRIMARY);
        headerRenderer.setForeground(Color.WHITE);
        headerRenderer.setFont(UITheme.BUTTON_FONT);
        headerRenderer.setOpaque(true);

        header.setDefaultRenderer(headerRenderer);
    }

    // centers the contents of every column
    public void centerTableContents() {

        DefaultTableCellRenderer centerRenderer =
            new DefaultTableCellRenderer();

        centerRenderer.setHorizontalAlignment(
            SwingConstants.CENTER
        );

        for (int i = 0; i < getColumnCount(); i++) {
            getColumnModel()
                .getColumn(i)
                .setCellRenderer(centerRenderer);
        }
    }

    // applies custom rendering to the status column
    public void updateRenderers() {

        if (model.getColumnCount() == 5) {
            getColumnModel()
                .getColumn(2)
                .setCellRenderer(new StatusRenderer());
        }
    }

    // returns the selected document
    public Optional<StoredDocument> getSelectedDocument() {

        int viewRow = getSelectedRow();

        if (viewRow < 0) {
            return Optional.empty();
        }

        int modelRow = convertRowIndexToModel(viewRow);

        return Optional.of(model.getDocumentAt(modelRow));
    }

    // notifies the listener when selection changes
    public void onSelectionChanged(
            Consumer<Optional<StoredDocument>> listener) {

        getSelectionModel().addListSelectionListener(e -> {

            if (!e.getValueIsAdjusting()) {
                listener.accept(getSelectedDocument());
            }
        });
    }

    // custom renderer for document status
    private class StatusRenderer extends DefaultTableCellRenderer {

        public StatusRenderer() {
            setHorizontalAlignment(SwingConstants.CENTER);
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
                table, value, isSelected, hasFocus, row, column
            );

            if (isSelected) {
                cell.setForeground(Color.WHITE);
            } else {

                int modelRow = table.convertRowIndexToModel(row);

                DocumentStatus status =
                    model.getDocumentStatus(modelRow);

                cell.setForeground(StatusStyle.color(status));
            }

            return cell;
        }
    }
}
