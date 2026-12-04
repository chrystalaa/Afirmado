package afirmado.ui.panels;

import afirmado.ui.UITheme;
import afirmado.ui.components.keymanagement.KeyStoreScanner;
import afirmado.ui.components.keymanagement.KeyTable;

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
    private final KeyTable keyTable = new KeyTable(keystoreDir);
    private final JTextField searchField = new JTextField();

    // Page constructor
    public KeyManagementPanel() {
        setLayout(new BorderLayout(0, 20));
        setBackground(UITheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        add(buildHeader(), BorderLayout.NORTH);

        JPanel contentPanel = new JPanel(new BorderLayout(0, 12));
        contentPanel.setOpaque(false);
        contentPanel.add(buildSearchBar(), BorderLayout.NORTH);
        contentPanel.add(keyTable, BorderLayout.CENTER);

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

        JButton passBtn = new JButton("Change Key Password");
        UITheme.stylePrimaryButton(passBtn);

        JButton deleteBtn = new JButton("Delete Key");
        UITheme.stylePrimaryButton(deleteBtn);

        JButton refreshBtn = new JButton("Refresh List");
        UITheme.stylePrimaryButton(refreshBtn);

        buttonPanel.add(passBtn).setEnabled(false);
        buttonPanel.add(deleteBtn).setEnabled(false);
        buttonPanel.add(refreshBtn);
        

        return buttonPanel;
    }

    private JPanel buildSearchBar() {
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setOpaque(false);

        searchField.setFont(UITheme.BODY_FONT);
        searchField.setForeground(UITheme.ACCENT); // or Color.DARK_GRAY
        searchField.setBackground(Color.WHITE);
        
        // Add a clean outline and internal padding (top, left, bottom, right)
        searchField.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(UITheme.PRIMARY, 1, true),
            BorderFactory.createEmptyBorder(6,8,6,8)
        ));

        JLabel searchLabel = new JLabel("Search Key ID:");
        searchLabel.setFont(UITheme.BODY_FONT.deriveFont(Font.BOLD, 16f));
        searchLabel.setForeground(UITheme.TEXT_SECONDARY);

        searchField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                filterByKeyId(searchField.getText().trim());
            }
        });

        bar.add(searchLabel, BorderLayout.WEST);
        bar.add(searchField, BorderLayout.CENTER);
        return bar;
    }

    private void filterByKeyId(String text) {
        keyTable.filterByKeyId(text);
    }
}