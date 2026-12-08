package bathalatower;

import java.awt.Color;
import java.awt.Cursor;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import javax.swing.JFrame;
import javax.swing.JPanel;
import javax.swing.SwingUtilities;
import javax.swing.Timer;

/** Bathala Tower, Java port. Run this class. */
public final class Main {
    private static final class GamePanel extends JPanel {
        double scale = 1, ox = 0, oy = 0;

        GamePanel() {
            setPreferredSize(new Dimension(Game.W, Game.H));
            setBackground(new Color(0x0b0d16));
            setFocusable(true);
            setFocusTraversalKeysEnabled(false);
            addKeyListener(new KeyAdapter() {
                @Override public void keyPressed(KeyEvent e) {
                    String k = keyName(e);
                    if (k != null) Game.keyDown(k);
                }
                @Override public void keyTyped(KeyEvent e) {
                    Game.nameTyped(e.getKeyChar());
                }
            });
            MouseAdapter ma = new MouseAdapter() {
                @Override public void mousePressed(MouseEvent e) {
                    requestFocusInWindow();
                    Game.pointerDown(gx(e), gy(e));
                }
                @Override public void mouseMoved(MouseEvent e) { Game.pointerMove(gx(e), gy(e)); }
                @Override public void mouseDragged(MouseEvent e) { Game.pointerMove(gx(e), gy(e)); }
                @Override public void mouseReleased(MouseEvent e) { Game.pointerUp(); }
            };
            addMouseListener(ma);
            addMouseMotionListener(ma);
        }

        double gx(MouseEvent e) { return (e.getX() - ox) / scale; }
        double gy(MouseEvent e) { return (e.getY() - oy) / scale; }

        static String keyName(KeyEvent e) {
            switch (e.getKeyCode()) {
                case KeyEvent.VK_ENTER: return "enter";
                case KeyEvent.VK_SPACE: return " ";
                case KeyEvent.VK_ESCAPE: return "escape";
                case KeyEvent.VK_LEFT: return "arrowleft";
                case KeyEvent.VK_RIGHT: return "arrowright";
                case KeyEvent.VK_UP: return "arrowup";
                case KeyEvent.VK_DOWN: return "arrowdown";
                default: break;
            }
            int c = e.getKeyCode();
            if ((c >= KeyEvent.VK_A && c <= KeyEvent.VK_Z) || (c >= KeyEvent.VK_0 && c <= KeyEvent.VK_9))
                return String.valueOf((char) c).toLowerCase();
            if (c >= KeyEvent.VK_NUMPAD0 && c <= KeyEvent.VK_NUMPAD9) return String.valueOf(c - KeyEvent.VK_NUMPAD0);
            return null;
        }

        @Override protected void paintComponent(Graphics g0) {
            super.paintComponent(g0);
            Graphics2D g = (Graphics2D) g0;
            scale = Math.min(getWidth() / (double) Game.W, getHeight() / (double) Game.H);
            int w = (int) Math.round(Game.W * scale), h = (int) Math.round(Game.H * scale);
            ox = (getWidth() - w) / 2.0;
            oy = (getHeight() - h) / 2.0;
            g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.drawImage(Game.g.img, (int) ox, (int) oy, w, h, null);
        }
    }

    public static void main(String[] args) throws Exception {
        System.setProperty("sun.java2d.uiScale", "1");
        Game.init();
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Bathala Tower");
            GamePanel p = new GamePanel();
            f.setContentPane(p);
            f.pack();
            f.setLocationRelativeTo(null);
            f.setDefaultCloseOperation(JFrame.DO_NOTHING_ON_CLOSE);
            f.addWindowListener(new WindowAdapter() {
                @Override public void windowClosing(WindowEvent e) { Game.save(); System.exit(0); }
                @Override public void windowIconified(WindowEvent e) { Game.hidden(); }
            });
            f.setVisible(true);
            p.requestFocusInWindow();
            Cursor hand = Cursor.getPredefinedCursor(Cursor.HAND_CURSOR), def = Cursor.getDefaultCursor();
            Timer t = new Timer(8, e -> {
                Game.loop();
                p.setCursor(Game.cursorHand ? hand : def);
                p.repaint();
            });
            t.setCoalesce(true);
            t.start();
        });
    }
}
