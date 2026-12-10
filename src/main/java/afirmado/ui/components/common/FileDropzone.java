package afirmado.ui.components.common;

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import javax.swing.JPanel;
import afirmado.ui.UITheme;
import static afirmado.ui.components.common.FormStyle.*;
import java.awt.BorderLayout;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.GraphicsEnvironment;
import java.awt.GridBagLayout;
import java.awt.datatransfer.DataFlavor;
import java.awt.dnd.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.List;
import java.util.function.Consumer;
import javax.swing.JComponent;
import javax.swing.border.EmptyBorder;

/**
 * Provides a reusable file-selection surface for clicks and drag-and-drop.
 *
 * Callers supply the displayed content and handle selected files.
 */
public class FileDropzone extends JPanel {
    private boolean isDragging = false;
    private boolean hasFile = false;

    public FileDropzone(JComponent details, JComponent actions,
            Runnable onBrowse, Consumer<File> onFileDropped, Runnable onDropError) {
        setOpaque(false);
        setLayout(new BorderLayout(16, 0));
        setBorder(new EmptyBorder(16, 20, 16, 20));
        setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        JPanel iconBox = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

                g2.setColor(hasFile ? TEAL_BADGE_BG : new Color(241, 245, 249));
                g2.fillRoundRect(0, 0, 44, 44, 12, 12);

                g2.setColor(hasFile ? TEAL_PRIMARY : UITheme.TEXT_SECONDARY);
                g2.setStroke(new BasicStroke(1.8f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
                g2.drawRoundRect(14, 11, 16, 22, 3, 3);
                g2.drawLine(18, 17, 26, 17);
                g2.drawLine(18, 22, 26, 22);
                g2.drawLine(18, 27, 23, 27);
                g2.dispose();
            }
        };
        iconBox.setOpaque(false);
        iconBox.setPreferredSize(new Dimension(44, 44));

        JPanel iconWrapper = new JPanel(new GridBagLayout());
        iconWrapper.setOpaque(false);
        iconWrapper.add(iconBox);

        add(iconWrapper, BorderLayout.WEST);
        add(details, BorderLayout.CENTER);
        add(actions, BorderLayout.EAST);

        // Clicking the dropzone
        addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                onBrowse.run();
            }
        });

        // Drag and drop functionality
        if (!GraphicsEnvironment.isHeadless()) {
            new DropTarget(this, new DropTargetAdapter() {
                @Override
                public void dragEnter(DropTargetDragEvent event) {
                    isDragging = event.isDataFlavorSupported(DataFlavor.javaFileListFlavor);
                    if (!isDragging) event.rejectDrag();
                    repaint();
                }

                @Override
                public void dragExit(DropTargetEvent event) {
                    isDragging = false;
                    repaint();
                }

                @Override
                public void drop(DropTargetDropEvent event) {
                    isDragging = false;
                    repaint();
                    if (!event.isDataFlavorSupported(DataFlavor.javaFileListFlavor)) {
                        event.rejectDrop();
                        return;
                    }
                    event.acceptDrop(DnDConstants.ACTION_COPY);
                    boolean transferred = false;
                    try {
                        List<?> files = (List<?>) event.getTransferable()
                                .getTransferData(DataFlavor.javaFileListFlavor);
                        if (!files.isEmpty() && files.get(0) instanceof File file) {
                            onFileDropped.accept(file);
                            transferred = true;
                        }
                    } catch (Exception ex) {
                        onDropError.run();
                    } finally {
                        event.dropComplete(transferred);
                    }
                }
            });
        }
    }

    // Updates whether a file is loaded
    public void setHasFile(boolean hasFile) {
        this.hasFile = hasFile;
        repaint();
    }

    @Override
    // Controls how the dropzone itself looks
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        Color fill = isDragging ? TEAL_SOFT_BG : (hasFile ? new Color(248, 252, 251) : new Color(249, 250, 251));
        g2.setColor(fill);
        g2.fillRoundRect(1, 1, getWidth() - 2, getHeight() - 2, 12, 12);

        Color strokeColor = (isDragging || hasFile) ? TEAL_PRIMARY : new Color(203, 213, 225);
        float[] dash = hasFile ? null : new float[]{6f, 5f};
        g2.setStroke(new BasicStroke(1.5f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 10f, dash, 0f));
        g2.setColor(strokeColor);
        g2.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, 12, 12);

        g2.dispose();
        super.paintComponent(g);
    }
}
