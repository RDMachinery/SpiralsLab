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
 * Bags Lab: molecules kept in little bags that grow and divide, with cheats turning up all the time.
 *
 * A companion to Spirals Lab. The idea is the stochastic corrector model of E. Szathmary and L. Demeter, "Group
 * selection of early replicators and the origin of life", Journal of Theoretical Biology 128, 1987. The rules
 * for growing and dividing here are this program's own, simple version of it.
 *
 * Run:   java BagsLab.java          (Java 17 or later, no dependencies)
 * Check: java BagsLab.java --test   (checks the model, no window)
 */
public class BagsLab {

    // =====================================================================  THE BAGS

    /** Bags of molecules. Kinds 0 to n - 1 are honest, and kind n + i is a cheat made from kind i. One bag alone means an open pot. */
    static final class World {
        static final double[] LOG = new double[200_000]; static { for (int i = 1; i < LOG.length; i++) LOG[i] = Math.log(i); }
        final int n, bags, full; final int[][] c; final int[] total, honest; final double[] tree, help; final boolean ring; double share, slip; final boolean pot; private int cap = 1; long births, s; final long all;
        World(int n, int bags, int full, boolean ring, double share, double slip, long seed) {
            this.n = n; this.bags = bags; this.full = full; this.ring = ring; this.share = share; this.slip = slip; pot = bags == 1; s = seed * 0x9E3779B97F4A7C15L + 1; c = new int[bags][2 * n]; total = new int[bags]; honest = new int[bags]; help = new double[bags];
            while (cap < bags) cap *= 2; tree = new double[2 * cap]; int f = pot ? full : full * 3 / 4; for (int b = 0; b < bags; b++) { for (int i = 0; i < f; i++) c[b][i % n]++; total[b] = honest[b] = f; weigh(b); } all = (long) f * bags;
        }
        double dice() { s ^= s << 13; s ^= s >>> 7; s ^= s << 17; return (s >>> 11) * 0x1.0p-53; }
        /** How fast a bag is copying its molecules: 1 for each by itself, and up to 100 more with help. */
        void weigh(int b) {
            int[] x = c[b]; double t, N = total[b];
            if (ring) { t = N; for (int i = 0; i < n; i++) t += 100.0 * x[i == 0 ? n - 1 : i - 1] / N * (x[i] + share * x[n + i]); }
            else { double g = 0; boolean gap = false; for (int i = 0; i < n; i++) { if (x[i] == 0) { gap = true; break; } g += LOG[x[i]]; } double h = gap ? 0 : 100 * Math.exp(g / n) / N; help[b] = h; t = N + h * (honest[b] + share * (N - honest[b])); }
            int k = cap + b; tree[k] = t; for (k >>= 1; k > 0; k >>= 1) tree[k] = tree[2 * k] + tree[2 * k + 1];
        }
        /** Copies one molecule. If its bag is now full, the bag divides, and one half takes the place of a bag chosen at random. */
        void birth() {
            int b = 0; if (!pot) { double z = dice() * tree[1]; int k = 1; while (k < cap) { k *= 2; if (z >= tree[k] && tree[k + 1] > 0) { z -= tree[k]; k++; } } b = k - cap; }
            int[] x = c[b]; double z = dice() * tree[cap + b], N = total[b]; int i = 0, last = 0;
            if (ring) { boolean hit = false; for (int j = 0; j < n && !hit; j++) { double h = 100.0 * x[j == 0 ? n - 1 : j - 1] / N; if (x[j] > 0) { last = j; if ((z -= x[j] * (1 + h)) < 0) { hit = true; break; } } if (x[n + j] > 0) { last = n + j; if ((z -= x[n + j] * (1 + share * h)) < 0) hit = true; } } i = last; }
            else { double p = 1 + help[b], q = 1 + share * help[b]; for (int j = 0; j < 2 * n; j++) if (x[j] > 0) { last = j; if ((z -= x[j] * (j < n ? p : q)) < 0) break; } i = last; }
            if (i < n && dice() < slip) i += n; x[i]++; total[b]++; if (i < n) honest[b]++; births++;
            if (pot) { int q = (int) (dice() * total[0]), j = 0; while ((q -= x[j]) >= 0) j++; x[j]--; total[0]--; if (j < n) honest[0]--; }
            else if (total[b] >= full) { int d = (int) (dice() * (bags - 1)); if (d >= b) d++; divide(b, d); weigh(d); }
            weigh(b);
        }
        private void divide(int b, int d) {
            int[] x = c[b], y = c[d]; int t = 0, h = 0; for (int j = 0; j < 2 * n; j++) { int m = 0; for (int q = 0; q < x[j]; q += 50) { int k = Math.min(50, x[j] - q); dice(); m += Long.bitCount((s >>> 7) & ((1L << k) - 1)); } y[j] = m; x[j] -= m; t += m; if (j < n) h += m; }
            total[d] = t; honest[d] = h; total[b] -= t; honest[b] -= h; for (int q : new int[]{b, d}) if (total[q] == 0) { c[q][0] = 1; total[q] = honest[q] = 1; }
        }
        boolean whole(int b) { for (int i = 0; i < n; i++) if (c[b][i] == 0) return false; return true; }
        double whole() { int k = 0; for (int b = 0; b < bags; b++) if (whole(b)) k++; return (double) k / bags; }
        double cheats() { long a = 0, t = 0; for (int b = 0; b < bags; b++) { t += total[b]; a += total[b] - honest[b]; } return (double) a / t; }
        int[] count() { int[] k = new int[2 * n]; for (int[] x : c) for (int i = 0; i < 2 * n; i++) k[i] += x[i]; return k; }
        /** A generation is as many births as there are molecules, near enough. */
        double age() { return (double) births / all; }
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
    static Color kind(int k, int n) { return k >= n ? Color.WHITE : Color.getHSBColor((float) k / n, .62f, .96f); }
    static final double[] SLIP = {0, 1e-5, 1e-4, 1e-3, 1e-2, 5e-2}; static final String[] ODDS = {"", "1 in 100,000", "1 in 10,000", "1 in 1,000", "1 in 100", "1 in 20"};
    static final int[] FULL = {24, 48, 96, 192, 384, 768};

    // =====================================================================  THE BAGS TAB

    static final class Lab extends JPanel {
        static final int SIDE = 12, CELL = 50; World world; int n = 9, size = 4, sloppy = 3, share = 100; boolean ring, burst, running = true; long seed = 1; double speed = .1, owed; int tick; final List<double[]> history = new ArrayList<>(); double every = .25;
        final BufferedImage im = new BufferedImage(SIDE * CELL, SIDE * CELL, BufferedImage.TYPE_INT_RGB); final int[] scatter = IntStream.range(0, 200 * 200).toArray(), deal = IntStream.range(0, 1000).toArray(); final Btn play, one, two, walls; final JLabel note = label("", BODY, TEXT);
        final JComponent view = new JComponent() { @Override protected void paintComponent(Graphics g0) { Graphics2D g = smooth(g0); g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR); int s = Math.min(getWidth(), getHeight()); if (s > SIDE * CELL && s < SIDE * CELL * 1.25) s = SIDE * CELL; g.drawImage(im, (getWidth() - s) / 2, (getHeight() - s) / 2, s, s, null); } };
        final JComponent side = new JComponent() { @Override protected void paintComponent(Graphics g) { facts(smooth(g), getWidth(), getHeight()); } }, past = new JComponent() { @Override protected void paintComponent(Graphics g) { past(smooth(g), getWidth(), getHeight()); } };
        Lab() {
            super(new BorderLayout(12, 10)); setBackground(BG); setBorder(new EmptyBorder(12, 16, 14, 16)); JPanel top = column(); Random r = new Random(4); for (int[] a : new int[][]{scatter, deal}) for (int i = a.length - 1; i > 0; i--) { int j = r.nextInt(i + 1), v = a[i]; a[i] = a[j]; a[j] = v; }
            JLabel nl = label("9 kinds", SMALL, DIM), fl = label("Bags divide at 384", SMALL, DIM), cl = label("1 in 1,000 copies is a cheat", SMALL, DIM), hl = label("Cheats take the usual help", SMALL, DIM), sl = label("Speed: 3 generations a second", SMALL, DIM);
            JSlider ns = slider(2, 9, 9, v -> { if (v == n) return; n = v; nl.setText(v + " kinds"); start(); }), fs = slider(0, 5, 4, v -> { if (v == size) return; size = v; fl.setText("Bags divide at " + FULL[v]); start(); }), cs = slider(0, 5, 3, v -> { sloppy = v; world.slip = SLIP[v]; cl.setText(v == 0 ? "No slips in copying" : ODDS[v] + " copies is a cheat"); }), hs = slider(0, 8, 4, v -> { share = v * 25; world.share = share / 100.0; for (int b = 0; b < world.bags; b++) world.weigh(b); hl.setText(v == 4 ? "Cheats take the usual help" : v == 8 ? "Cheats take twice the help" : "Cheats take " + v * 25 + "% of the help"); }), ss = slider(0, 100, 40, v -> { speed = .01 * Math.pow(10, v / 40.0); sl.setText(String.format(speed * 30 < 2 ? "Speed: up to %.1f generations a second" : "Speed: up to %.0f generations a second", speed * 30)); });
            for (JSlider q : new JSlider[]{ns, fs, cs, hs, ss}) q.setPreferredSize(new Dimension(100, 24));
            one = new Btn("All help all", () -> { ring = false; start(); }); two = new Btn("Help in a ring", () -> { ring = true; start(); }); walls = new Btn("Burst the bags", this::burst);
            stack(top, row(new Btn("Start again", () -> { seed++; start(); }), play = new Btn("Pause", () -> { running = !running; go(); }), one, two, new Btn("Release cheats", this::release), walls, ss, sl), 2); stack(top, row(ns, nl, fs, fl, cs, cl, hs, hl), 2); stack(top, row(note), 0); add(top, BorderLayout.NORTH);
            side.setPreferredSize(new Dimension(380, 400)); past.setPreferredSize(new Dimension(600, 120)); JPanel mid = new JPanel(new BorderLayout(12, 0)); mid.setOpaque(false); mid.add(view, BorderLayout.CENTER); mid.add(side, BorderLayout.EAST); add(mid, BorderLayout.CENTER); add(past, BorderLayout.SOUTH); start();
            new javax.swing.Timer(33, e -> { if (!isShowing() || !running) return; owed += speed * world.all; long until = System.nanoTime() + 24_000_000L; while (owed >= 1 && System.nanoTime() < until) for (int i = 0; i < 200 && owed >= 1; i++) { step(); owed--; } owed = Math.min(owed, 1000); look(); }).start();
        }
        void go() { play.setText(running ? "Pause" : "Run"); }
        void start() {
            burst = false; world = new World(n, SIDE * SIDE, FULL[size], ring, share / 100.0, SLIP[sloppy], seed); one.on(!ring); two.on(ring); walls.setText("Burst the bags"); history.clear(); every = .25; owed = 0;
            note.setText(ring ? "Each kind helps only the next one round, as in Spirals Lab." : "Every kind helps every molecule in the bag, but only if all " + n + " kinds are there."); look();
        }
        void release() { int k = Math.min(1, n - 1) + n; if (world.pot) { world.c[0][k] += 200; world.total[0] += 200; world.weigh(0); } else for (int i = 0; i < 20; i++) { int b = (int) (world.dice() * world.bags); world.c[b][k] += 5; world.total[b] += 5; world.weigh(b); } note.setText(world.pot ? "Two hundred cheats, in white, tipped into the pot." : "Cheats, in white, slipped into twenty of the bags, five to each."); look(); }
        /** Tips every bag into one pot, or starts again with bags. */
        void burst() {
            if (burst) { start(); return; } burst = true; int[] k = world.count(); int t = IntStream.of(k).sum(); World w = new World(n, 1, t, ring, share / 100.0, SLIP[sloppy], seed + 99); w.c[0] = k; w.honest[0] = IntStream.range(0, n).map(i -> k[i]).sum(); w.births = (long) (world.age() * w.all); w.weigh(0); world = w; walls.setText("Start with bags"); note.setText("The same molecules, all in one pot. There is nothing now to keep the cheats' damage to themselves."); look();
        }
        void step() { world.birth(); if (world.births >= (history.size() + 1) * every * world.all) { int[] k = world.count(); double[] v = new double[n + 1]; double t = IntStream.of(k).sum(); for (int i = 0; i < 2 * n; i++) v[Math.min(i, n)] += k[i] / t; history.add(v); if (history.size() >= 800) { for (int i = history.size() - 2; i >= 0; i -= 2) history.remove(i); every *= 2; } } }
        void look() { picture(); view.repaint(); if (tick++ % 4 == 0 || !running) { side.repaint(); past.repaint(); } }
        void picture() {
            Graphics2D g = smooth(im.getGraphics()); g.setColor(new Color(EMPTY)); g.fillRect(0, 0, im.getWidth(), im.getHeight()); int[] col = new int[2 * n]; for (int i = 0; i < 2 * n; i++) col[i] = kind(i, n).getRGB();
            if (world.pot) { int[] x = world.c[0]; int j = 0, t = world.total[0]; for (int i = 0; i < 2 * n; i++) { int m = (int) Math.round((double) x[i] / t * scatter.length * .72); for (int q = 0; q < m && j < scatter.length; q++, j++) { int p = scatter[j], X = p % 200 * 3, Y = p / 200 * 3; for (int a = 0; a < 2; a++) for (int b = 0; b < 2; b++) im.setRGB(X + a, Y + b, col[i]); } } return; }
            for (int b = 0; b < world.bags; b++) {
                double cx = (b % SIDE + .5) * CELL, cy = (b / SIDE + .5) * CELL; int t = world.total[b]; double R = 23 * Math.sqrt((double) t / world.full); boolean w = world.whole(b); g.setColor(w ? new Color(0x1C2B33) : new Color(0x2A1C1A)); Ellipse2D e = new Ellipse2D.Double(cx - R - 1, cy - R - 1, 2 * R + 2, 2 * R + 2); g.fill(e); g.setColor(w ? new Color(0x7FA6B5) : new Color(0x9C4A35)); g.setStroke(new BasicStroke(1.2f)); g.draw(e);
                int j = 0, at = b * 37 % deal.length; double dot = Math.max(1, Math.min(5, 1.5 * R / Math.sqrt(t))); int d = (int) Math.round(dot); for (int i = 0; i < 2 * n; i++) for (int q = 0; q < world.c[b][i]; q++, j++) { while (deal[at % deal.length] >= t) at++; int k = deal[at++ % deal.length]; double rr = (R - 2) * Math.sqrt((k + .5) / t), an = k * 2.39996; int X = (int) (cx + rr * Math.cos(an) - d / 2.0), Y = (int) (cy + rr * Math.sin(an) - d / 2.0); for (int u = 0; u < d; u++) for (int v = 0; v < d; v++) if (X + u >= 0 && Y + v >= 0 && X + u < im.getWidth() && Y + v < im.getHeight()) im.setRGB(X + u, Y + v, col[i]); }
            }
        }
        void facts(Graphics2D g, int W, int H) {
            g.setColor(PANEL); g.fillRoundRect(0, 0, W, H, 12, 12); double w = world.whole(); g.setFont(HEAD); g.setColor(w > 0 ? TEXT : RUST); g.drawString(world.pot ? w > 0 ? "Every kind is still in the pot" : "A kind has been lost" : w > 0 ? String.format("%.0f%% of bags have every kind", 100 * w) : "No bag has every kind", 16, 28); g.setFont(SMALL); g.setColor(DIM); g.drawString(String.format("%,.0f generations", world.age()), 16, 48);
            int[] k = world.count(); double t = IntStream.of(k).sum(); int y = 78; for (int i = 0; i <= n; i++) { int v = i < n ? k[i] : IntStream.range(n, 2 * n).map(j -> k[j]).sum(); if (i == n) y += 10; g.setColor(EDGE); g.fill(new RoundRectangle2D.Double(80, y - 10, W - 160, 12, 6, 6)); g.setColor(kind(i, n)); if (v > 0) g.fill(new RoundRectangle2D.Double(80, y - 10, Math.max(4, (W - 160) * Math.min(1, v / t * (i < n ? n / 2.0 : 1))), 12, 6, 6)); g.setColor(TEXT); g.drawString(i < n ? "Kind " + (i + 1) : "Cheats", 16, y); g.setColor(DIM); g.drawString(i < n ? String.format("%,d", v) : String.format("%.1f%%", 100 * v / t), W - 70, y); y += 22; }
            y += 12; g.setColor(DIM); for (String q : (world.pot ? "When a molecule is copied, another is lost at random.|There are no bags, so all share the same help." : "A bag with every kind in it copies its molecules up to|a hundred times faster. When a bag is full it divides, its|molecules go either way at random, and one half pushes|out another bag. Bags outlined in red have lost a kind.").split("\\|")) { g.drawString(q, 16, y); y += 17; }
        }
        void past(Graphics2D g, int W, int H) {
            g.setColor(PANEL); g.fillRoundRect(0, 0, W, H, 12, 12); g.setFont(SMALL); g.setColor(DIM); g.drawString("The share of each kind, over time. The cheats are in white, at the bottom.", 14, 18); if (history.isEmpty()) return; double dx = (W - 28.0) / Math.max(200, history.size()), hh = H - 46;
            for (int i = 0; i < history.size(); i++) { double[] v = history.get(i); double b = H - 20; for (int m = 0; m <= n; m++) { int k = m == 0 ? n : m - 1; double q = v[k] * hh; g.setColor(kind(k, n)); g.fill(new Rectangle2D.Double(14 + i * dx, b - q, dx + .6, q)); b -= q; } } g.setColor(DIM); g.drawString(String.format("%,.0f generations", world.age()), 14, H - 6);
        }
    }

    // =====================================================================  THE EXPERIMENTS

    static final int MANY = 72_000;
    /** One run: the share of cheats over time, and when the last whole bag went. */
    static final class Run { final World w; final int end; final float[] cheats = new float[100]; int seen, broke = -1; double whole; boolean done; Run(World w, int end) { this.w = w; this.end = end; }
        void go(BooleanSupplier stop) { double sum = 0; int m = 0; for (int g = 1; g <= end; g++) { for (long i = 0; i < w.all; i++) w.birth(); if (stop.getAsBoolean()) return; double h = w.whole(); if (g > end / 2) { sum += h; m++; } if (g % (end / 100) == 0) { cheats[seen] = (float) w.cheats(); seen++; } if (h == 0) { broke = g; break; } } whole = broke > 0 ? 0 : sum / m; done = true; } }
    static World world(int n, int full, boolean ring, double share, double slip, boolean pot, long seed) { return pot ? new World(n, 1, MANY, ring, share, slip, seed) : new World(n, MANY / (full * 3 / 4), full, ring, share, slip, seed); }

    /** Something to run in the background, with a button, a count and a chart. */
    static abstract class Trial extends JPanel {
        volatile boolean stop; boolean busy; List<Supplier<Run>> jobs; volatile Run[] runs; final Btn go; final JLabel status; final JComponent chart = new JComponent() { @Override protected void paintComponent(Graphics g) { draw(smooth(g), getWidth(), getHeight()); } };
        Trial(String head, String text, String first) { super(new BorderLayout(0, 8)); jobs = jobs(); runs = new Run[jobs.size()]; status = label(first, SMALL, DIM); setBackground(BG); setBorder(new EmptyBorder(16, 20, 14, 20)); JPanel top = column(); stack(top, label(head, HEAD, TEXT), 6); stack(top, label("<html><div style='width:810px'>" + text + "</div></html>", BODY, DIM), 6); stack(top, row(go = new Btn("Run the experiment", this::toggle), status), 0); add(top, BorderLayout.NORTH); add(chart, BorderLayout.CENTER); }
        abstract List<Supplier<Run>> jobs(); abstract void draw(Graphics2D g, int W, int H);
        void toggle() {
            if (busy) { stop = true; return; } busy = true; stop = false; Run[] r = runs = new Run[jobs.size()]; go.setText("Stop"); List<Integer> order = new ArrayList<>(IntStream.range(0, r.length).boxed().toList()); Collections.shuffle(order, new Random(1)); javax.swing.Timer t = new javax.swing.Timer(300, e -> { status.setText(Stream.of(r).filter(q -> q != null && q.done).count() + " of " + r.length + " runs done"); chart.repaint(); }); t.start();
            new SwingWorker<Void, Void>() { @Override protected Void doInBackground() { order.parallelStream().forEach(i -> { if (stop) return; Run q = jobs.get(i).get(); r[i] = q; q.go(() -> stop); }); return null; } @Override protected void done() { t.stop(); busy = false; go.setText("Run the experiment"); status.setText(stop ? "Stopped." : "Done. The same runs are used every time, so you will get the same result."); chart.repaint(); } }.execute();
        }
    }
    static final class Sizes extends Trial {
        static final int[] KINDS = {4, 9};
        Sizes() { super("How big should a bag be, and do you still need the ring?", "No cheats here. Each square is one run of 300 generations, with 72,000 molecules shared out among the bags. The fuller the square, the more bags had every kind in them, on average, over the second half. Going across, the bags get bigger, so there are fewer of them.", "24 runs. It takes a minute or so."); }
        @Override List<Supplier<Run>> jobs() { List<Supplier<Run>> l = new ArrayList<>(); for (boolean ring : new boolean[]{true, false}) for (int n : KINDS) for (int f : FULL) l.add(() -> new Run(world(n, f, ring, 1, 0, false, 5), 300)); return l; }
        @Override void draw(Graphics2D g, int W, int H) {
            double x0 = 200, cw = (W - x0) / 6, rh = (H - 40) / 4.0, s = Math.min(cw - 24, rh - 40); g.setFont(SMALL); g.setColor(DIM); g.drawString("How many molecules in a bag when it divides", (float) x0, 12); g.setFont(BOLD); g.setColor(TEXT); for (int i = 0; i < 6; i++) g.drawString("" + FULL[i], (float) (x0 + i * cw), 32); String[] names = {"4 kinds, in a ring", "9 kinds, in a ring", "4 kinds, all help all", "9 kinds, all help all"};
            for (int i = 0; i < runs.length; i++) { double x = x0 + i % 6 * cw, y = 42 + i / 6 * rh; if (i % 6 == 0) { g.setFont(BODY); g.setColor(TEXT); g.drawString(names[i / 6], 0, (float) (y + s / 2 + 5)); } g.setColor(PANEL); g.fill(new RoundRectangle2D.Double(x, y, s, s, 8, 8)); Run r = runs[i]; if (r == null || !r.done) continue; if (r.broke < 0) { double q = s * r.whole; g.setColor(new Color(0x7DB343)); g.fill(new RoundRectangle2D.Double(x, y + s - q, s, q, 8, 8)); } g.setFont(BODY); g.setColor(r.broke < 0 ? TEXT : RUST); g.drawString(r.broke < 0 ? String.format("%.0f%% whole", 100 * r.whole) : r.broke == 1 ? "gone in 1" : "gone in " + r.broke, (float) x, (float) (y + s + 17)); }
        }
    }
    static final class Cheats extends Trial {
        static final double[] SHARE = {.5, 1, 2}; static final int TRIES = 3, END = 2000;
        Cheats() { super("Do walls keep the cheats in check?", "Nine kinds, all helping all, with cheats made by bad copying from the start. For each setting there are three runs in bags that divide at 384, and three in one open pot, all with 72,000 molecules, for 2,000 generations. That is as many as the rings had in the Slips tab of Spirals Lab. The strips show how much of the first run was cheats, in white, over time.", "90 runs, and it's a long one. Allow several minutes."); }
        @Override List<Supplier<Run>> jobs() { List<Supplier<Run>> l = new ArrayList<>(); for (double a : SHARE) for (int b = 1; b < SLIP.length; b++) for (boolean pot : new boolean[]{false, true}) for (int k = 0; k < TRIES; k++) { int B = b, K = k; l.add(() -> new Run(world(9, 384, false, a, SLIP[B], pot, 20 + K), END)); } return l; }
        @Override void draw(Graphics2D g, int W, int H) {
            double x0 = 150, cw = (W - x0) / 5, rh = (H - 40) / 3.0, sw = cw - 22, sh = Math.min(56, rh / 2 - 38); g.setFont(SMALL); g.setColor(DIM); g.drawString("How often a copy comes out as a cheat", (float) x0, 12); g.setFont(BOLD); g.setColor(TEXT); for (int b = 1; b <= 5; b++) g.drawString(ODDS[b], (float) (x0 + (b - 1) * cw), 32); String[] names = {"half the help", "the usual help", "twice the help"};
            for (int a = 0; a < 3; a++) { double y = 46 + a * rh; g.setFont(BODY); g.setColor(TEXT); g.drawString("Cheats take", 0, (float) (y + 14)); g.drawString(names[a], 0, (float) (y + 31)); for (int p = 0; p < 2; p++) { double yy = y + p * (sh + 32); g.setFont(SMALL); g.setColor(DIM); g.drawString(p == 0 ? "In bags" : "In a pot", 0, (float) (yy + (p == 0 ? 52 : sh / 2 + 4))); for (int b = 0; b < 5; b++) { double x = x0 + b * cw; g.setColor(PANEL); g.fill(new Rectangle2D.Double(x, yy, sw, sh)); int at = ((a * 5 + b) * 2 + p) * TRIES; Run f = runs[at]; if (f != null) for (int i = 0; i < f.seen; i++) { double q = f.cheats[i] * sh, dx = sw / 100; g.setColor(p == 0 ? new Color(0x4F7F92) : new Color(0x7A6A92)); g.fill(new Rectangle2D.Double(x + i * dx, yy, dx + .5, sh)); g.setColor(Color.WHITE); g.fill(new Rectangle2D.Double(x + i * dx, yy + sh - q, dx + .5, q)); }
                int d = 0, held = 0, late = 0; for (int k = 0; k < TRIES; k++) { Run r = runs[at + k]; if (r != null && r.done) { d++; if (r.broke < 0) held++; late = Math.max(late, r.broke); } } if (d == 0) continue; g.setFont(SMALL); g.setColor(d < TRIES ? DIM : held == TRIES ? LIME : held == 0 ? RUST : new Color(0xF2C14B)); g.drawString(d < TRIES ? "\u2026" : held == TRIES ? "all held" : held == 0 ? String.format("all broke, by %,d", late) : held + " of 3 held", (float) x, (float) (yy + sh + 15)); } } }
        }
    }

    static final String IDEA = """
        <html><body style='font-family:sans-serif;font-size:13pt;color:#ECEFEA;margin:14px'>
        <h2>What walls are for</h2>
        <p>Spirals Lab left a puzzle half solved. Short molecules can keep a long message between them, if they help each other to copy. On a
        surface, a ring of helpers winds itself into spirals, and the spirals can fight off an invasion of cheats. But when cheats keep turning up by
        themselves, through bad copying, good ones bring the ring down.</p>
        <p>So here the molecules are kept in bags. A bag that has every kind in it grows quickly. When it is full it divides, and its molecules are shared
        out at random between the two halves.</p>
        <h3 style='color:#B4DC5A'>Why it helps</h3>
        <p>Inside a bag, a cheat does as well as anybody, or better. But a bag full of cheats copies slowly, and is soon pushed out by the
        others. The damage stays in the bag. And because dividing is a lottery, a spoiled bag will now and then have a half with few cheats in it,
        and that half does well.</p>
        <p>In 1987 E&ouml;rs Szathm&aacute;ry and L&aacute;szl&oacute; Demeter showed this could work. They called it the stochastic corrector: chance does the
        damage, and chance puts it right.</p>
        <h3 style='color:#B4DC5A'>Goodbye to the ring</h3>
        <p>The walls don't rescue the ring of nine. Shut in a bag, it booms and crashes just as it does in a stirred pot, and falls apart within
        a few generations, with no cheats at all. But inside a bag there is no need for a ring. Every kind can help everybody, because
        everybody is in the same boat. Any bag that loses a kind loses the help.</p>
        <h3 style='color:#B4DC5A'>The right size</h3>
        <p>In a small bag, one of the kinds is easily left out when it divides. The more kinds there are, the bigger the bag has to be. Too big,
        though, and there are few bags to choose between, and good cheats have time to spread inside before it divides. Burst the bags altogether, and
        nothing holds them back.</p>
        <p>The number of bags matters as well. The Bags tab has 144 of them. Against cheats that take twice the help, at one copy in 1,000, four runs
        out of six in that many bags broke within 600 generations. With 250 bags, none of the six did.</p>
        <h3 style='color:#B4DC5A'>How this was made</h3>
        <p>As in Spirals Lab, a molecule counts 1 for copying itself alone, and help adds up to 100 times that. With all helping all, the help goes by the
        geometric mean of the kinds, so it is greatest when they are evenly mixed, and nothing if one is missing. In the pot, one molecule is lost for
        each one made. The dish in Spirals Lab holds about the same number of molecules. Real bags would need something to make
        them, and to make them divide. This program gives them that for nothing.</p>
        </body></html>""";

    static JPanel content(JPanel... p) {
        JPanel root = new JPanel(new BorderLayout()); root.setBackground(BG); CardLayout cards = new CardLayout(); JPanel deck = new JPanel(cards); JEditorPane e = new JEditorPane("text/html", IDEA); e.setEditable(false); e.setBackground(BG); e.setPreferredSize(new Dimension(780, 1180)); e.setCaretPosition(0); JPanel hold = new JPanel(new BorderLayout()); hold.setBackground(BG); hold.add(e, BorderLayout.WEST); JScrollPane sc = new JScrollPane(hold); sc.setBorder(null); sc.getVerticalScrollBar().setUnitIncrement(16);
        for (int i = 0; i < 3; i++) deck.add(p[i], "" + i); deck.add(sc, "3"); String[] names = {"Bags", "Bag size", "Cheats", "The idea"}; Btn[] tabs = new Btn[4]; JPanel bar = row(); bar.setBorder(new EmptyBorder(8, 10, 0, 10)); for (int i = 0; i < 4; i++) { int k = i; bar.add(tabs[i] = new Btn(names[i], () -> { cards.show(deck, "" + k); for (int j = 0; j < 4; j++) tabs[j].on(j == k); })); } tabs[0].on(true); root.add(bar, BorderLayout.NORTH); root.add(deck, BorderLayout.CENTER); return root;
    }

    // =====================================================================  CHECKS

    static boolean all = true;
    static void check(String s, boolean ok) { all &= ok; System.out.printf("%-78s %s%n", s, ok ? "ok" : "WRONG"); }
    static void age(World w, int g) { for (long i = 0; i < g * w.all && (i % w.all != 0 || w.whole() > 0); i++) w.birth(); }
    static void test() {
        World w = world(9, 384, false, 1, .01, false, 1); age(w, 50); boolean ok = true; double sum = 0; for (int b = 0; b < w.bags; b++) { int t = IntStream.of(w.c[b]).sum(), h = 0; for (int i = 0; i < 9; i++) h += w.c[b][i]; ok &= t == w.total[b] && h == w.honest[b] && t > 0 && t < 384 && IntStream.of(w.c[b]).min().getAsInt() >= 0; double was = w.tree[w.cap + b]; w.weigh(b); ok &= Math.abs(was - w.tree[w.cap + b]) < 1e-6 * was; } check("Nothing is lost or made up when bags grow and divide", ok);
        w = world(9, 384, true, 1, 0, false, 1); age(w, 100); check("Nine kinds in a ring fall apart inside bags, with no cheats at all", w.whole() == 0);
        w = world(4, 192, true, 1, 0, false, 1); age(w, 100); check("Four kinds in a ring do not", w.whole() > .8);
        w = world(9, 384, false, 1, 0, false, 1); age(w, 200); check("Nine kinds that all help each other last", w.whole() > .5);
        w = world(9, 24, false, 1, 0, false, 1); age(w, 100); check("But not in bags that divide at 24, where some kind is always left out", w.whole() == 0);
        w = world(9, 384, false, 2, .001, false, 1); age(w, 300); World v = world(9, 384, false, 2, .001, true, 1); age(v, 300); check("With greedy cheats, 1 copy in 1,000, bags last and an open pot does not", w.whole() > .2 && v.whole() == 0);
        System.out.println(all ? "All checks passed." : "SOMETHING IS WRONG."); if (!all) System.exit(1);
    }

    public static void main(String[] args) {
        if (args.length > 0 && args[0].equals("--test")) { test(); return; }
        SwingUtilities.invokeLater(() -> { try { UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName()); } catch (Exception ignored) { } JFrame f = new JFrame("Bags Lab"); f.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE); f.setContentPane(content(new Lab(), new Sizes(), new Cheats())); Rectangle s = GraphicsEnvironment.getLocalGraphicsEnvironment().getMaximumWindowBounds(); f.setSize(Math.min(1160, s.width), Math.min(960, s.height)); f.setLocationRelativeTo(null); f.setVisible(true); });
    }
}
