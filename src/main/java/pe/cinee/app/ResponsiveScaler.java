package pe.cinee.app;

import javax.swing.AbstractButton;
import javax.swing.Icon;
import javax.swing.ImageIcon;
import javax.swing.JComponent;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.awt.image.BufferedImage;

/**
 * Escala dinámicamente interfaces Swing diseñadas para 1366x768 a cualquier
 * resolución de pantalla (1920x1080, 1600x900, etc.) eliminando bordes vacíos
 * y aplicando interpolación bicúbica HD en imágenes e íconos.
 */
public final class ResponsiveScaler {

    private static final double BASE_W = 1366.0;
    private static final double BASE_H = 768.0;

    private ResponsiveScaler() {
    }

    public static void install(JFrame frame, JComponent content) {
        content.setSize((int) BASE_W, (int) BASE_H);
        content.setPreferredSize(new Dimension((int) BASE_W, (int) BASE_H));
        forceLayoutTree(content);
        captureOriginals(content);
        frame.setContentPane(content);

        for (var l : frame.getComponentListeners()) {
            if (l instanceof ScalerListener) {
                frame.removeComponentListener(l);
            }
        }
        frame.addComponentListener(new ScalerListener(frame, content));
        scaleToFrame(frame, content);
    }

    public static void scaleNow(JFrame frame, JComponent content) {
        forceLayoutTree(content);
        captureOriginals(content);
        scaleToFrame(frame, content);
    }

    static void scaleRootToSize(JComponent root, int w, int h) {
        forceLayoutTree(root);
        captureOriginals(root);
        double sx = w / BASE_W;
        double sy = h / BASE_H;
        root.setSize(w, h);
        root.setPreferredSize(new Dimension(w, h));
        applyScale(root, sx, sy, false);
        root.revalidate();
        root.repaint();
    }

    private static void forceLayoutTree(Component c) {
        if (c instanceof Container cont) {
            cont.doLayout();
            for (Component child : cont.getComponents()) {
                forceLayoutTree(child);
            }
        }
    }

    private static void scaleToFrame(JFrame frame, JComponent root) {
        int w = frame.getWidth() > 100 ? frame.getWidth() - 16 : frame.getContentPane().getWidth();
        int h = frame.getHeight() > 100 ? frame.getHeight() - 39 : frame.getContentPane().getHeight();
        if (frame.getContentPane().getWidth() > 100 && frame.getContentPane().getHeight() > 100
                && Math.abs(frame.getContentPane().getWidth() - w) <= 32) {
            w = frame.getContentPane().getWidth();
            h = frame.getContentPane().getHeight();
        }
        if (w <= 100 || h <= 100) {
            w = (int) BASE_W;
            h = (int) BASE_H;
        }
        double sx = w / BASE_W;
        double sy = h / BASE_H;
        root.setSize(w, h);
        root.setPreferredSize(new Dimension(w, h));
        applyScale(root, sx, sy, false);
        root.revalidate();
        root.repaint();
    }

    private static void captureOriginals(Component comp) {
        if (comp instanceof JComponent jc) {
            if (jc.getClientProperty("origBounds") == null) {
                Rectangle b = jc.getBounds();
                if ((b.width <= 0 || b.height <= 0) && jc.getPreferredSize() != null) {
                    Dimension ps = jc.getPreferredSize();
                    b = new Rectangle(b.x, b.y, ps.width, ps.height);
                }
                if (b.width > 0 && b.height > 0) {
                    jc.putClientProperty("origBounds", new Rectangle(b));
                }
            }
            if (jc.getClientProperty("origFont") == null && jc.getFont() != null) {
                jc.putClientProperty("origFont", jc.getFont());
            }
            if (jc instanceof JLabel lbl && jc.getClientProperty("origIcon") == null && lbl.getIcon() instanceof ImageIcon icon) {
                jc.putClientProperty("origIcon", icon);
            } else if (jc instanceof AbstractButton btn && jc.getClientProperty("origIcon") == null && btn.getIcon() instanceof ImageIcon icon) {
                jc.putClientProperty("origIcon", icon);
            }
        }
        if (comp instanceof Container cont) {
            for (Component child : cont.getComponents()) {
                captureOriginals(child);
            }
        }
    }

    private static void applyScale(Component comp, double sx, double sy, boolean parentIsAbsoluteOrNull) {
        if (comp instanceof JComponent jc) {
            Rectangle orig = (Rectangle) jc.getClientProperty("origBounds");
            if (orig != null && orig.width > 0 && orig.height > 0) {
                int sw = (int) Math.round(orig.width * sx);
                int sh = (int) Math.round(orig.height * sy);
                jc.setPreferredSize(new Dimension(sw, sh));
                if (parentIsAbsoluteOrNull) {
                    jc.setBounds(
                            (int) Math.round(orig.x * sx),
                            (int) Math.round(orig.y * sy),
                            sw,
                            sh
                    );
                }
            }
            Font origFont = (Font) jc.getClientProperty("origFont");
            if (origFont != null) {
                float factor = (float) Math.min(sx, sy);
                jc.setFont(origFont.deriveFont(Math.max(10f, origFont.getSize2D() * factor)));
            }
            ImageIcon origIcon = (ImageIcon) jc.getClientProperty("origIcon");
            if (origIcon != null && origIcon.getIconWidth() > 0 && origIcon.getIconHeight() > 0) {
                int nw = Math.max(8, (int) Math.round(origIcon.getIconWidth() * sx));
                int nh = Math.max(8, (int) Math.round(origIcon.getIconHeight() * sy));
                Icon scaled = scaleImageHd(origIcon.getImage(), nw, nh);
                if (jc instanceof JLabel lbl) lbl.setIcon(scaled);
                else if (jc instanceof AbstractButton btn) btn.setIcon(scaled);
            }
        }

        boolean childAbsolute = false;
        if (comp instanceof JPanel panel) {
            if (panel.getLayout() == null) {
                childAbsolute = true;
            } else if (panel.getLayout().getClass().getName().contains("AbsoluteLayout")) {
                panel.setLayout(null);
                childAbsolute = true;
            }
        }

        if (comp instanceof Container cont) {
            for (Component child : cont.getComponents()) {
                applyScale(child, sx, sy, childAbsolute);
            }
            if (!childAbsolute && comp instanceof JPanel panel && panel.getLayout() instanceof BorderLayout) {
                panel.doLayout();
            }
        }
    }

    private static ImageIcon scaleImageHd(Image src, int w, int h) {
        BufferedImage dest = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g2 = dest.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.drawImage(src, 0, 0, w, h, null);
        g2.dispose();
        return new ImageIcon(dest);
    }

    private static final class ScalerListener extends ComponentAdapter {
        private final JFrame frame;
        private final JComponent content;

        ScalerListener(JFrame frame, JComponent content) {
            this.frame = frame;
            this.content = content;
        }

        @Override
        public void componentResized(ComponentEvent e) {
            scaleToFrame(frame, content);
        }
    }
}
