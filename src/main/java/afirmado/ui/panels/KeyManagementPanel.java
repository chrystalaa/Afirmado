package afirmado.ui.panels;

import afirmado.ui.UITheme;

import java.awt.*;
import javax.swing.*;
import javax.swing.event.DocumentListener;

public class KeyManagementPanel extends JPanel {

    private final JTextField searchField = new JTextField();
    private final JTable keyTable = new JTable();

    // Page constructor
    public KeyManagementPanel(){
        setLayout(new BorderLayout(0, 20));
        setBackground(UITheme.BACKGROUND);
        setBorder(BorderFactory.createEmptyBorder(
                24, 24, 24, 24));

        add(buildHeader(), BorderLayout.NORTH);
        add(buildSearchBar(), BorderLayout.CENTER);

    }

    private JPanel buildHeader() {

        JPanel header = new JPanel();
        header.setLayout(new BoxLayout(header, BoxLayout.Y_AXIS));
        header.setOpaque(false);

        JLabel title = new JLabel("Key Management");
        title.setFont(UITheme.TITLE_FONT);

        JLabel description = new JLabel(
                "View and edit locally stored keys.");

        description.setForeground(UITheme.TEXT_SECONDARY);

        header.add(title);
        header.add(Box.createVerticalStrut(8));
        header.add(description);
        header.add(Box.createVerticalStrut(16));

        return header;
    }

    private JPanel buildSearchBar() {
        JPanel bar = new JPanel(new BorderLayout(8, 0));
        bar.setOpaque(false);
        bar.add(new JLabel(UIManager.getIcon("FileView.fileIcon")), BorderLayout.WEST); // swap for a search icon
        bar.add(searchField, BorderLayout.CENTER);
        // TODO: Add filtering functionality that changes table contents
        return bar;
    }

    private JPanel buildKeyTable() {
        JPanel table = new JPanel(new BorderLayout(8, 0));
        table.add(keyTable, BorderLayout.CENTER);
        return table;
    }
}
