import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.plaf.basic.BasicSliderUI;
import java.awt.*;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.util.*;
import java.util.List;
import java.util.function.*;
import java.util.stream.*;

/**
 * Spirals Lab: how short molecules could club together before life began, and what keeps the cheats out.
 *
 * The model is the one in M. C. Boerlijst and P. Hogeweg, "Spiral wave structure in pre-biotic evolution:
 * hypercycles stable against parasites", Physica D 48, 1991. The hypercycle itself is from M. Eigen and
 * P. Schuster, 1977 to 1979, and the limit on length from M. Eigen, 1971.
 *
 * Run:   java SpiralsLab.java          (Java 17 or later, no dependencies)
 * Check: java SpiralsLab.java --test   (checks the model against published results, no window)
 */
public class SpiralsLab {

    // =====================================================================  THE DISH

    /** A grid of cells, each empty or holding one molecule. Kinds 1 to n help each other in a ring. Kind n + i is a cheat made from kind i: it takes the same help, and gives none. */
    static final class World {
        static final int TOP = 26; final int w, h, n; byte[] a, b; final double[][] help = new double[TOP][TOP]; double none = 11, decay = .2, slip; int wander = 2; boolean stirred; long time, s;
        World(int w, int h, int n, long seed) {
            this.w = w; this.h = h; this.n = n; a = new byte[w * h]; b = new byte[w * h]; s = seed * 0x9E3779B97F4A7C15L + 1; if (s == 0) s = 1;
            if (n > 1) for (int i = 1; i <= n; i++) help[i][i == 1 ? n : i - 1] = 100; cheats(200); for (int i = 0; i < a.length; i++) a[i] = (byte) (dice() < .5 ? 1 + (int) (dice() * n) : 0);
        }
        /** How much help the cheats take. An honest molecule gets 100. */
        void cheats(double k) { for (int i = 1; i <= n; i++) help[n + i][i == 1 ? n : i - 1] = k; }
        long next() { s ^= s << 13; s ^= s >>> 7; s ^= s << 17; return s; }
        double dice() { return (next() >>> 11) * 0x1.0p-53; }
        void step() {
            for (int y = 0; y < h; y++) {
                int r = y * w, up = (y == 0 ? h - 1 : y - 1) * w, dn = (y == h - 1 ? 0 : y + 1) * w;
                for (int x = 0; x < w; x++) {
                    int q = a[r + x]; if (q != 0) { b[r + x] = dice() < decay ? 0 : (byte) q; continue; }
                    int xl = x == 0 ? w - 1 : x - 1, xr = x == w - 1 ? 0 : x + 1, N = a[up + x], S = a[dn + x], E = a[r + xr], W = a[r + xl]; if ((N | S | E | W) == 0) { b[r + x] = 0; continue; }
                    int ne = a[up + xr], nw = a[up + xl], se = a[dn + xr], sw = a[dn + xl];
                    double pn = claim(N, ne, nw, E, W), ps = claim(S, se, sw, E, W), pe = claim(E, ne, se, N, S), pw = claim(W, nw, sw, N, S), z = dice() * (none + pn + ps + pe + pw);
                    b[r + x] = (byte) ((z -= pn) < 0 ? N : (z -= ps) < 0 ? S : (z -= pe) < 0 ? E : (z -= pw) < 0 ? W : 0); if (slip > 0 && b[r + x] > 0 && b[r + x] <= n && dice() < slip) b[r + x] += n;
                }
            }
            byte[] q = a; a = b; b = q; time++;
            if (stirred) for (int i = a.length - 1; i > 0; i--) { int j = (int) (dice() * (i + 1)); byte v = a[i]; a[i] = a[j]; a[j] = v; } else for (int i = 0; i < wander; i++) turn(i & 1);
        }
        /** A molecule's claim on the empty cell beside it: 1 for itself, plus whatever help its neighbours give. */
        private double claim(int m, int p, int q, int r, int t) { if (m == 0) return 0; double[] k = help[m]; return 1 + k[p] + k[q] + k[r] + k[t]; }
        /** Wandering, after Toffoli and Margolus: each block of four cells is turned a quarter turn, one way or the other. */
        private void turn(int o) {
            long m = 0; int k = 0;
            for (int y = o; y < h + o; y += 2) { int r = y % h * w, d = (y + 1) % h * w; for (int x = o; x < w + o; x += 2) {
                if (k == 0) { m = next(); k = 64; } int p = x % w, q = (x + 1) % w; byte e = a[r + p], f = a[r + q], g = a[d + q], i = a[d + p];
                if ((m & 1) == 0) { a[r + p] = i; a[r + q] = e; a[d + q] = f; a[d + p] = g; } else { a[r + p] = f; a[r + q] = g; a[d + q] = i; a[d + p] = e; } m >>>= 1; k--; } }
        }
        int[] count() { int[] k = new int[TOP]; for (byte v : a) k[v]++; return k; }
        boolean whole() { int[] k = count(); for (int i = 1; i <= n; i++) if (k[i] == 0) return false; return true; }
        void release(int m) { for (int i = 0; i < m; i++) a[(int) (dice() * a.length)] = (byte) (n + Math.min(3, n)); }
        int cheating() { int c = 0; for (byte v : a) if (v > n) c++; return c; }
    }

    // =====================================================================  LOOKS

    static final Color BG = new Color(0x14171A), PANEL = new Color(0x1C2126), EDGE = new Color(0x343C44), BUTTON = new Color(0x2A3138),
            TEXT = new Color(0xECEFEA), DIM = new Color(0x9AA6A6), LIME = new Color(0xB4DC5A), SKY = new Color(0x6CC5E8), RUST = new Color(0xF2764B),
            VIOLET = new Color(0xC39BFF), OFF = new Color(0x262D34);
    static final Font BODY = new Font(Font.SANS_SERIF, Font.PLAIN, 13), SMALL = BODY.deriveFont(12f), BOLD = BODY.deriveFont(Font.BOLD),
            HEAD = BODY.deriveFont(Font.BOLD, 17f), MONO = new Font(Font.MONOSPACED, Font.PLAIN, 13);

    static Graphics2D smooth(Graphics g0) {
        Graphics2D g = (Graphics2D) g0.create();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        return g;
    }
    static final class Btn extends JButton {
        boolean on;
        Btn(String t, Runnable r) {
            super(t); setFont(BODY); setForeground(TEXT); setContentAreaFilled(false); setBorder(new EmptyBorder(7, 12, 7, 12));
            setFocusPainted(false); setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR)); addActionListener(e -> r.run());
        }
        void on(boolean b) { on = b; repaint(); }
        @Override protected void paintComponent(Graphics g0) {
            Graphics2D g = smooth(g0);
            Color c = on ? new Color(0x4B6B1F) : getModel().isRollover() ? EDGE : BUTTON;
            g.setColor(getModel().isPressed() ? c.darker() : c); g.fillRoundRect(0, 0, getWidth(), getHeight(), 8, 8);
            if (isFocusOwner()) { g.setColor(LIME); g.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 8, 8); }
            g.dispose(); super.paintComponent(g0);
        }
    }
    static JSlider slider(int min, int max, int value, IntConsumer f) {
        JSlider s = new JSlider(min, max, value); s.setOpaque(false);
        s.setUI(new BasicSliderUI(s) {
            @Override public void paintTrack(Graphics g0) {
                Graphics2D g = smooth(g0); int y = trackRect.y + trackRect.height / 2, x = thumbRect.x + thumbRect.width / 2;
                g.setColor(EDGE); g.fillRoundRect(trackRect.x, y - 2, trackRect.width, 4, 4, 4);
                g.setColor(LIME); g.fillRoundRect(trackRect.x, y - 2, x - trackRect.x, 4, 4, 4); g.dispose();
            }
            @Override public void paintThumb(Graphics g0) { Graphics2D g = smooth(g0); g.setColor(TEXT); g.fillOval(thumbRect.x + thumbRect.width / 2 - 6, thumbRect.y + thumbRect.height / 2 - 6, 12, 12); g.dispose(); }
            @Override public void paintFocus(Graphics g) { }
        });
        s.addChangeListener(e -> f.accept(s.getValue()));
        return s;
    }
    static JLabel label(String t, Font f, Color c) { JLabel l = new JLabel(t); l.setFont(f); l.setForeground(c); return l; }
    static JTextField field(String t, int cols, Font f) {
        JTextField b = new JTextField(t, cols); b.setFont(f); b.setBackground(PANEL); b.setForeground(TEXT); b.setCaretColor(TEXT);
        b.setBorder(BorderFactory.createCompoundBorder(BorderFactory.createLineBorder(EDGE), new EmptyBorder(6, 8, 6, 8))); return b;
    }
    static JPanel row(Component... cs) { JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 6, 3)); p.setOpaque(false); for (Component c : cs) p.add(c); return p; }
    static JPanel column() { JPanel p = new JPanel(); p.setOpaque(false); p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS)); return p; }
    static void stack(JPanel p, JComponent c, int gap) { c.setAlignmentX(0); p.add(c); p.add(Box.createVerticalStrut(gap)); }

    static JCheckBox check(String t, boolean on, Consumer<Boolean> f) {
        JCheckBox b = new JCheckBox(t, on); b.setFont(SMALL); b.setForeground(DIM); b.setOpaque(false); b.setFocusPainted(false); b.setBorder(new EmptyBorder(0, 14, 0, 0));
        b.setIcon(new Icon() { public int getIconWidth() { return 18; } public int getIconHeight() { return 16; } public void paintIcon(Component c, Graphics g0, int x, int y) { Graphics2D g = smooth(g0); g.translate(x, y); boolean s = ((JCheckBox) c).isSelected(); g.setColor(s ? LIME : BUTTON); g.fillRoundRect(0, 0, 15, 15, 5, 5); if (s) { g.setColor(BG); g.setStroke(new BasicStroke(2f)); g.drawPolyline(new int[]{4, 7, 12}, new int[]{8, 11, 5}, 3); } g.dispose(); } });
        b.addActionListener(e -> f.accept(b.isSelected())); return b;
    }

    static final int EMPTY = 0x101316;
    static Color kind(int k, int n) { return k > n ? Color.WHITE : Color.getHSBColor((k - 1f) / n, .62f, .96f); }
    static void picture(World w, BufferedImage im) { int[] p = new int[World.TOP]; p[0] = EMPTY; for (int i = 1; i < p.length; i++) p[i] = kind(i, w.n).getRGB(); for (int i = 0; i < w.a.length; i++) im.setRGB(i % w.w, i / w.w, p[w.a[i]]); }

    // =====================================================================  THE SPIRALS TAB

    static final class Lab extends JPanel {
        World world; int n = 9, wander = 2, share = 200, sloppy; boolean running = true, stirred; long seed = 1; double speed = 2, owed; int age; final List<int[]> history = new ArrayList<>(); int every = 5;
        final BufferedImage im = new BufferedImage(300, 300, BufferedImage.TYPE_INT_RGB); final Btn play; JCheckBox stir; final JLabel note = label("", BODY, TEXT);
        final JComponent view = new JComponent() { @Override protected void paintComponent(Graphics g) { double s = side(); g.drawImage(im, (int) ((getWidth() - s) / 2), (int) ((getHeight() - s) / 2), (int) s, (int) s, null); } double side() { int m = Math.min(getWidth(), getHeight()); return m >= 300 ? m / 300 * 300 + (m % 300 >= 150 ? 150 : 0) : m; } };
        final JComponent side = new JComponent() { @Override protected void paintComponent(Graphics g) { ring(smooth(g), getWidth(), getHeight()); } }, past = new JComponent() { @Override protected void paintComponent(Graphics g) { past(smooth(g), getWidth(), getHeight()); } };
        Lab() {
            super(new BorderLayout(12, 10)); setBackground(BG); setBorder(new EmptyBorder(12, 16, 14, 16)); JPanel top = column();
            JLabel cl = label("No slips in copying", SMALL, DIM), nl = label("9 kinds in the ring", SMALL, DIM), hl = label("Cheats take 2 times the usual help", SMALL, DIM), wl = label("They wander 2 steps at a time", SMALL, DIM), sl = label("Speed: 60 steps a second", SMALL, DIM);
            JSlider cs = slider(0, 5, 0, v -> { sloppy = v; world.slip = SLIP[v]; cl.setText(v == 0 ? "No slips in copying" : ODDS[v] + " copies is a cheat"); }), ns = slider(2, 12, 9, v -> { if (v == n) return; n = v; nl.setText(v + " kinds in the ring"); start(); }), hs = slider(0, 10, 4, v -> { share = v * 50; hl.setText("Cheats take " + (v % 2 == 0 ? "" + v / 2 : "" + v / 2.0) + " times the usual help"); world.cheats(share); }), ws = slider(0, 16, 2, v -> { wander = v; world.wander = v; wl.setText(v == 0 ? "They don't wander" : "They wander " + v + (v == 1 ? " step at a time" : " steps at a time")); }), ss = slider(0, 100, 38, v -> { speed = Math.pow(10, v / 50.0 - .46); sl.setText("Speed: up to " + Math.round(speed * 30) + " steps a second"); });
            speed = Math.pow(10, 38 / 50.0 - .46); for (JSlider q : new JSlider[]{ns, hs, ws, ss, cs}) q.setPreferredSize(new Dimension(100, 24));
            stir = check("Stir the pot", false, b -> { stirred = b; world.stirred = b; story(b ? "Stirred. Every molecule now has a new set of neighbours at every step." : "No longer stirred."); });
            stack(top, row(new Btn("Start again", () -> { seed++; start(); }), play = new Btn("Pause", this::toggle), new Btn("Release 100 cheats", () -> { world.release(100); story("A hundred cheats, in white, dropped in at random."); }), stir, ss, sl), 2); stack(top, row(ns, nl, cs, cl, hs, hl, ws, wl), 2); stack(top, row(note), 0); add(top, BorderLayout.NORTH);
            side.setPreferredSize(new Dimension(380, 400)); past.setPreferredSize(new Dimension(600, 120)); view.setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR)); MouseAdapter m = new MouseAdapter() { @Override public void mousePressed(MouseEvent e) { drop(e); } @Override public void mouseDragged(MouseEvent e) { drop(e); } }; view.addMouseListener(m); view.addMouseMotionListener(m);
            JPanel mid = new JPanel(new BorderLayout(12, 0)); mid.setOpaque(false); mid.add(view, BorderLayout.CENTER); mid.add(side, BorderLayout.EAST); add(mid, BorderLayout.CENTER); add(past, BorderLayout.SOUTH); start();
            new javax.swing.Timer(33, e -> { if (!isShowing() || !running) return; owed += speed; long until = System.nanoTime() + 26_000_000L; while (owed >= 1 && System.nanoTime() < until) { step(); owed--; } if (owed > speed) owed = 0; look(); }).start();
        }
        void toggle() { running = !running; play.setText(running ? "Pause" : "Run"); }
        void story(String t) { note.setText(t); }
        void start() { world = new World(300, 300, n, seed); world.wander = wander; world.cheats(share); world.slip = SLIP[sloppy]; stirred = false; if (stir != null) stir.setSelected(false); history.clear(); every = 5; owed = 0; story(n + " kinds of molecule, scattered at random. Give them a few hundred steps to sort themselves out."); look(); }
        void drop(MouseEvent e) { double s = Math.min(view.getWidth(), view.getHeight()); s = s >= 300 ? (int) s / 300 * 300 + ((int) s % 300 >= 150 ? 150 : 0) : s; int x = (int) ((e.getX() - (view.getWidth() - s) / 2) / s * 300), y = (int) ((e.getY() - (view.getHeight() - s) / 2) / s * 300); if (x < 0 || y < 0 || x >= 300 || y >= 300) return; for (int i = -4; i <= 4; i++) for (int j = -4; j <= 4; j++) if (i * i + j * j < 18) world.a[Math.floorMod(y + i, 300) * 300 + Math.floorMod(x + j, 300)] = (byte) (n + Math.min(3, n)); look(); }
        void step() { world.step(); if (world.time % every == 0) { history.add(world.count()); if (history.size() >= 800) { for (int i = history.size() - 2; i >= 0; i -= 2) history.remove(i); every *= 2; } } }
        void look() { picture(world, im); view.repaint(); if (age++ % 4 == 0 || !running) { side.repaint(); past.repaint(); } }
        void ring(Graphics2D g, int W, int H) {
            g.setColor(PANEL); g.fillRoundRect(0, 0, W, H, 12, 12); int[] k = world.count(); int total = world.a.length; boolean whole = world.whole(); g.setFont(HEAD); g.setColor(whole ? TEXT : RUST); g.drawString(whole ? "The ring is whole" : "The ring is broken", 16, 28); g.setFont(SMALL); g.setColor(DIM); String t = String.format("Step %,d", world.time); g.drawString(t, W - 16 - g.getFontMetrics().stringWidth(t), 28);
            double cx = W / 2.0, cy = Math.min(H * .46, 215), R = Math.min(W * .32, H * .27); double[] px = new double[n + 1], py = new double[n + 1]; for (int i = 1; i <= n; i++) { double q = 2 * Math.PI * (i - 1) / n - Math.PI / 2; px[i] = cx + R * Math.cos(q); py[i] = cy + R * Math.sin(q); }
            g.setStroke(new BasicStroke(1.6f)); for (int i = 1; i <= n; i++) { int j = i % n + 1; arrow(g, px[i], py[i], px[j], py[j], k[i] > 0 && k[j] > 0 ? DIM : EDGE); }
int c = world.cheating(); if (c > 0) { for (int i = 1; i <= n; i++) if (k[n + i] > 0) { int from = i == 1 ? n : i - 1; arrow(g, px[from], py[from], cx, cy, TEXT); } blob(g, cx, cy, c, total, Color.WHITE); } for (int i = 1; i <= n; i++) blob(g, px[i], py[i], k[i], total, kind(i, n));
            int y = (int) (cy + R + 62); g.setFont(SMALL); g.setColor(DIM); g.drawString("Each kind helps the next one round to copy itself.", 16, y); g.drawString("The numbers are how many there are of each.", 16, y + 17); g.setColor(c > 0 ? TEXT : DIM); g.drawString(c > 0 ? String.format("Cheats: %,d. They take help, and give none.", c) : "No cheats. Click or drag on the picture to add some.", 16, y + 42); g.setColor(DIM); g.drawString(String.format("The dish is %d%% full.", 100 - Math.round(100.0 * k[0] / total)), 16, y + 59);
        }
        private void blob(Graphics2D g, double x, double y, int k, int total, Color c) { double r = k == 0 ? 5 : 8 + 26 * Math.sqrt((double) k / total); g.setColor(k == 0 ? EDGE : c); g.fill(new Ellipse2D.Double(x - r, y - r, 2 * r, 2 * r)); g.setFont(SMALL); g.setColor(k == 0 ? DIM : TEXT); String t = k == 0 ? "gone" : String.format("%,d", k); g.drawString(t, (float) (x - g.getFontMetrics().stringWidth(t) / 2.0), (float) (y + r + 13)); }
        static void arrow(Graphics2D g, double x0, double y0, double x1, double y1, Color c) { double d = Math.hypot(x1 - x0, y1 - y0), ux = (x1 - x0) / d, uy = (y1 - y0) / d, a = 20; if (d < 2 * a + 6) a = d * .3; double bx = x1 - ux * a, by = y1 - uy * a; g.setColor(c); g.draw(new Line2D.Double(x0 + ux * a, y0 + uy * a, bx, by)); Path2D p = new Path2D.Double(); p.moveTo(bx + ux * 5, by + uy * 5); p.lineTo(bx - ux * 3 - uy * 4, by - uy * 3 + ux * 4); p.lineTo(bx - ux * 3 + uy * 4, by - uy * 3 - ux * 4); p.closePath(); g.fill(p); }
        void past(Graphics2D g, int W, int H) {
            g.setColor(PANEL); g.fillRoundRect(0, 0, W, H, 12, 12); g.setFont(SMALL); g.setColor(DIM); g.drawString("How much of the dish each kind fills, over time. The cheats are in white, at the bottom.", 14, 18); if (history.isEmpty()) return; double dx = (W - 28.0) / Math.max(200, history.size()), hh = H - 46, total = world.a.length;
            for (int i = 0; i < history.size(); i++) { int[] v = history.get(i); double b = H - 20; for (int m = 0; m <= n; m++) { int k = m == 0 ? n + 1 : m; double q = (m == 0 ? IntStream.range(n + 1, v.length).map(z -> v[z]).sum() : v[k]) / total * hh; g.setColor(kind(k, n)); g.fill(new Rectangle2D.Double(14 + i * dx, b - q, dx + .6, q)); b -= q; } } g.setColor(DIM); g.drawString(String.format("%,d steps", world.time), 14, H - 6);
        }
    }

    // =====================================================================  THE PUZZLE TAB

    /** A crowd of molecules, copied over and over with mistakes. A perfect one copies itself four times as often as the rest. */
    static final class Crowd {
        static final int SIZE = 400; static final double EDGE4 = 4; final int len; byte[][] m, next; final Random r;
        Crowd(int len, long seed) { this.len = len; m = new byte[SIZE][len]; next = new byte[SIZE][len]; r = new Random(seed); }
        static boolean perfect(byte[] q) { for (byte v : q) if (v != 0) return false; return true; }
        double perfect() { int k = 0; for (byte[] q : m) if (perfect(q)) k++; return (double) k / SIZE; }
        double right() { long k = 0; for (byte[] q : m) for (byte v : q) if (v == 0) k++; return (double) k / SIZE / len; }
        void step(double slip) {
            double[] sum = new double[SIZE]; double t = 0; for (int i = 0; i < SIZE; i++) sum[i] = t += perfect(m[i]) ? EDGE4 : 1;
            for (int i = 0; i < SIZE; i++) { double z = r.nextDouble() * t; int lo = 0, hi = SIZE - 1; while (lo < hi) { int c = (lo + hi) / 2; if (sum[c] < z) lo = c + 1; else hi = c; } byte[] p = m[lo], q = next[i]; for (int j = 0; j < len; j++) q[j] = r.nextDouble() < slip ? (byte) ((p[j] + 1 + r.nextInt(3)) & 3) : p[j]; }
            byte[][] o = m; m = next; next = o;
        }
        /** Eigen's limit: longer than this, and mistakes pile up faster than selection can clear them. */
        static double limit(double slip) { return Math.log(EDGE4) / -Math.log(1 - slip); }
    }
    static final class Puzzle extends JPanel {
        static final int ALL = 180; int parts = 9, gens; double slip = .02; Crowd one; Crowd[] many; boolean running = true; final Btn play; final JLabel limit = label("", BODY, TEXT);
        final JComponent view = new JComponent() { @Override protected void paintComponent(Graphics g) { draw(smooth(g), getWidth(), getHeight()); } };
        Puzzle() {
            super(new BorderLayout(0, 8)); setBackground(BG); setBorder(new EmptyBorder(16, 20, 14, 20)); JPanel top = column(); stack(top, label("How could anything get long, if long molecules fall apart?", HEAD, TEXT), 6); stack(top, label("<html><div style='width:810px'>Each row is one molecule, 180 letters across, and any letter that isn't blue has been copied wrongly. Molecules with no mistakes copy themselves four times as often. Above, the 180 letters are one long molecule. Below, they are shared out among several short ones, each copied on its own.</div></html>", BODY, DIM), 6);
            JLabel sl = label("2.0% of letters are copied wrongly", SMALL, DIM), pl = label("9 short molecules of 20 letters", SMALL, DIM); int[] cut = {1, 2, 3, 4, 5, 6, 9, 10, 12}; JSlider a = slider(1, 60, 20, v -> { slip = v / 1000.0; sl.setText(v / 10.0 + "% of letters are copied wrongly"); say(); }), b = slider(1, 8, 6, v -> { if (cut[v] == parts) return; parts = cut[v]; pl.setText(parts + " short molecules of " + ALL / parts + " letters"); start(); }); a.setPreferredSize(new Dimension(170, 24)); b.setPreferredSize(new Dimension(140, 24));
            stack(top, row(new Btn("Start again", this::start), play = new Btn("Pause", () -> { running = !running; go(); }), a, sl, b, pl), 2); stack(top, row(limit), 0); add(top, BorderLayout.NORTH); add(view, BorderLayout.CENTER); start(); new javax.swing.Timer(60, e -> { if (isShowing() && running) { step(); view.repaint(); } }).start();
        }
        void go() { play.setText(running ? "Pause" : "Run"); }
        void say() { limit.setText(String.format("At this rate of mistakes, the longest molecule that can last is about %,d letters.", Math.round(Crowd.limit(slip)))); view.repaint(); }
        void start() { gens = 0; one = new Crowd(ALL, 1); many = new Crowd[parts]; for (int i = 0; i < parts; i++) many[i] = new Crowd(ALL / parts, i + 2); say(); }
        void step() { one.step(slip); for (Crowd c : many) c.step(slip); gens++; }
        void draw(Graphics2D g, int W, int H) {
            int h = (H - 74) / 2; g.setFont(BOLD); g.setColor(TEXT); g.drawString("One long molecule of 180 letters", 0, 16); String t = String.format("Perfect copies: %.0f%%", 100 * one.perfect()); g.drawString(t, W - g.getFontMetrics().stringWidth(t), 16); block(g, one, 0, 24, W, h);
            int y = h + 40; g.drawString(parts + " short molecules of " + ALL / parts + " letters", 0, y + 14); double p = 0; for (Crowd c : many) p += c.perfect() / parts; t = String.format("Perfect copies: %.0f%%, on average", 100 * p); g.drawString(t, W - g.getFontMetrics().stringWidth(t), y + 14); double gap = 8, bw = (W - gap * (parts - 1)) / parts; for (int i = 0; i < parts; i++) block(g, many[i], i * (bw + gap), y + 22, bw, h); g.setFont(SMALL); g.setColor(DIM); t = String.format("%,d generations", gens); g.drawString(t, W - g.getFontMetrics().stringWidth(t), H - 2);
        }
        private void block(Graphics2D g, Crowd c, double x, double y, double w, double h) { g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF); int rows = (int) (h / 4); BufferedImage q = new BufferedImage(c.len, rows, BufferedImage.TYPE_INT_RGB); int[] col = {0x35586A, 0xF2764B, 0xE9A23B, 0xD9534F}; for (int i = 0; i < rows; i++) for (int j = 0; j < c.len; j++) q.setRGB(j, i, col[c.m[i][j]]); g.drawImage(q, (int) x, (int) y, (int) w, rows * 4, null); g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON); g.setColor(TEXT); }
    }

    // =====================================================================  THE EXPERIMENT TAB

    static final int LEAST = 2, MOST = 9, TRIES = 3, SETTLE = 1000, LONG = 3000;
    static final class Cell { final int n, how; final int[] broke = new int[TRIES]; final boolean[] done = new boolean[TRIES]; BufferedImage im; Cell(int n, int how) { this.n = n; this.how = how; Arrays.fill(broke, -1); } int held() { int k = 0; for (int i = 0; i < TRIES; i++) if (done[i] && broke[i] < 0) k++; return k; } }
    static List<Cell> cells() { List<Cell> l = new ArrayList<>(); for (int n = LEAST; n <= MOST; n++) for (int m = 0; m < 4; m++) l.add(new Cell(n, m)); return l; }
    /** How: add 1 for cheats, and 2 for stirring. The cheats go in at step 1,000, or not at all if the ring has already broken. */
    static void trial(Cell c, int k, BooleanSupplier stop) {
        World w = new World(300, 300, c.n, 10 + k); w.stirred = c.how >= 2;
        while (w.time < LONG) { if (w.time == SETTLE && (c.how & 1) == 1 && c.broke[k] < 0) w.release(100); w.step(); if (c.broke[k] < 0 && !w.whole()) c.broke[k] = (int) w.time; if (stop.getAsBoolean()) return; if (c.broke[k] > 0 && w.time > c.broke[k] + 400) break; }
        if (k == 0) { BufferedImage im = new BufferedImage(300, 300, BufferedImage.TYPE_INT_RGB); picture(w, im); c.im = im; } c.done[k] = true;
    }
    static final class Trial extends JPanel {
        volatile List<Cell> cells = cells(); volatile boolean stop; boolean busy; final Btn go; final JLabel status = label("96 dishes of up to 3,000 steps each. It takes a few minutes.", SMALL, DIM); final JComponent chart = new JComponent() { @Override protected void paintComponent(Graphics g) { draw(smooth(g), getWidth(), getHeight()); } };
        Trial() { super(new BorderLayout(0, 8)); setBackground(BG); setBorder(new EmptyBorder(16, 20, 14, 20)); JPanel top = column(); stack(top, label("What keeps a ring together?", HEAD, TEXT), 6); stack(top, label("<html><div style='width:810px'>Rings of two to nine kinds, on a surface or in a stirred pot, with and without cheats. The cheats go in after 1,000 steps, a hundred of them, and take twice the help that an honest molecule gets. Three dishes of each. The picture is the first of the three, at the end.</div></html>", BODY, DIM), 6); stack(top, row(go = new Btn("Run the experiment", this::toggle), status), 0); add(top, BorderLayout.NORTH); add(chart, BorderLayout.CENTER); }
        void toggle() {
            if (busy) { stop = true; return; } busy = true; stop = false; List<Cell> l = cells = cells(); go.setText("Stop"); List<int[]> jobs = new ArrayList<>(); for (int k = 0; k < TRIES; k++) for (int i = 0; i < l.size(); i++) jobs.add(new int[]{i, k}); javax.swing.Timer t = new javax.swing.Timer(300, e -> { int d = 0; for (Cell c : l) for (boolean b : c.done) if (b) d++; status.setText(d + " of " + jobs.size() + " dishes done"); chart.repaint(); }); t.start();
            new SwingWorker<Void, Void>() { @Override protected Void doInBackground() { jobs.parallelStream().forEach(j -> { if (!stop) trial(l.get(j[0]), j[1], () -> stop); }); return null; } @Override protected void done() { t.stop(); busy = false; go.setText("Run the experiment"); status.setText(stop ? "Stopped." : "Done. The same dishes are used every time, so you will get the same result."); chart.repaint(); } }.execute();
        }
        void draw(Graphics2D g, int W, int H) {
            String[] head = {"On a surface", "On a surface, with cheats", "Stirred", "Stirred, with cheats"}; double x0 = 70, cw = (W - x0) / 4, rh = (H - 26) / 8.0, s = rh - 8; g.setFont(BOLD); g.setColor(TEXT); for (int m = 0; m < 4; m++) g.drawString(head[m], (float) (x0 + m * cw), 14);
            for (Cell c : cells) { double y = 26 + (c.n - LEAST) * rh, x = x0 + c.how * cw; if (c.how == 0) { g.setFont(BODY); g.setColor(TEXT); g.drawString(c.n + " kinds", 0, (float) (y + rh / 2)); } g.setColor(PANEL); g.fill(new Rectangle2D.Double(x, y, s, s)); if (c.im != null) { g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); g.drawImage(c.im, (int) x, (int) y, (int) s, (int) s, null); }
                int d = 0; for (boolean b : c.done) if (b) d++; if (d == 0) continue; int held = c.held(); g.setFont(BODY); g.setColor(held == d ? LIME : held == 0 ? RUST : TURNING); g.drawString(d < TRIES ? "\u2026" : held == TRIES ? "held together" : held == 0 ? "fell apart" : held + " of 3 held", (float) (x + s + 10), (float) (y + rh / 2 - 6)); g.setFont(SMALL); g.setColor(DIM); if (d == TRIES && held < TRIES) { int[] b = IntStream.of(c.broke).filter(v -> v > 0).sorted().toArray(); if (c.how == 3 && b[b.length - 1] < SETTLE) g.drawString("before the cheats went in", (float) (x + s + 10), (float) (y + rh / 2 + 11)); else g.drawString(b.length == 1 ? String.format("at step %,d", b[0]) : String.format("steps %,d to %,d", b[0], b[b.length - 1]), (float) (x + s + 10), (float) (y + rh / 2 + 11)); } }
        }
        static final Color TURNING = new Color(0xF2C14B);
    }

    // =====================================================================  THE SLIPS TAB

    static final double[] SLIP = {0, 1e-5, 1e-4, 1e-3, 1e-2, 5e-2}; static final String[] ODDS = {"", "1 in 100,000", "1 in 10,000", "1 in 1,000", "1 in 100", "1 in 20"}; static final int[] SHARE = {25, 50, 75, 100, 200}; static final int END = 11_000;
    static final class Plot { final int share, slip; final int[] broke = new int[TRIES]; final boolean[] done = new boolean[TRIES]; BufferedImage im; Plot(int a, int b) { share = a; slip = b; Arrays.fill(broke, -1); } int count() { int d = 0; for (boolean b : done) if (b) d++; return d; } }
    static List<Plot> plots() { List<Plot> l = new ArrayList<>(); for (int a : SHARE) for (int b = 1; b < SLIP.length; b++) l.add(new Plot(a, b)); return l; }
    static void sloppy(Plot p, int k, BooleanSupplier stop) {
        World w = new World(300, 300, 9, 40 + k); w.cheats(p.share); while (w.time < END) { if (w.time == SETTLE) w.slip = SLIP[p.slip]; w.step(); if (stop.getAsBoolean()) return; if (!w.whole()) { p.broke[k] = (int) w.time; break; } }
        if (k == 0) { BufferedImage im = new BufferedImage(300, 300, BufferedImage.TYPE_INT_RGB); picture(w, im); p.im = im; } p.done[k] = true;
    }
    static final class Slips extends JPanel {
        volatile List<Plot> plots = plots(); volatile boolean stop; boolean busy; final Btn go; final JLabel status = label("75 dishes of up to 11,000 steps each. This one takes a good few minutes.", SMALL, DIM); final JComponent chart = new JComponent() { @Override protected void paintComponent(Graphics g) { draw(smooth(g), getWidth(), getHeight()); } };
        Slips() { super(new BorderLayout(0, 8)); setBackground(BG); setBorder(new EmptyBorder(16, 20, 14, 20)); JPanel top = column(); stack(top, label("What if cheats keep turning up by themselves?", HEAD, TEXT), 6); stack(top, label("<html><div style='width:810px'>Rings of nine kinds, left for 1,000 steps to form spirals. From then on, a copy now and then comes out as a cheat, which takes the help its parent took and passes none on. Going down, the cheats get better at taking help. Going across, they turn up more often. The picture is the first of three dishes, at the end or when the ring broke.</div></html>", BODY, DIM), 6); stack(top, row(go = new Btn("Run the experiment", this::toggle), status), 0); add(top, BorderLayout.NORTH); add(chart, BorderLayout.CENTER); }
        void toggle() {
            if (busy) { stop = true; return; } busy = true; stop = false; List<Plot> l = plots = plots(); go.setText("Stop"); List<int[]> jobs = new ArrayList<>(); for (int k = 0; k < TRIES; k++) for (int i = 0; i < l.size(); i++) jobs.add(new int[]{i, k}); Collections.shuffle(jobs, new Random(1)); javax.swing.Timer t = new javax.swing.Timer(300, e -> { status.setText(l.stream().mapToInt(Plot::count).sum() + " of " + jobs.size() + " dishes done"); chart.repaint(); }); t.start();
            new SwingWorker<Void, Void>() { @Override protected Void doInBackground() { jobs.parallelStream().forEach(j -> { if (!stop) sloppy(l.get(j[0]), j[1], () -> stop); }); return null; } @Override protected void done() { t.stop(); busy = false; go.setText("Run the experiment"); status.setText(stop ? "Stopped." : "Done. The same dishes are used every time, so you will get the same result."); chart.repaint(); } }.execute();
        }
        void draw(Graphics2D g, int W, int H) {
            double x0 = 130, cw = (W - x0) / 5, rh = (H - 44) / 5.0, s = Math.min(rh - 10, cw - 105); g.setFont(SMALL); g.setColor(DIM); g.drawString("How often a copy comes out as a cheat", (float) x0, 12); g.setFont(BOLD); g.setColor(TEXT); for (int b = 1; b <= 5; b++) g.drawString(ODDS[b], (float) (x0 + (b - 1) * cw), 32);
            for (int i = 0; i < plots.size(); i++) { Plot p = plots.get(i); double y = 42 + i / 5 * rh, x = x0 + i % 5 * cw; if (i % 5 == 0) { g.setFont(BODY); g.setColor(TEXT); g.drawString("Cheats take", 0, (float) (y + rh / 2 - 12)); g.drawString(p.share == 100 ? "the usual help" : p.share == 200 ? "twice the help" : p.share == 50 ? "half the help" : p.share == 25 ? "a quarter" : "three quarters", 0, (float) (y + rh / 2 + 5)); }
                g.setColor(PANEL); g.fill(new Rectangle2D.Double(x, y, s, s)); if (p.im != null) { g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); g.drawImage(p.im, (int) x, (int) y, (int) s, (int) s, null); } int d = p.count(); if (d == 0) continue; int held = 0; for (int k = 0; k < TRIES; k++) if (p.done[k] && p.broke[k] < 0) held++;
                float tx = (float) (x + s + 8), ty = (float) (y + s / 2); g.setFont(BODY); g.setColor(held == d ? LIME : held == 0 ? RUST : Trial.TURNING); g.drawString(d < TRIES ? "\u2026" : held == TRIES ? "all held" : held == 0 ? "all broke" : held + " of 3 held", tx, ty); if (d == TRIES && held < TRIES) { int[] b = IntStream.of(p.broke).filter(v -> v > 0).sorted().toArray(); g.setFont(SMALL); g.setColor(DIM); g.drawString(held > 0 ? String.format("from %,d", b[0]) : String.format("by %,d", b[b.length - 1]), tx, ty + 16); } }
        }
    }

    static final String IDEA = """
        <html><body style='font-family:sans-serif;font-size:13pt;color:#ECEFEA;margin:14px'>
        <h2>Before there was life</h2>
        <p>Long before there were cells, there may have been molecules that could copy themselves. In 1971 Manfred Eigen saw a difficulty. Copying goes
        wrong now and then, and the longer a molecule is, the more likely it is to have a mistake in it somewhere. Past a certain length,
        mistakes pile up faster than selection can clear them away, and the message melts.</p>
        <p>To make fewer mistakes, you need some machinery to do the copying. But the instructions for the machinery are long. So you can't have
        the machinery without a long molecule, and you can't have a long molecule without the machinery.</p>
        <h3 style='color:#B4DC5A'>Many hands</h3>
        <p>The way round it is not to be long at all. Share the message out among several short molecules, each short enough to be copied safely. The
        Puzzle tab shows it working.</p>
        <p>But then they are rivals. The one that copies fastest crowds out the rest, and its part of the message is all that survives. So Eigen and Peter
        Schuster suggested a ring, which they called a hypercycle. Each kind helps the next one to copy, all the way round, so no kind can do
        without the others.</p>
        <h3 style='color:#B4DC5A'>The trouble with rings</h3>
        <p>A cheat can take the help and give none in return. And in a stirred pot, a ring of five or more doesn't even need a cheat to
        finish it off. Each kind booms and then crashes in turn, in bigger and bigger swings, until one of them hits nothing.</p>
        <h3 style='color:#B4DC5A'>Spirals</h3>
        <p>In 1991 Maarten Boerlijst and Paulien Hogeweg put the ring on a surface, where a molecule can only help the ones beside it. Each kind
        spreads into the one that helps it, and is overrun from behind by the next. The whole thing winds itself up into spirals.</p>
        <p>Everything in a spiral comes from its middle. The rest is always being pushed outwards. So a cheat that lands on an arm is carried off to the
        edge, where the spirals meet, and is squeezed out. Only one that gets into the very middle has much of a chance, and there it can hang
        on for a long time.</p>
        <p>Nobody designed a defence. The shape does it. But stir the pot and the shape goes, and a ring this size goes with it.</p>
        <h3 style='color:#B4DC5A'>The hole in it</h3>
        <p>That test has a hundred cheats arriving once. But bad copying would go on making them, in every part of the dish, the middles of the
        spirals included. The Slips tab tries it. Poor cheats are kept in check. Good ones bring the ring down even when only one copy in 10,000 goes
        wrong, and it is probably because they turn up in the middles, where there is nothing to sweep them away.</p>
        <p>So the spirals can fight off an invasion, but not a steady supply from inside. One answer that has been suggested is walls. Put the ring in lots of
        separate bags, and a cheat can only ruin its own.</p>
        <h3 style='color:#B4DC5A'>How this was made</h3>
        <p>The rules and numbers are the ones in the 1991 paper: a sheet of 300 by 300 cells, joined at the edges; one chance in five of falling apart at each
        step; and 100 for the help that each kind gives the next, against 1 for managing alone. The slips in copying are this program's own addition. The Puzzle tab is a simpler model. It keeps
        each of the short molecules in a pot of its own, and takes it for granted that something is holding them together. That something is
        what the rest of the program is about.</p>
        </body></html>""";

    static JPanel content(JPanel... p) {
        JPanel root = new JPanel(new BorderLayout()); root.setBackground(BG); CardLayout cards = new CardLayout(); JPanel deck = new JPanel(cards); JEditorPane e = new JEditorPane("text/html", IDEA); e.setEditable(false); e.setBackground(BG); e.setPreferredSize(new Dimension(780, 1320)); e.setCaretPosition(0); JPanel hold = new JPanel(new BorderLayout()); hold.setBackground(BG); hold.add(e, BorderLayout.WEST); JScrollPane sc = new JScrollPane(hold); sc.setBorder(null); sc.getVerticalScrollBar().setUnitIncrement(16);
        for (int i = 0; i < 4; i++) deck.add(p[i], "" + i); deck.add(sc, "4"); String[] names = {"Spirals", "The puzzle", "Experiment", "Slips", "The idea"}; Btn[] tabs = new Btn[5]; JPanel bar = row(); bar.setBorder(new EmptyBorder(8, 10, 0, 10)); for (int i = 0; i < 5; i++) { int k = i; bar.add(tabs[i] = new Btn(names[i], () -> { cards.show(deck, "" + k); for (int j = 0; j < 5; j++) tabs[j].on(j == k); })); } tabs[0].on(true); root.add(bar, BorderLayout.NORTH); root.add(deck, BorderLayout.CENTER); return root;
    }

    // =====================================================================  CHECKS

    static boolean all = true;
    static void check(String s, boolean ok) { all &= ok; System.out.printf("%-78s %s%n", s, ok ? "ok" : "WRONG"); }
    static void test() {
        World w = new World(300, 300, 9, 1); int[] k = w.count(); w.turn(0); w.turn(1); check("Wandering moves molecules about, and never makes or loses one", Arrays.equals(k, w.count()));
        while (w.time < 1500) w.step(); check("Nine kinds on a surface are all still there after 1,500 steps", w.whole());
        byte[] was = w.a.clone(); double[] same = new double[161]; for (int i = 1; i <= 160; i++) { w.step(); int m = 0, c = 0; for (int j = 0; j < was.length; j++) if (was[j] > 0 && w.a[j] > 0) { c++; if (was[j] == w.a[j]) m++; } same[i] = (double) m / c; } int best = 60; for (int i = 60; i <= 160; i++) if (same[i] > same[best]) best = i; check("The spirals turn once in about 110 steps, as published (here, " + best + ")", best >= 100 && best <= 120);
        int won = 0; for (int s = 0; s < 3; s++) { World v = new World(300, 300, 9, 10 + s); while (v.time < 1000) v.step(); v.release(100); while (v.time < 3000) v.step(); if (v.whole() && v.cheating() < 9000) won++; } check("Spirals of nine kinds hold out against cheats, in 3 dishes of 3", won == 3);
        won = 0; for (int s = 0; s < 3; s++) { World v = new World(300, 300, 4, 10 + s); while (v.time < 1000) v.step(); v.release(100); while (v.time < 3000 && v.whole()) v.step(); if (v.whole()) won++; } check("A ring of four falls to them, as published", won == 0);
        World v = new World(300, 300, 9, 10); v.stirred = true; while (v.time < 1000 && v.whole()) v.step(); check("In a stirred pot, nine kinds fall apart by themselves", !v.whole()); v = new World(300, 300, 4, 10); v.stirred = true; while (v.time < 3000 && v.whole()) v.step(); check("But four kinds don't", v.whole());
        v = new World(300, 300, 9, 40); v.cheats(50); while (v.time < 5000 && v.whole()) { if (v.time == 1000) v.slip = .001; v.step(); } boolean poor = v.whole(); v = new World(300, 300, 9, 40); v.cheats(100); while (v.time < 5000 && v.whole()) { if (v.time == 1000) v.slip = .001; v.step(); } check("With 1 copy in 1,000 a cheat, poor cheats are held and good ones break the ring", poor && !v.whole());
        Crowd a = new Crowd(40, 1), b = new Crowd(140, 1); double p = 0, q = 0; for (int i = 0; i < 600; i++) { a.step(.02); b.step(.02); if (i >= 300) { p += a.perfect() / 300; q += b.perfect() / 300; } } double theory = (4 * Math.pow(.98, 40) - 1) / 3; check(String.format("40 letters last, with %.0f%% perfect, where Eigen's formula says %.0f%%", 100 * p, 100 * theory), Math.abs(p - theory) < .06); check("140 letters melt, being over the limit of " + Math.round(Crowd.limit(.02)), q < .01); System.out.println(all ? "All checks passed." : "SOMETHING IS WRONG."); if (!all) System.exit(1);
    }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("--test")) { test(); return; }
        SwingUtilities.invokeLater(() -> { try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); } catch (Exception ignored) { } JFrame f = new JFrame("Spirals Lab"); f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); f.setContentPane(content(new Lab(), new Puzzle(), new Trial(), new Slips())); Rectangle s = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds(); f.setSize(Math.min(1160, s.width), Math.min(960, s.height)); f.setLocationRelativeTo(null); f.setVisible(true); });
    }
}
