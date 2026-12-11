package afirmado.ui.components.signing;

import afirmado.events.AppEvent;
import afirmado.events.AppEventType;
import afirmado.events.EventPublisher;
import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardOpenOption;

/** Exports detached signature bytes with a fixed .sig extension. */
public final class SignatureExportDialog {
    private SignatureExportDialog() {}

    private static File chooseFile(Component parent, String baseName, File initialFolder) {
        JTextField filenameField = new JTextField(baseName, 24);
        JLabel extensionLabel = new JLabel(".sig");
        JPanel filenameRow = new JPanel(new BorderLayout(6, 0));
        filenameRow.add(filenameField, BorderLayout.CENTER);
        filenameRow.add(extensionLabel, BorderLayout.EAST);

        JTextField folderField = new JTextField(
                initialFolder.getAbsolutePath(), 24);
        folderField.setEditable(false);
        JButton browseFolder = new JButton("Browse...");
        browseFolder.addActionListener(e -> {
            JFileChooser folderChooser = new JFileChooser(new File(folderField.getText()));
            folderChooser.setDialogTitle("Select Export Folder");
            folderChooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
            if (folderChooser.showOpenDialog(parent) == JFileChooser.APPROVE_OPTION) {
                folderField.setText(folderChooser.getSelectedFile().getAbsolutePath());
            }
        });

        JPanel folderRow = new JPanel(new BorderLayout(6, 0));
        folderRow.add(folderField, BorderLayout.CENTER);
        folderRow.add(browseFolder, BorderLayout.EAST);

        JPanel form = new JPanel(new GridLayout(0, 1, 0, 6));
        form.add(new JLabel("File name"));
        form.add(filenameRow);
        form.add(new JLabel("Save to folder"));
        form.add(folderRow);

        Object[] options = {"Save", "Cancel"};
        while (JOptionPane.showOptionDialog(
                parent, form, "Export Digital Signature",
                JOptionPane.DEFAULT_OPTION, JOptionPane.PLAIN_MESSAGE,
                null, options, options[0]) == 0) {
            String filename = filenameField.getText().trim();
            if (filename.isEmpty() || filename.equals(".") || filename.equals("..")
                    || filename.chars().anyMatch(c -> c < 32 || "<>:\"/\\|?*".indexOf(c) >= 0)) {
                JOptionPane.showMessageDialog(parent,
                        "Enter a valid file name without path separators.",
                        "Invalid File Name", JOptionPane.WARNING_MESSAGE);
                continue;
            }

            File folder = new File(folderField.getText());
            if (!folder.isDirectory()) {
                JOptionPane.showMessageDialog(parent,
                        "Select an existing destination folder.",
                        "Invalid Folder", JOptionPane.WARNING_MESSAGE);
                continue;
            }

            return new File(folder, filename + ".sig");
        }
        return null;
    }

    /** Returns false if the user cancels; successful exports are recorded as events. */
    public static boolean export(Component parent, String baseName, File initialFolder,
            byte[] signature, long documentId, EventPublisher events) throws IOException {
        File outputFile = chooseFile(parent, baseName, initialFolder);
        if (outputFile == null) return false;
        boolean overwrite = outputFile.exists();
        if (overwrite && JOptionPane.showConfirmDialog(parent,
                "This file already exists. Do you want to replace it?",
                "Confirm Overwrite", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) {
            return false;
        }
        if (overwrite) {
            Files.write(outputFile.toPath(), signature, StandardOpenOption.WRITE,
                    StandardOpenOption.TRUNCATE_EXISTING);
        } else {
            Files.write(outputFile.toPath(), signature, StandardOpenOption.CREATE_NEW,
                    StandardOpenOption.WRITE);
        }
        events.publish(new AppEvent(AppEventType.SIGNATURE_EXPORTED, "Signature exported",
                documentId, outputFile.getName(), "Detached signature exported successfully"));
        return true;
    }
}
