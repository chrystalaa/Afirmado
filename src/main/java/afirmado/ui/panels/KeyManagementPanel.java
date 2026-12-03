package afirmado.ui.panels;

import afirmado.ui.UITheme;
import afirmado.ui.components.keymanagement.KeyStoreScanner;

import java.awt.*;
import java.awt.event.*;
import java.io.IOException;
import java.nio.file.Paths;
import java.util.regex.Pattern;

import javax.swing.*;
import javax.swing.event.ListSelectionEvent;
import javax.swing.event.ListSelectionListener;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.TableColumnModel;
import javax.swing.table.TableRowSorter;

public class KeyManagementPanel extends JPanel {

    private final String keystoreDir = "src/main/java/afirmado/persistence/keystore/";
    private final JTextField searchField = new JTextField();
    private final JTable keyTable = new JTable();
    private final int[] COLUMN_WIDTHS = {140, 70, 360, 130, 150};
    private TableRowSorter<DefaultTableModel> sorter;


    // Page constructor
    public KeyManagementPanel() {
        setLayout(new BorderLayout(0, 20));
        setBackground(UITheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        add(buildHeader(), BorderLayout.NORTH);

        JPanel contentPanel = new JPanel(new BorderLayout(0, 12));
        contentPanel.setOpaque(false);
        contentPanel.add(buildSearchBar(), BorderLayout.NORTH);
        contentPanel.add(buildKeyTable(), BorderLayout.CENTER);

        add(contentPanel, BorderLayout.CENTER);
    }

    // Header
    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setOpaque(false);

        header.add(buildTitleText(), BorderLayout.WEST);
        header.add(buildButtonPanel(), BorderLayout.EAST);

        return header;
    }

    // Display title text and subtitle
    private JPanel buildTitleText() {

        JPanel titlePanel = new JPanel();
        titlePanel.setLayout(new BoxLayout(titlePanel, BoxLayout.Y_AXIS));
        titlePanel.setOpaque(false);

        JLabel title = new JLabel("Key Management");
        title.setFont(UITheme.TITLE_FONT);

        JLabel description = new JLabel("View and edit locally stored keys.");
        description.setForeground(UITheme.TEXT_SECONDARY);

        titlePanel.add(title);
        titlePanel.add(Box.createVerticalStrut(8));
        titlePanel.add(description);

        return titlePanel;
    }

    // Major action buttons
    private JPanel buildButtonPanel() {
        
        JPanel buttonPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        buttonPanel.setOpaque(false);

        JButton importBtn = new JButton("Edit Existing Key");
        JButton generateBtn = new JButton("Generate Key");

        UITheme.stylePrimaryButton(importBtn);
        UITheme.stylePrimaryButton(generateBtn);

        buttonPanel.add(importBtn);
        buttonPanel.add(generateBtn);

        return buttonPanel;
    }

    private JPanel buildSearchBar() {
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setOpaque(false);

        searchField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                filterByKeyId(searchField.getText().trim());
            }
        });

        bar.add(searchField, BorderLayout.CENTER);
        return bar;
    }

    private void filterByKeyId(String text) {
        if (sorter == null) return;   // table not built yet

        if (text.isEmpty()) {
            sorter.setRowFilter(null);   // show everything
        } else {
            sorter.setRowFilter(RowFilter.regexFilter("(?i)" + Pattern.quote(text), 0));
        }
    }
    private JPanel buildKeyTable() {
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setOpaque(false);

        String[] columns = {"Key ID", "Algorithm", "Fingerprint", "Created", "Last Change"};
        DefaultTableModel model = new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };

        KeyStoreScanner scanner = new KeyStoreScanner(
                Paths.get(keystoreDir + "public"),
                Paths.get(keystoreDir + "private"));
        try {
            // Add every output from metadata indexing as a new row
            for (KeyStoreScanner.KeyMetadata meta : scanner.scan()) {
                model.addRow(meta.toRow());
            }
        } catch (IOException e) {
            System.err.println("[KeyStoreScanner] Could not read keystore: " + e.getMessage());
        }

        // Attach model to table
        keyTable.setModel(model);

        // Prepare live filter
        keyTable.setModel(model);
        sorter = new TableRowSorter<>(model);
        keyTable.setRowSorter(sorter);

        // Set to fixed column width sizes
        TableColumnModel columnModel = keyTable.getColumnModel();
        for (int i = 0; i < COLUMN_WIDTHS.length; i++) {
            columnModel.getColumn(i).setPreferredWidth(COLUMN_WIDTHS[i]);
        }
        keyTable.getTableHeader().setReorderingAllowed(false);
        keyTable.getTableHeader().setResizingAllowed(false);
        keyTable.setFillsViewportHeight(true);
        keyTable.setRowHeight(28);

        keyTable.getSelectionModel().addListSelectionListener(new ListSelectionListener() {
            @Override
            public void valueChanged(ListSelectionEvent e) {
                if (e.getValueIsAdjusting()) return;

                int viewRow = keyTable.getSelectedRow();
                if (viewRow >= 0) {
                    int modelRow = keyTable.convertRowIndexToModel(viewRow);
                    Object value = keyTable.getModel().getValueAt(modelRow, 0);
                    System.out.println("Highlighted row " + modelRow + " | Value: " + value);
                }
            }
        });

        JScrollPane scrollPane = new JScrollPane(keyTable);
        tablePanel.add(scrollPane, BorderLayout.CENTER);

        return tablePanel;
    }
}
