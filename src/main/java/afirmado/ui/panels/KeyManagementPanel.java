package afirmado.ui.panels;

import afirmado.ui.UITheme;

import java.awt.*;
import javax.swing.*;
import javax.swing.table.DefaultTableModel;

public class KeyManagementPanel extends JPanel {

    private final JTextField searchField = new JTextField();
    private final JTable keyTable = new JTable();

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

        bar.add(new JLabel(UIManager.getIcon("FileChooser.detailsViewIcon")), BorderLayout.WEST);
        bar.add(searchField, BorderLayout.CENTER);

        return bar;
    }

    private JPanel buildKeyTable() {
        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setOpaque(false);

        String[] columns = {"Key ID", "Algorithm", "Fingerprint", "Last Modified", "Actions"};
        DefaultTableModel model = new DefaultTableModel(columns, 0);

        keyTable.setModel(model);
        keyTable.setFillsViewportHeight(true);
        keyTable.setRowHeight(28);

        JScrollPane scrollPane = new JScrollPane(keyTable);
        tablePanel.add(scrollPane, BorderLayout.CENTER);

        return tablePanel;
    }
}
