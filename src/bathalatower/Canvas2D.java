package bathalatower;

import java.awt.AlphaComposite;
import java.awt.Color;
import java.awt.Composite;
import java.awt.Font;
import java.awt.BasicStroke;
import java.awt.Graphics2D;
import java.awt.Paint;
import java.awt.RadialGradientPaint;
import java.awt.RenderingHints;
import java.awt.Shape;
import java.awt.Stroke;
import java.awt.font.FontRenderContext;
import java.awt.font.TextLayout;
import java.awt.geom.AffineTransform;
import java.awt.geom.Arc2D;
import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.ArrayDeque;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.function.Consumer;

/**
 * A small imitation of the HTML canvas 2D context. State persists between calls
 * exactly as it does on a canvas, so the game code can keep its original structure.
 */
final class Canvas2D {
    final int width, height;
    final BufferedImage img;
    final Graphics2D g2;

    // ---- drawing state (same names as the canvas properties) ----
    Paint fill = Color.BLACK, stroke = Color.BLACK;
    double lineWidth = 1, globalAlpha = 1, shadowBlur = 0;
    String lineJoin = "miter", textAlign = "left", filter = "none";
    Color shadowColor = new Color(0, 0, 0, 0);
    boolean smoothing = true;
    Font font = Fonts.get("normal", 10, Fonts.FB);

    private Path2D.Double path = new Path2D.Double();

    private static final class St {
        Paint fill, stroke;
        double lw, ga, sb;
        String lj, ta, flt;
        Color sc;
        boolean sm;
        Font font;
        AffineTransform tf;
    }

    private final ArrayDeque<St> stack = new ArrayDeque<>();

    Canvas2D(int w, int h) {
        width = w;
        height = h;
        img = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        g2 = img.createGraphics();
        applyHints(g2);
    }

    private void applyHints(Graphics2D g) {
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_STROKE_CONTROL, RenderingHints.VALUE_STROKE_PURE);
        g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        g.setRenderingHint(RenderingHints.KEY_FRACTIONALMETRICS, RenderingHints.VALUE_FRACTIONALMETRICS_ON);
        g.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, smoothing
                ? RenderingHints.VALUE_INTERPOLATION_BILINEAR : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    }

    // ---- colors ----
    private static final HashMap<String, Color> CC = new HashMap<>();

    static Color css(String s) {
        Color c = CC.get(s);
        if (c == null) {
            c = parse(s);
            if (CC.size() > 4000) CC.clear();
            CC.put(s, c);
        }
        return c;
    }

    static Color rgba(double r, double g, double b, double a) {
        return new Color(clamp255(r) / 255f, clamp255(g) / 255f, clamp255(b) / 255f, (float) Math.max(0, Math.min(1, a)));
    }

    private static float clamp255(double v) {
        return (float) Math.max(0, Math.min(255, Math.round(v)));
    }

    private static Color parse(String s) {
        s = s.trim();
        if (s.startsWith("#")) {
            String h = s.substring(1);
            if (h.length() == 3) h = "" + h.charAt(0) + h.charAt(0) + h.charAt(1) + h.charAt(1) + h.charAt(2) + h.charAt(2);
            int v = Integer.parseInt(h, 16);
            return new Color((v >> 16) & 255, (v >> 8) & 255, v & 255);
        }
        int p = s.indexOf('(');
        String[] a = s.substring(p + 1, s.indexOf(')')).split(",");
        double al = a.length > 3 ? Double.parseDouble(a[3].trim()) : 1;
        return rgba(Double.parseDouble(a[0].trim()), Double.parseDouble(a[1].trim()), Double.parseDouble(a[2].trim()), al);
    }

    void fillStyle(String c) { fill = css(c); }
    void fillStyle(Paint p) { fill = p; }
    void strokeStyle(String c) { stroke = css(c); }
    void strokeStyle(Paint p) { stroke = p; }
    void shadowColor(String c) { shadowColor = css(c); }

    /** Concentric radial gradient: colour c0 up to radius r0, fading to c1 at radius r1. */
    static Paint radial(double cx, double cy, double r0, double r1, Color c0, Color c1) {
        return new RadialGradientPaint(new Point2D.Double(cx, cy), (float) r1,
                new float[]{0f, (float) (r0 / r1), 1f}, new Color[]{c0, c0, c1});
    }

    // ---- state stack and transforms ----
    void save() {
        St s = new St();
        s.fill = fill; s.stroke = stroke; s.lw = lineWidth; s.ga = globalAlpha; s.sb = shadowBlur;
        s.lj = lineJoin; s.ta = textAlign; s.flt = filter; s.sc = shadowColor; s.sm = smoothing;
        s.font = font; s.tf = g2.getTransform();
        stack.push(s);
    }

    void restore() {
        if (stack.isEmpty()) return;
        St s = stack.pop();
        fill = s.fill; stroke = s.stroke; lineWidth = s.lw; globalAlpha = s.ga; shadowBlur = s.sb;
        lineJoin = s.lj; textAlign = s.ta; filter = s.flt; shadowColor = s.sc; smoothing = s.sm;
        font = s.font; g2.setTransform(s.tf);
    }

    void translate(double x, double y) { g2.translate(x, y); }
    void scale(double x, double y) { g2.scale(x, y); }
    void rotate(double a) { g2.rotate(a); }

    // ---- painting core ----
    private void prep() {
        g2.setComposite(AlphaComposite.getInstance(AlphaComposite.SRC_OVER, (float) Math.max(0, Math.min(1, globalAlpha))));
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, smoothing
                ? RenderingHints.VALUE_INTERPOLATION_BILINEAR : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
    }

    private Stroke makeStroke() {
        int j = lineJoin.equals("round") ? BasicStroke.JOIN_ROUND : lineJoin.equals("bevel") ? BasicStroke.JOIN_BEVEL : BasicStroke.JOIN_MITER;
        return new BasicStroke((float) lineWidth, BasicStroke.CAP_BUTT, j, 10f);
    }

    private void paint(Consumer<Graphics2D> op, Rectangle2D userBounds) {
        prep();
        if (shadowBlur > 0 && shadowColor.getAlpha() > 0) shadow(op, userBounds);
        op.accept(g2);
    }

    private void drawShape(Shape s, boolean doFill) {
        final Paint p = doFill ? fill : stroke;
        final Stroke st = doFill ? null : makeStroke();
        Rectangle2D b = doFill ? s.getBounds2D() : st.createStrokedShape(s).getBounds2D();
        paint(tg -> {
            tg.setPaint(p);
            if (doFill) tg.fill(s);
            else { tg.setStroke(st); tg.draw(s); }
        }, b);
    }

    private void shadow(Consumer<Graphics2D> op, Rectangle2D userBounds) {
        AffineTransform tf = g2.getTransform();
        Rectangle2D db = tf.createTransformedShape(userBounds).getBounds2D();
        int pad = (int) Math.ceil(shadowBlur * 1.5) + 2;
        int bx = (int) Math.floor(db.getX()) - pad, by = (int) Math.floor(db.getY()) - pad;
        int bw = (int) Math.ceil(db.getWidth()) + 2 * pad + 1, bh = (int) Math.ceil(db.getHeight()) + 2 * pad + 1;
        int x0 = Math.max(bx, -pad), y0 = Math.max(by, -pad);
        int x1 = Math.min(bx + bw, width + pad), y1 = Math.min(by + bh, height + pad);
        bx = x0; by = y0; bw = x1 - x0; bh = y1 - y0;
        if (bw <= 0 || bh <= 0) return;
        BufferedImage t = new BufferedImage(bw, bh, BufferedImage.TYPE_INT_ARGB);
        Graphics2D tg = t.createGraphics();
        applyHints(tg);
        tg.setRenderingHint(RenderingHints.KEY_INTERPOLATION, smoothing
                ? RenderingHints.VALUE_INTERPOLATION_BILINEAR : RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
        tg.translate(-bx, -by);
        tg.transform(tf);
        tg.setComposite(g2.getComposite());
        op.accept(tg);
        tg.dispose();
        int[] px = ((DataBufferInt) t.getRaster().getDataBuffer()).getData();
        float[] a = new float[bw * bh];
        for (int i = 0; i < a.length; i++) a[i] = (px[i] >>> 24) / 255f;
        blur(a, bw, bh, shadowBlur / 2.0);
        int rgb = shadowColor.getRGB() & 0xFFFFFF;
        float sa = shadowColor.getAlpha() / 255f;
        for (int i = 0; i < a.length; i++) {
            int al = Math.round(Math.min(1f, a[i] * sa) * 255f);
            px[i] = (al << 24) | rgb;
        }
        AffineTransform old = g2.getTransform();
        Composite oc = g2.getComposite();
        g2.setTransform(new AffineTransform());
        g2.setComposite(AlphaComposite.SrcOver);
        g2.drawImage(t, bx, by, null);
        g2.setTransform(old);
        g2.setComposite(oc);
    }

    private static void blur(float[] a, int w, int h, double sigma) {
        if (sigma < 0.4) return;
        int r = (int) Math.ceil(sigma * 3);
        float[] k = new float[2 * r + 1];
        float sum = 0;
        for (int i = -r; i <= r; i++) {
            k[i + r] = (float) Math.exp(-(i * (double) i) / (2 * sigma * sigma));
            sum += k[i + r];
        }
        for (int i = 0; i < k.length; i++) k[i] /= sum;
        float[] tmp = new float[a.length];
        for (int y = 0; y < h; y++) {
            int row = y * w;
            for (int x = 0; x < w; x++) {
                float acc = 0;
                int lo = Math.max(-r, -x), hi = Math.min(r, w - 1 - x);
                for (int j = lo; j <= hi; j++) acc += a[row + x + j] * k[j + r];
                tmp[row + x] = acc;
            }
        }
        for (int y = 0; y < h; y++) {
            int lo = Math.max(-r, -y), hi = Math.min(r, h - 1 - y);
            for (int x = 0; x < w; x++) {
                float acc = 0;
                for (int j = lo; j <= hi; j++) acc += tmp[(y + j) * w + x] * k[j + r];
                a[y * w + x] = acc;
            }
        }
    }

    private static boolean fin(double... v) {
        for (double d : v) if (Double.isNaN(d) || Double.isInfinite(d)) return false;
        return true;
    }

    // ---- rectangles ----
    void fillRect(double x, double y, double w, double h) {
        if (!fin(x, y, w, h)) return;
        if (w < 0) { x += w; w = -w; }
        if (h < 0) { y += h; h = -h; }
        if (w == 0 || h == 0) return;
        if (shadowBlur <= 0 && fill instanceof Color) {
            AffineTransform t = g2.getTransform();
            if (t.getType() <= AffineTransform.TYPE_TRANSLATION && t.getTranslateX() == Math.rint(t.getTranslateX())
                    && t.getTranslateY() == Math.rint(t.getTranslateY())
                    && x == Math.rint(x) && y == Math.rint(y) && w == Math.rint(w) && h == Math.rint(h)) {
                prep();
                g2.setColor((Color) fill);
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
                g2.fillRect((int) (x + t.getTranslateX()), (int) (y + t.getTranslateY()), (int) w, (int) h);
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                return;
            }
        }
        drawShape(new Rectangle2D.Double(x, y, w, h), true);
    }

    void strokeRect(double x, double y, double w, double h) {
        if (!fin(x, y, w, h)) return;
        drawShape(new Rectangle2D.Double(x, y, w, h), false);
    }

    void clearRect(double x, double y, double w, double h) {
        Composite oc = g2.getComposite();
        g2.setComposite(AlphaComposite.Clear);
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_OFF);
        g2.fill(new Rectangle2D.Double(x, y, w, h));
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setComposite(oc);
    }

    // ---- paths ----
    void beginPath() { path = new Path2D.Double(); }

    void moveTo(double x, double y) { path.moveTo(x, y); }

    void lineTo(double x, double y) {
        if (path.getCurrentPoint() == null) path.moveTo(x, y);
        else path.lineTo(x, y);
    }

    void closePath() {
        if (path.getCurrentPoint() != null) path.closePath();
    }

    private static double sweep(double a0, double a1) {
        double d = a1 - a0;
        if (d >= 2 * Math.PI) return 2 * Math.PI;
        d %= 2 * Math.PI;
        if (d < 0) d += 2 * Math.PI;
        return d;
    }

    void arc(double x, double y, double r, double a0, double a1) {
        if (!fin(x, y, r, a0, a1) || r < 0) return;
        Arc2D.Double arc = new Arc2D.Double(x - r, y - r, 2 * r, 2 * r, -Math.toDegrees(a0), -Math.toDegrees(sweep(a0, a1)), Arc2D.OPEN);
        path.append(arc, true);
    }

    void ellipse(double x, double y, double rx, double ry, double rot, double a0, double a1) {
        AffineTransform at = AffineTransform.getTranslateInstance(x, y);
        at.rotate(rot);
        Arc2D.Double arc = new Arc2D.Double(-rx, -ry, 2 * rx, 2 * ry, -Math.toDegrees(a0), -Math.toDegrees(sweep(a0, a1)), Arc2D.OPEN);
        path.append(at.createTransformedShape(arc), true);
    }

    void fill() { drawShape(path, true); }

    void stroke() { drawShape(path, false); }

    // ---- text ----
    private static final FontRenderContext FRC = new FontRenderContext(null, true, true);
    private final Map<Font, Map<String, TextLayout>> layouts = new IdentityHashMap<>();

    private TextLayout layout(String s) {
        Map<String, TextLayout> m = layouts.computeIfAbsent(font, k -> new HashMap<>());
        TextLayout tl = m.get(s);
        if (tl == null) {
            if (m.size() > 600) m.clear();
            tl = new TextLayout(s, font, FRC);
            m.put(s, tl);
        }
        return tl;
    }

    double measureText(String s) {
        if (s == null || s.isEmpty()) return 0;
        return layout(s).getAdvance();
    }

    private void textOp(String s, double x, double y, boolean doFill) {
        if (s == null || s.isEmpty() || !fin(x, y)) return;
        TextLayout tl = layout(s);
        double w = tl.getAdvance();
        double ox = textAlign.equals("center") ? x - w / 2 : textAlign.equals("right") ? x - w : x;
        Shape outline = tl.getOutline(AffineTransform.getTranslateInstance(ox, y));
        drawShape(outline, doFill);
    }

    void fillText(String s, double x, double y) { textOp(s, x, y, true); }

    void strokeText(String s, double x, double y) { textOp(s, x, y, false); }

    // ---- images ----
    private static BufferedImage toImg(Object src) {
        return src instanceof Canvas2D ? ((Canvas2D) src).img : (BufferedImage) src;
    }

    static int iw(Object src) { return toImg(src).getWidth(); }
    static int ih(Object src) { return toImg(src).getHeight(); }

    void drawImage(Object src, double x, double y) {
        BufferedImage bi = toImg(src);
        drawImage(src, x, y, bi.getWidth(), bi.getHeight());
    }

    void drawImage(Object src, double x, double y, double w, double h) {
        if (!fin(x, y, w, h) || w == 0 || h == 0) return;
        BufferedImage bi0 = toImg(src);
        final BufferedImage bi = filter.equals("none") ? bi0 : Filters.apply(bi0, filter);
        final AffineTransform at = new AffineTransform();
        at.translate(x, y);
        at.scale(w / bi.getWidth(), h / bi.getHeight());
        paint(tg -> tg.drawImage(bi, at, null), new Rectangle2D.Double(x, y, w, h));
    }
}
