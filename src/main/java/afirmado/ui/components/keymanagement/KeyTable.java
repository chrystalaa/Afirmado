package afirmado.ui.components.keymanagement;

import afirmado.ui.UITheme;

import java.awt.BorderLayout;
import java.awt.Font;

import java.io.IOException;
import java.nio.file.Paths;
import java.util.function.Consumer;
import java.util.regex.Pattern;

import javax.swing.BorderFactory;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.RowFilter;
import javax.swing.border.Border;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableRowSorter;


/**
 * Displays local key-pair metadata, supports filtering by alias and exposes the
 * selected key.
 */
public class KeyTable extends JPanel {

    private static final String[] COLUMNS = {"Key ID", "Algorithm", "Fingerprint", "Created", "Last Change"};
    private static final int[] COLUMN_WIDTHS = {140, 70, 360, 130, 150};

    private final Border BORDER_ACCENT = BorderFactory.createLineBorder(UITheme.PRIMARY, 1, true);

    private final String keystoreDir;
    private final JTable table = new JTable();
    private final DefaultTableModel model = new DefaultTableModel(COLUMNS, 0) {
        @Override
        public boolean isCellEditable(int row, int column) {
            return false;
        }
    };
    private final TableRowSorter<DefaultTableModel> sorter = new TableRowSorter<>(model);

    private Consumer<String[]> selectionListener;

    public KeyTable(String keystoreDir) {
        this.keystoreDir = keystoreDir;

        setLayout(new BorderLayout());
        setOpaque(false);

        table.setModel(model);
        table.setRowSorter(sorter);

        TableColumnModel columnModel = table.getColumnModel();
        for (int i = 0; i < COLUMN_WIDTHS.length; i++) {
            columnModel.getColumn(i).setPreferredWidth(COLUMN_WIDTHS[i]);
        }
        table.setFont(UITheme.BODY_FONT);
        table.getTableHeader().setReorderingAllowed(false);
        table.getTableHeader().setResizingAllowed(false);
        table.getTableHeader().setFont(UITheme.BODY_FONT.deriveFont(Font.BOLD,16f));
        table.setFillsViewportHeight(true);
        table.setRowHeight(28);

        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            if (selectionListener != null) {
                selectionListener.accept(getSelectedKey());
            }
        });

        JScrollPane scrollableTable = new JScrollPane(table);
        scrollableTable.setBorder(BORDER_ACCENT);
        scrollableTable.setViewportBorder(null);
        
        add(scrollableTable, BorderLayout.CENTER);

        refresh();
    }

    /**
     * Re-scan the keystore and repopulate the table
     */
    public void refresh() {
        model.setRowCount(0);

        KeyStoreScanner scanner = new KeyStoreScanner(
                Paths.get(keystoreDir + "public"),
                Paths.get(keystoreDir + "private"));
        try {
            for (KeyStoreScanner.KeyMetadata meta : scanner.scan()) {
                model.addRow(meta.toRow());
            }
        } catch (IOException e) {
            System.err.println("[KeyStoreScanner] Could not read keystore: " + e.getMessage());
        }
    }

    /**
     * Filter rows by Key ID (column 0); also clears the current selection
     *
     * @param text the key ID search text
     */
    public void filterByKeyId(String text) {
        table.clearSelection();

        if (text == null || text.isEmpty()) {
            sorter.setRowFilter(null);
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(text), 0));
        }
    }

    /**
     * Returns {keyId, algorithm} of the selected row, or null if none selected
     *
     * @return the selected key ID and algorithm, or null if no row is selected
     */
    public String[] getSelectedKey() {
        int viewRow = table.getSelectedRow();
        
        if (viewRow < 0) return null;

        int modelRow = table.convertRowIndexToModel(viewRow);
        return new String[] {
            String.valueOf(model.getValueAt(modelRow, 0)),
            String.valueOf(model.getValueAt(modelRow, 1))
        };
    }

    public void clearSelection() {
        table.clearSelection();
    }

    public void setSelectionListener(Consumer<String[]> listener) {
        this.selectionListener = listener;
    }
}