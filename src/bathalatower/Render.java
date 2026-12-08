package bathalatower;

import static bathalatower.Fonts.FB;
import static bathalatower.Fonts.FO;
import static bathalatower.Fonts.FP;
import static bathalatower.Game.*;

import bathalatower.Data.Sc;
import bathalatower.Data.Shot;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** All drawing. Each function mirrors the function of the same name in the HTML game. */
final class Render {
    static Canvas2D kubo, kidC;
    static final Map<String, Canvas2D> PC = new HashMap<>();
    static final Map<Integer, Canvas2D> BGC = new HashMap<>();
    static final int[] Z3 = {0, 0, 0};

    static void init() {
        kubo = makeKubo();
    }

    // ---------------------------------------------------------------- small helpers
    static Color rgba(double r, double gg, double b, double a) { return Canvas2D.rgba(r, gg, b, a); }

    static void font(String w, double z, int fam) { g.font = Fonts.get(w, z, fam); }

    static void R(Canvas2D x, double a, double b, double w, double h) {
        x.fillRect((int) a, (int) b, Math.max(1, (int) w), Math.max(1, (int) h));
    }

    // ---------------------------------------------------------------- kubo (the hut) and kid sprites
    static String[][] kG;
    static int kGW, kGH;

    static void px(int x, int y, String c) {
        if (x >= 0 && x < kGW && y >= 0 && y < kGH) kG[y][x] = c;
    }

    static void rc(int x, int y, int w, int h, String c) {
        for (int j = 0; j < h; j++) for (int i = 0; i < w; i++) px(x + i, y + j, c);
    }

    static Canvas2D makeKubo() {
        final int GW = 36, GH = 44, P = 6;
        kGW = GW; kGH = GH;
        kG = new String[GH][GW];
        long[] sd = {7};
        java.util.function.DoubleSupplier rnd = () -> {
            sd[0] = (sd[0] * 16807L) % 2147483647L;
            return sd[0] / 2147483647.0;
        };
        for (int x : new int[]{5, 12, 23, 30}) { rc(x, 31, 2, 13, "#6f5230"); rc(x, 31, 1, 13, "#8d6a3d"); }
        rc(3, 38, 30, 1, "#5b4226"); rc(3, 41, 30, 1, "#5b4226");
        rc(15, 31, 1, 13, "#9a7640"); rc(19, 31, 1, 13, "#9a7640");
        for (int y = 33; y < 44; y += 3) rc(15, y, 5, 1, "#b58c4e");
        rc(2, 29, 32, 2, "#a47c42");
        for (int x = 2; x < 34; x += 3) rc(x, 29, 1, 2, "#7c5a2e");
        rc(2, 29, 32, 1, "#c19a58");
        rc(6, 18, 24, 11, "#c2994f");
        for (int y = 18; y < 29; y++) for (int x = 6; x < 30; x++) if ((((x >> 1) + (y >> 1)) % 2) == 0) px(x, y, "#a8803c");
        for (int x = 6; x < 30; x += 4) rc(x, 18, 1, 11, "#7c5a2e");
        rc(14, 20, 6, 9, "#24160c"); rc(15, 21, 4, 8, "#3a2412"); rc(22, 21, 5, 5, "#24160c"); rc(23, 22, 3, 3, "#f0b84a"); rc(22, 26, 5, 1, "#7c5a2e");
        for (int r = 0; r < 17; r++) {
            int hw = 2 + r, y = 2 + r;
            for (int x = 18 - hw; x < 18 + hw; x++)
                px(x, y, ((x * 7 + r * 3) % 5 == 0) ? "#5e4821" : ((x * 5 + r) % 7 == 0) ? "#b8964a" : "#8c6d32");
        }
        for (int r = 2; r < 17; r += 3) for (int x = 0; x < GW; x++) if (kG[2 + r][x] != null && (x + r) % 2 == 0) px(x, 2 + r, "#6b5226");
        for (int x = 0; x < GW; x++) {
            if (kG[18][x] != null) {
                int L = 1 + (int) (rnd.getAsDouble() * 3);
                for (int k = 0; k < L; k++) px(x, 19 + k, k == L - 1 ? "#5e4821" : "#8c6d32");
            }
        }
        rc(16, 0, 4, 3, "#6b5226"); px(17, 0, "#b8964a");
        String O = "#150f0a";
        Canvas2D c = new Canvas2D(GW * P, GH * P);
        int[][] nb = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int y = 0; y < GH; y++) for (int x = 0; x < GW; x++) {
            String col = kG[y][x];
            if (col == null) {
                boolean n = false;
                for (int[] d : nb) {
                    int yy = y + d[1], xx = x + d[0];
                    if (yy >= 0 && yy < GH && xx >= 0 && xx < GW && kG[yy][xx] != null) n = true;
                }
                if (n) col = O;
            }
            if (col != null) { c.fillStyle(col); c.fillRect(x * P, y * P, P, P); }
        }
        return c;
    }

    static Canvas2D kid() {
        if (kidC != null) return kidC;
        String[] rows = {"..hhhhhh..", ".hhhhhhhh.", ".hssssssh.", ".hsessesh.", "..ssssss..", "..rrrrrr..", ".srrrrrrs.", ".srrrrrrs.", "..rrrrrr..",
                "..pp..pp..", "..pp..pp..", "..pp..pp..", "..bb..bb..", "..bb..bb.."};
        Map<Character, String> col = new HashMap<>();
        col.put('h', "#2a1a14"); col.put('s', "#f1c9a0"); col.put('e', "#150f0a"); col.put('r', "#a53a3a"); col.put('p', "#3a2a22"); col.put('b', "#1d140e");
        int P = 5;
        Canvas2D c = new Canvas2D(10 * P, 14 * P);
        int[][] nb = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int j = 0; j < 14; j++) for (int i = 0; i < 10; i++) {
            char ch = rows[j].charAt(i);
            String cc = col.get(ch);
            if (cc == null) {
                boolean n = false;
                for (int[] d : nb) {
                    int yy = j + d[1], xx = i + d[0];
                    if (yy >= 0 && yy < 14 && xx >= 0 && xx < 10 && rows[yy].charAt(xx) != '.') n = true;
                }
                if (n) cc = "#150f0a";
            }
            if (cc != null) { c.fillStyle(cc); c.fillRect(i * P, j * P, P, P); }
        }
        kidC = c;
        return c;
    }

    // ---------------------------------------------------------------- parchment ui and text
    static Canvas2D parch(int w, int h) {
        String k = w + "x" + h;
        Canvas2D c = PC.get(k);
        if (c != null) return c;
        c = new Canvas2D(w, h);
        c.fillStyle("#120a2a");
        c.fillRect(6, 0, w - 12, h); c.fillRect(0, 6, w, h - 12); c.fillRect(3, 3, w - 6, h - 6);
        c.fillStyle("#e6b422");
        c.fillRect(9, 3, w - 18, h - 6); c.fillRect(3, 9, w - 6, h - 18); c.fillRect(6, 6, w - 12, h - 12);
        c.fillStyle("#2b2058");
        c.fillRect(12, 6, w - 24, h - 12); c.fillRect(6, 12, w - 12, h - 24); c.fillRect(9, 9, w - 18, h - 18);
        c.fillStyle("rgba(10,6,30,.35)");
        c.fillRect(12, h - 14, w - 24, 4);
        c.fillStyle("rgba(255,255,255,.07)");
        c.fillRect(12, 10, w - 24, 3);
        PC.put(k, c);
        return c;
    }

    static void carve(String s, double x, double y, double z, boolean hl, String al, String col) {
        font("bold", z, FB);
        g.textAlign = al == null ? "center" : al;
        g.fillStyle("rgba(0,0,0,.75)");
        g.fillText(s, x + 2, y + 2);
        if (hl) { g.shadowColor("#ffd400"); g.shadowBlur = 14; }
        g.fillStyle(hl ? "#ffe45a" : (col == null ? "#e3d3a5" : col));
        g.fillText(s, x, y);
        g.shadowBlur = 0;
    }

    static void carve(String s, double x, double y, double z, boolean hl) { carve(s, x, y, z, hl, null, null); }

    static void txt(String s, double x, double y, double z, String c, String al) {
        font("bold", z, FB);
        g.fillStyle(c == null ? "#e8e2d0" : c);
        g.textAlign = al == null ? "left" : al;
        g.fillText(s, x, y);
    }

    static void txt(String s, double x, double y, double z, String c) { txt(s, x, y, z, c, null); }

    static void otx(String s, double x, double y, double z, String c, String al) {
        font("bold", z, FB);
        g.textAlign = al == null ? "left" : al;
        g.lineWidth = Math.max(3, z / 4);
        g.strokeStyle("#0a0a14");
        g.lineJoin = "round";
        g.strokeText(s, x, y);
        g.fillStyle(c == null ? "#e8e2d0" : c);
        g.fillText(s, x, y);
    }

    static void otx(String s, double x, double y, double z, String c) { otx(s, x, y, z, c, null); }

    static void ltxt(String s, double x, double y, double z, String al) {
        txt(s, x + 2, y + 2, z, "#000", al);
        txt(s, x, y, z, "#f2ecd8", al);
    }

    static List<String> wrap(String s, double mw) {
        String[] w = s.split(" ", -1);
        String l = "";
        List<String> o = new ArrayList<>();
        for (String x : w) {
            String t = !l.isEmpty() ? l + " " + x : x;
            if (g.measureText(t) > mw && !l.isEmpty()) { o.add(l); l = x; } else l = t;
        }
        o.add(l);
        return o;
    }

    static boolean panel(Rc b, String label, double z, boolean live, boolean force) {
        boolean hl = live && over(b);
        if (hl) hot = true;
        Canvas2D img = parch((int) b.w, (int) b.h);
        if (hl) { g.shadowColor("#ffd400"); g.shadowBlur = 24; }
        g.drawImage(img, b.x, b.y);
        g.shadowBlur = 0;
        if (hl) {
            g.fillStyle("rgba(255,220,80,.10)");
            g.fillRect(b.x + 3, b.y + 3, b.w - 6, b.h - 6);
            g.strokeStyle("rgba(255,224,90,.85)");
            g.lineWidth = 2;
            g.strokeRect(b.x + 2, b.y + 2, b.w - 4, b.h - 4);
        }
        if (label != null && !label.isEmpty()) carve(label, b.x + b.w / 2, b.y + b.h / 2 + z * .35, z, hl || force);
        return hl;
    }

    // ---------------------------------------------------------------- clouds and transition
    static final List<double[]> CL = new ArrayList<>();

    static {
        for (int r = 0; r < 9; r++) for (int c = 0; c < 7; c++)
            CL.add(new double[]{c * 165 - 60 + (r % 2) * 80, r * 68 - 20, 200 + ((r * 7 + c * 13) % 5) * 18, (r + c) % 2 != 0 ? 1 : -1, (r * 3 + c) % 7});
    }

    static void cloud(double x, double y, double w) {
        double[] fs = {.35, .6, .85, 1, .9, .7, .4};
        for (int i = 0; i < fs.length; i++) {
            double f = fs[i];
            double ww = Math.round(w * f / 4) * 4, xx = x + Math.round(w * (1 - f) / 2 / 4) * 4;
            g.fillStyle(i < 3 ? "#ffffff" : i < 5 ? "#dfe6ff" : "#b5c2f0");
            g.fillRect(xx, y + i * 10, ww, 10);
        }
    }

    static void drawTrans(double t) {
        if (trans == null) return;
        double p = trans.p;
        double e = p < .5 ? 2 * p * p : 1 - Math.pow(-2 * p + 2, 2) / 2;
        for (double[] c : CL) {
            double off = (1 - e) * c[3] * (W + 340);
            double x = Math.round((c[0] + off + Math.sin(t * 1.5 + c[4]) * 6) / 4) * 4;
            double y = Math.round((c[1] + Math.cos(t + c[4]) * 4) / 4) * 4;
            cloud(x, y, c[2]);
        }
        if (e > .9) {
            g.fillStyle(rgba(214, 224, 252, Math.min(1, (e - .9) * 10)));
            g.fillRect(0, 0, W, H);
        }
    }

    // ---------------------------------------------------------------- stars hud
    static final String[] STAR = {"....X....", "...XXX...", "XXXXXXXXX", ".XXXXXXX.", "..XXXXX..", "..XXXXX..", ".XXX.XXX.", ".XX...XX.", "X.......X"};

    static void starD(String c, double x, double y, double s, double ox, double oy) {
        g.fillStyle(c);
        for (int j = 0; j < STAR.length; j++) for (int i = 0; i < 9; i++)
            if (STAR[j].charAt(i) == 'X') g.fillRect(x + i * s + ox, y + j * s + oy, s, s);
    }

    static void star(double x, double y, double s, boolean full) {
        double[][] o = {{-s, 0}, {s, 0}, {0, -s}, {0, s}};
        for (double[] d : o) starD("#150f0a", x, y, s, d[0], d[1]);
        starD(full ? "#ffd23a" : "#4a4a52", x, y, s, 0, 0);
        if (full) { g.fillStyle("#fff3b0"); g.fillRect(x + 4 * s, y + 2 * s, s, s); }
    }

    // ---------------------------------------------------------------- backdrops
    static void disc(Canvas2D x, double cx, double cy, double rr, Object col) {
        if (col instanceof Color) x.fillStyle((Color) col); else x.fillStyle((String) col);
        for (double d = -rr; d <= rr; d++) {
            double w = Math.round(Math.sqrt(rr * rr - d * d));
            R(x, cx - w, cy + d, w * 2 + 1, 1);
        }
    }

    static Canvas2D bgOf(int gi) {
        Canvas2D cached = BGC.get(gi);
        if (cached != null) return cached;
        Sc p = Data.SC[gi];
        Canvas2D x = new Canvas2D(240, 135);
        long[] sd = {gi * 977L + 31};
        java.util.function.DoubleSupplier r = () -> {
            sd[0] = (sd[0] * 16807L) % 2147483647L;
            return sd[0] / 2147483647.0;
        };
        for (int y = 0; y < 113; y++) {
            x.fillStyle(mixc(p.top, p.hor, Math.floor(y / 113.0 * 14) / 14));
            R(x, 0, y, 240, 1);
        }
        for (int k = 0; k < p.st; k++) {
            x.fillStyle("rgba(255,255,230," + (.3 + r.getAsDouble() * .6) + ")");
            double a = r.getAsDouble() * 240, b = r.getAsDouble() * 70;
            R(x, a, b, 1, 1);
        }
        double mx0 = p.sunN[0], my0 = p.sunN[1], mr = p.sunN[2];
        String mc = p.sunC;
        disc(x, mx0, my0, mr + 4, "rgba(" + mc + ",.14)");
        disc(x, mx0, my0, mr, "rgb(" + mc + ")");
        double amp = p.k.equals("peaks") || p.k.equals("citadel") ? 34 : p.k.equals("desert") ? 14 : 18;
        double[] ph = {r.getAsDouble() * 6, r.getAsDouble() * 6, r.getAsDouble() * 6};
        x.fillStyle(mixc(p.far, p.hor, .3));
        for (int X = 0; X < 240; X++) {
            double h = amp * (.5 + .5 * Math.sin(X * .04 + ph[0])) + 10 * Math.sin(X * .11 + ph[1]) + 5 * Math.sin(X * .27 + ph[2]);
            double y0 = Math.round(92 - h);
            R(x, X, y0, 1, 113 - y0);
        }
        x.fillStyle(mixc(p.near, p.far, .45));
        for (int X = 0; X < 240; X++) {
            double y0 = Math.round(102 - 12 * (.5 + .5 * Math.sin(X * .07 + ph[1])) - 4 * Math.sin(X * .2 + ph[2]));
            R(x, X, y0, 1, 113 - y0);
        }
        Color nc = mixc(p.near, Z3, .15), lc = mixc(p.near, p.far, .25);
        if (p.k.equals("woods")) {
            for (int k = 0; k < 12; k++) {
                double tx = r.getAsDouble() * 240, th = 24 + r.getAsDouble() * 34;
                x.fillStyle(nc);
                R(x, tx, 113 - th, 3, th);
                for (int b = 0; b < 4; b++) {
                    double a1 = Math.round(tx + 1 + (r.getAsDouble() - .5) * 14);
                    double a2 = Math.round(113 - th + (r.getAsDouble() - .5) * 8);
                    double a3 = Math.round(7 + r.getAsDouble() * 6);
                    disc(x, a1, a2, a3, lc);
                }
            }
        } else if (p.k.equals("desert")) {
            for (int k = 0; k < 5; k++) {
                double cx = r.getAsDouble() * 240, cw = 40 + r.getAsDouble() * 50, ch = 14 + r.getAsDouble() * 18;
                x.fillStyle(mixc(p.near, p.hor, .2));
                for (int yy = 0; yy < ch; yy++) {
                    double w = cw * (.5 + .5 * Math.cos(yy / ch * 1.5)) * .5;
                    R(x, cx - w, 113 - ch + yy, w * 2, 1);
                }
            }
            for (int k = 0; k < 7; k++) {
                double cx = r.getAsDouble() * 240, ch = 10 + r.getAsDouble() * 12;
                x.fillStyle(mixc(new int[]{40, 110, 50}, p.near, .2));
                R(x, cx, 113 - ch, 3, ch);
                R(x, cx - 3, 113 - ch * .7, 3, 2);
                R(x, cx - 3, 113 - ch * .7 - 4, 2, 5);
                R(x, cx + 3, 113 - ch * .55, 3, 2);
                R(x, cx + 4, 113 - ch * .55 - 4, 2, 5);
            }
        } else if (p.k.equals("peaks") || p.k.equals("citadel")) {
            for (int k = 0; k < 6; k++) {
                double px0 = r.getAsDouble() * 240, pw = 26 + r.getAsDouble() * 34, ph2 = 40 + r.getAsDouble() * 45;
                for (int yy = 0; yy < ph2; yy++) {
                    double hf = pw / 2 * (yy / ph2);
                    x.fillStyle((p.k.equals("peaks") && yy < ph2 * .3) ? mixc(new int[]{235, 240, 255}, p.hor, .2) : mixc(p.near, Z3, .1));
                    R(x, px0 - hf, 113 - ph2 + yy, hf * 2, 1);
                }
                if (p.k.equals("citadel")) for (int q = 0; q < 10; q++) {
                    x.fillStyle(mixc(new int[]{255, 140, 40}, new int[]{255, 220, 90}, r.getAsDouble()));
                    double a1 = px0 - pw / 3 + r.getAsDouble() * pw * .66;
                    double a2 = 113 - ph2 * .7 + r.getAsDouble() * ph2 * .6;
                    R(x, a1, a2, 1, 2);
                }
            }
            if (p.k.equals("citadel")) {
                x.fillStyle("rgb(14,6,10)");
                R(x, 170, 52, 34, 40); R(x, 166, 46, 6, 46); R(x, 200, 46, 6, 46); R(x, 180, 40, 6, 12); R(x, 190, 40, 6, 12);
                x.fillStyle("rgb(255,200,80)");
                R(x, 176, 60, 2, 3); R(x, 184, 60, 2, 3); R(x, 192, 60, 2, 3); R(x, 180, 72, 2, 3); R(x, 194, 72, 2, 3);
                for (int X = 0; X < 240; X++) {
                    x.fillStyle(X % 3 != 0 ? "rgb(255,120,30)" : "rgb(255,200,80)");
                    R(x, X, 108 + (X % 2), 1, 5);
                }
            }
        } else if (p.k.equals("marsh")) {
            x.fillStyle(mixc(p.near, Z3, .2));
            for (int k = 0; k < 9; k++) {
                double tx = r.getAsDouble() * 240, th = 26 + r.getAsDouble() * 30;
                R(x, tx, 113 - th, 2, th);
                R(x, tx - 6, 113 - th + 8, 6, 1);
                R(x, tx + 2, 113 - th + 14, 7, 1);
                R(x, tx - 4, 113 - th + 4, 1, 5);
            }
            for (int Y = 104; Y < 113; Y += 2) {
                x.fillStyle(mixc(p.hor, p.near, .55 + ((Y * 7) % 5) * .05));
                R(x, 0, Y, 240, 1);
            }
            for (int k = 0; k < 16; k++) {
                x.fillStyle(mixc(p.near, new int[]{60, 120, 70}, .3));
                double a1 = r.getAsDouble() * 240, a2 = 100 + r.getAsDouble() * 8;
                R(x, a1, a2, 1, 6);
            }
        } else {
            for (int k = 0; k < 10; k++) {
                double mx = r.getAsDouble() * 240, mh = 18 + r.getAsDouble() * 30, mw = 8 + r.getAsDouble() * 12;
                x.fillStyle(mixc(new int[]{200, 170, 220}, p.near, .4));
                R(x, mx - 1, 113 - mh, 3, mh);
                x.fillStyle(mixc(new int[]{150, 60, 200}, new int[]{60, 20, 110}, r.getAsDouble() * .6));
                for (int yy = 0; yy < mw * .55; yy++) {
                    double w = mw * Math.sqrt(1 - Math.pow(1 - yy / (mw * .55), 2));
                    R(x, mx - w, 113 - mh - yy, w * 2, 1);
                }
                x.fillStyle("rgb(230,200,255)");
                R(x, mx - 2, 113 - mh - mw * .3, 1, 1);
            }
        }
        x.fillStyle(mixc(p.near, Z3, .4));
        R(x, 0, 113, 240, 22);
        Canvas2D o = new Canvas2D(W, H);
        o.smoothing = false;
        o.drawImage(x, 0, 0, W, H);
        BGC.put(gi, o);
        return o;
    }

    static void weather(double t, String type) {
        if (SV.optWeather == 0 || type.equals("none") || type.equals("fog")) return;
        double s = 3;
        if (type.equals("rain")) {
            g.strokeStyle("rgba(170,190,230,.35)");
            g.lineWidth = 2;
            g.beginPath();
            for (int i = 0; i < 70; i++) {
                double x = ((i * 97 + t * (300 + i % 5 * 40)) % 1100) - 70, y = ((i * 53 + t * (520 + i % 7 * 30)) % 560) - 20;
                g.moveTo(x, y);
                g.lineTo(x - 6, y + 14);
            }
            g.stroke();
        } else if (type.equals("snow") || type.equals("ash")) {
            g.fillStyle(type.equals("snow") ? "rgba(240,244,255,.8)" : "rgba(190,150,100,.6)");
            for (int i = 0; i < 60; i++) {
                double x = ((i * 83 + t * (20 + i % 4 * 8) + Math.sin(t + i) * 20) % 1100) - 60, y = ((i * 61 + t * (50 + i % 5 * 14)) % 580) - 20;
                g.fillRect(Math.round(x), Math.round(y), s, s);
            }
        } else if (type.equals("fire")) {
            for (int i = 0; i < 40; i++) {
                double x = (i * 97) % 960, y = 540 - ((t * (40 + i % 5 * 14) + i * 37) % 260);
                g.fillStyle(i % 2 != 0 ? "#ff8a2e" : "#ffd86b");
                g.fillRect(x + Math.round(Math.sin(t + i) * 10), Math.round(y), s, s);
            }
        } else if (type.equals("fly")) {
            for (int i = 0; i < 26; i++) {
                double x = (i * 131) % 960 + Math.sin(t * .7 + i) * 30, y = 200 + (i * 47) % 240 + Math.cos(t * .5 + i) * 20;
                g.fillStyle(rgba(255, 240, 120, .3 + .6 * Math.abs(Math.sin(t * 1.6 + i))));
                g.fillRect(Math.round(x), Math.round(y), s, s);
            }
        }
    }

    static void drawBackdrop(int gi, double t, boolean live) {
        Data.Lc c = Data.LC[gi];
        g.drawImage(bgOf(gi), 0, 0, W, H);
        g.fillStyle(rgba(180, 170, 200, c.fog));
        for (int k = 0; k < 3; k++) {
            double x = ((t * (8 + k * 5) + k * 330) % 1300) - 300;
            g.fillRect(x, 380 + k * 28, 420, 26);
        }
        if (live && skyT > 0) {
            g.strokeStyle("#e8f0ff");
            g.lineWidth = 5;
            g.beginPath();
            double x = skyX, y = 0;
            g.moveTo(x, y);
            while (y < 380) {
                x += (Math.random() - .5) * 50;
                y += 40 + Math.random() * 30;
                g.lineTo(x, y);
            }
            g.stroke();
        }
        g.drawImage(IM.get("stone"), -760, 446);
        g.drawImage(IM.get("stone"), 100, 446);
        g.fillStyle(Data.GT[gi]);
        g.fillRect(-30, 446, W + 60, H);
    }

    // ---------------------------------------------------------------- play scene
    static void scene(double t, boolean live) {
        drawBackdrop(gl, t, live);
        g.drawImage(kubo, 0, 458 - kubo.height);
        double fl = .8 + .2 * Math.sin(t * 9 + Math.sin(t * 3));
        double[][] glow = {{70, .05}, {48, .07}, {28, .1}};
        for (double[] a : glow) {
            g.fillStyle(rgba(255, 176, 70, a[1] * fl));
            g.beginPath();
            g.arc(99, 334, a[0], 0, 6.283);
            g.fill();
        }
        {
            BufferedImage hi = hs(SV.heroCls);
            long sw = Math.round(hi.getWidth() * .85), sh = Math.round(hi.getHeight() * .85);
            g.smoothing = true;
            g.drawImage(hi, Math.round(hx - sw / 2.0 + (castT > 0 && SV.heroCls != 0 ? -4 : 0)), Math.round(452 - sh + Math.sin(t * 2) * 2), sw, sh);
            g.smoothing = false;
        }
        if (shield) {
            g.strokeStyle(rgba(143, 227, 255, .5 + .3 * Math.sin(t * 5)));
            g.lineWidth = 3;
            g.beginPath();
            g.arc(100, 400, 56, 0, 6.283);
            g.stroke();
        }
        BufferedImage en = IM.get("Maligno");
        g.drawImage(en, Math.round(885 - en.getWidth() / 2.0), Math.round(452 + Math.sin(t * 2) * 2 - en.getHeight()));
        if (tbub != null && tbub.l > 0) {
            font("bold", 16, FB);
            double w = g.measureText(tbub.t) + 20, bx = Math.min(W - w - 8, 885 - w / 2), by = 452 - en.getHeight() - 44;
            g.fillStyle("#150f0a");
            g.fillRect(bx - 2, by - 2, w + 4, 34);
            g.fillStyle("#e3d3a5");
            g.fillRect(bx, by, w, 30);
            txt(tbub.t, bx + 10, by + 21, 16, "#150f0a");
            g.fillStyle("#e3d3a5");
            g.fillRect(880, by + 30, 10, 8);
        }
        for (Mon m : mons) {
            g.save();
            double by = Math.round(452 + Math.sin(t * 5 + m.ph) * 3);
            g.globalAlpha = m.dying ? Math.max(0, m.fade * 2) : 1;
            if (m.flash > 0 || m.dying) g.filter = "brightness(2.4) saturate(1.6)";
            else if (freezeT > 0) g.filter = "hue-rotate(160deg) brightness(1.3)";
            g.drawImage(IM.get(m.n), Math.round(m.x - m.w / 2), by - m.h);
            g.restore();
            otx(m.n, m.x, m.boss ? by - m.h - 24 : by - m.h - 6, 12, "#f2ecd8", "center");
            if (m.boss) {
                g.fillStyle("#401818");
                g.fillRect(m.x - 55, 452 - m.h - 16, 110, 8);
                g.fillStyle("#d34a4a");
                g.fillRect(m.x - 55, 452 - m.h - 16, 110.0 * m.hp / m.mhp, 8);
            }
        }
        for (Proj p : proj) {
            double x = Math.round(p.x), y = Math.round(p.y);
            Mon m = p.m;
            if (p.t.equals("arrow")) {
                g.save();
                g.translate(x, y);
                g.rotate(p.a);
                if (p.e) { g.fillStyle("rgba(143,227,255,.35)"); g.fillRect(-30, -6, 48, 12); }
                g.fillStyle("#8a5a2a");
                g.fillRect(-26, -2, 38, 4);
                g.fillStyle("#e8e8f0");
                g.beginPath();
                g.moveTo(18, 0);
                g.lineTo(8, -6);
                g.lineTo(8, 6);
                g.closePath();
                g.fill();
                g.fillStyle("#d34a4a");
                g.fillRect(-28, -5, 8, 3);
                g.fillRect(-28, 2, 8, 3);
                g.restore();
            } else if (p.t.equals("orb")) {
                double r = p.e ? 15 : 11;
                g.fillStyle("rgba(160,90,255,.25)");
                g.beginPath();
                g.arc(x, y, r + 8, 0, 6.283);
                g.fill();
                g.fillStyle("#8a4af0");
                g.fillRect(x - r, y - r, r * 2, r * 2);
                g.fillStyle("#c78bff");
                g.fillRect(x - r + 4, y - r + 4, r * 2 - 8, r * 2 - 8);
                g.fillStyle(p.e ? "#cfeaff" : "#fff");
                g.fillRect(x - 4, y - 4, 8, 8);
            } else if (p.t.equals("bolt")) {
                double ox = ORG[2][0], oy = ORG[2][1], tx = m.x, ty = 452 - m.h / 2;
                g.strokeStyle("#8fe3ff");
                g.lineWidth = p.e ? 9 : 6;
                g.beginPath();
                g.moveTo(ox, oy);
                for (int k = 1; k < 9; k++)
                    g.lineTo(ox + (tx - ox) * k / 9 + (Math.random() - .5) * 34, oy + (ty - oy) * k / 9 + (Math.random() - .5) * 34);
                g.lineTo(tx, ty);
                g.stroke();
                g.strokeStyle("#fff");
                g.lineWidth = 2;
                g.stroke();
            } else if (p.t.equals("slash")) {
                if (p.ph == 1) {
                    double a = Math.max(0, 1 - p.tm / .22);
                    g.save();
                    g.globalAlpha = a;
                    g.strokeStyle(p.e ? "#8fe3ff" : "#fff");
                    g.lineWidth = 10;
                    g.beginPath();
                    g.arc(m.x + 20, 452 - m.h / 2, Math.max(40, m.h * .5), -1.1 + p.tm * 5, .6 + p.tm * 5);
                    g.stroke();
                    g.strokeStyle("#ffd86b");
                    g.lineWidth = 3;
                    g.stroke();
                    g.restore();
                }
            } else {
                g.fillStyle("rgba(120,190,255,.35)");
                g.fillRect(x - 14, 0, 28, y);
                g.fillStyle("rgba(190,230,255,.7)");
                g.fillRect(x - 6, 0, 12, y);
                g.fillStyle("#fff");
                g.fillRect(x - 2, 0, 4, y);
            }
        }
        if (flashT > 0) {
            g.strokeStyle("#fff6a8");
            g.lineWidth = 4;
            for (Mon m : mons) {
                g.beginPath();
                g.moveTo(m.x - 30, 0);
                g.lineTo(m.x + 20, 120);
                g.lineTo(m.x - 10, 200);
                g.lineTo(m.x, 452 - m.h / 2);
                g.stroke();
            }
        }
        if (arrT > 0) {
            g.strokeStyle("#ffd86b");
            g.lineWidth = 3;
            for (Mon m : mons) for (int k = 0; k < 5; k++) {
                double x = m.x - 40 + k * 18, y = 60 + k * 30;
                g.beginPath();
                g.moveTo(x - 40, y - 60);
                g.lineTo(x, y + (452 - m.h / 2 - y) * .6);
                g.stroke();
            }
        }
        for (Part p : parts) {
            g.globalAlpha = Math.min(1, p.l * 1.5);
            g.fillStyle(p.c);
            double qx = Math.round(p.x), qy = Math.round(p.y);
            if (p.star != 0) {
                g.fillRect(qx - p.s, qy - 1, p.s * 2 + 1, 2);
                g.fillRect(qx - 1, qy - p.s, 2, p.s * 2 + 1);
            } else g.fillRect(qx, qy, p.s, p.s);
        }
        g.globalAlpha = 1;
        for (Pop p : pops) {
            g.globalAlpha = Math.min(1, p.l * 2);
            txt(p.t, p.x, p.y, 20, p.c, "center");
            g.globalAlpha = 1;
        }
        weather(t, Data.LC[gl].w);
        if (freezeT > 0) {
            g.fillStyle("rgba(120,190,255,.12)");
            g.fillRect(-30, -30, W + 60, H + 60);
        }
    }

    // ---------------------------------------------------------------- cutscene
    static double ez(double k) { return k < .5 ? 2 * k * k : 1 - Math.pow(-2 * k + 2, 2) / 2; }

    /** x, y, alpha, moving flag */
    static double[] spot(double[] a, double st) {
        if (a == null) return null;
        if (a.length < 5) return new double[]{a[0], a[1], a.length > 2 ? a[2] : 1, 0};
        double k = ez(Math.min(1, st / a[6]));
        return new double[]{a[0] + (a[3] - a[0]) * k, a[1] + (a[4] - a[1]) * k, a[2] + (a[5] - a[2]) * k, k < 1 ? 1 : 0};
    }

    static void actor(BufferedImage im, double[] p, double fy) {
        g.globalAlpha = Math.max(0, Math.min(1, p[2]));
        g.drawImage(im, Math.round(p[0] - im.getWidth() / 2.0), Math.round(fy - im.getHeight()));
        g.globalAlpha = 1;
    }

    static void drawCut(double t) {
        Shot sh = cut.s[cut.i];
        double st = cut.t;
        List<String> F = Arrays.asList(sh.fx.split(","));
        double eclK = 0;
        g.save();
        if (F.contains("shake") && SV.optShake != 0) g.translate((Math.random() - .5) * 8, (Math.random() - .5) * 8);
        g.translate(0, -46);
        if (F.contains("zoom")) {
            double z = 1 + Math.min(.1, st * .018);
            g.translate(480, 300);
            g.scale(z, z);
            g.translate(-480, -300);
        }
        drawBackdrop(sh.g, t, false);
        if (F.contains("eclipse") || F.contains("eclipse2")) {
            double k = F.contains("eclipse2") ? 1 : Math.min(1, st / 3.2);
            Sc sc = Data.SC[sh.g];
            double sx = sc.sunN[0] * 4, sy = sc.sunN[1] * 4, r = sc.sunN[2] * 4;
            eclK = k;
            g.fillStyle("#050308");
            g.beginPath();
            g.arc(sx + (1 - k) * 190, sy, r + 6, 0, 6.283);
            g.fill();
            if (k > .95) {
                g.strokeStyle("rgba(255,230,150,.8)");
                g.lineWidth = 5;
                g.beginPath();
                g.arc(sx, sy, r + 8, 0, 6.283);
                g.stroke();
            }
        }
        if (F.contains("toy")) {
            g.save();
            g.globalAlpha = Math.min(1, st / .8);
            g.strokeStyle("#5a3a1a");
            g.lineWidth = 4;
            g.beginPath(); g.moveTo(500, 170); g.lineTo(620, 170); g.stroke();
            g.beginPath(); g.moveTo(560, 170); g.lineTo(560, 230); g.stroke();
            g.fillStyle("#8a5a2a"); g.fillRect(548, 230, 24, 30);
            g.fillStyle("#ffd86b"); g.fillRect(554, 238, 12, 16);
            g.fillStyle(rgba(255, 216, 107, .25 + .15 * Math.sin(t * 4)));
            g.beginPath(); g.arc(560, 246, 32, 0, 6.283); g.fill();
            g.restore();
        }
        if (F.contains("mural") || F.contains("mural2")) {
            g.save();
            g.globalAlpha = F.contains("mural2") ? 1 : Math.min(1, st / 1.2);
            g.fillStyle("#3d3d4c"); g.fillRect(540, 130, 320, 230);
            g.strokeStyle("#8a8aa0"); g.lineWidth = 4; g.strokeRect(540, 130, 320, 230);
            g.fillStyle(rgba(255, 200, 90, .18 + .1 * Math.sin(t * 3))); g.fillRect(560, 150, 280, 190);
            BufferedImage nu = IM.get("Nuno");
            Canvas2D kd = kid();
            g.drawImage(nu, 600, 340 - nu.getHeight() * .8, nu.getWidth() * .8, nu.getHeight() * .8);
            g.drawImage(kd, 745, 340 - kd.height * .9, kd.width * .9, kd.height * .9);
            g.fillStyle("#ffd86b"); g.fillRect(704, 262, 12, 16);
            g.fillStyle("rgba(255,216,107,.4)");
            g.beginPath(); g.arc(710, 270, 24, 0, 6.283); g.fill();
            g.restore();
        }
        if (F.contains("tracks") || F.contains("tracks2")) {
            int n = F.contains("tracks2") ? 99 : (int) Math.floor(st * 7);
            g.fillStyle("rgba(90,55,25,.85)");
            for (int i = 0; i < Math.min(n, 22); i++) {
                double x = 40 + i * 38;
                g.beginPath(); g.ellipse(x, 438 + (i % 2) * 6, 10, 5, 0, 0, 6.283); g.fill();
                g.beginPath(); g.ellipse(x + 16, 446 - (i % 2) * 5, 5, 3, 0, 0, 6.283); g.fill();
            }
        }
        if (F.contains("gate") || F.contains("gate2")) {
            double k = F.contains("gate2") ? 1 : ez(Math.min(1, st / 2.2)), w = 160 * (1 - k) + 4;
            g.fillStyle(rgba(255, 90, 40, .15 + .35 * k)); g.fillRect(640, 120, 320, 340);
            g.fillStyle("#1a0a0e"); g.fillRect(640, 120, w, 340); g.fillRect(960 - w, 120, w, 340);
            g.fillStyle("#4a3a3a");
            for (int i = 0; i < 8; i++) {
                g.fillRect(644, 140 + i * 40, Math.max(0, w - 8), 4);
                g.fillRect(964 - w, 140 + i * 40, Math.max(0, w - 8), 4);
            }
        }
        double kA = F.contains("kubo") ? Math.min(1, st / 1.8) : (sh.k ? 1 : 0);
        if (kA > 0) {
            g.save();
            g.globalAlpha = kA;
            g.drawImage(kubo, 0, 458 - kubo.height);
            double fl = .8 + .2 * Math.sin(t * 9);
            double[][] gl2 = {{70, .05}, {48, .07}, {28, .1}};
            for (double[] a : gl2) {
                g.fillStyle(rgba(255, 176, 70, a[1] * fl));
                g.beginPath(); g.arc(99, 334, a[0], 0, 6.283); g.fill();
            }
            g.restore();
            if (F.contains("kubo") && kA < 1) for (int i = 0; i < 18; i++) {
                g.fillStyle("rgba(255,216,107,.8)");
                g.fillRect(30 + i * 11, 420 - ((t * 70 + i * 37) % 250), 4, 4);
            }
        }
        double[] sm = spot(sh.m, st), sn = spot(sh.n, st), sc2 = spot(sh.c, st);
        double[] sp2 = sh.h != null ? spot(sh.h.length < 3 ? new double[]{sh.h[0], sh.h[1], 1} : sh.h, st) : null;
        if (sm != null) actor(IM.get("Maligno"), sm, sm[1] + Math.sin(t * 2) * 2);
        if (sn != null) {
            BufferedImage nu = IM.get("Nuno");
            actor(nu, sn, sn[1]);
            if (F.contains("cage")) {
                double w = nu.getWidth() + 30, h = nu.getHeight() + 30, x = sn[0] - w / 2, yy = sn[1] - h + 10;
                g.globalAlpha = Math.max(0, Math.min(1, sn[2]));
                g.fillStyle("rgba(10,8,18,.55)"); g.fillRect(x, yy, w, h);
                g.strokeStyle("#8a7aa8"); g.lineWidth = 3; g.strokeRect(x, yy, w, h);
                for (int i = 1; i < 4; i++) { g.beginPath(); g.moveTo(x + i * w / 4, yy); g.lineTo(x + i * w / 4, yy + h); g.stroke(); }
                for (int i = 0; i < 20; i++) {
                    g.fillStyle("rgba(8,6,14,.7)");
                    g.fillRect(x + Math.sin(i * 12 + t * 3) * 50 + w / 2, yy + h - ((t * 60 + i * 30) % (h + 60)), 8, 8);
                }
                g.globalAlpha = 1;
            }
            if (F.contains("carry")) {
                g.strokeStyle("#0a0612");
                g.lineWidth = 3;
                g.globalAlpha = Math.max(0, Math.min(1, sn[2]));
                for (int i = 0; i < 6; i++) {
                    double bx = sn[0] + (i - 2.5) * 46, by = sn[1] - nu.getHeight() - 34 + Math.sin(t * 7 + i) * 8;
                    g.beginPath(); g.moveTo(bx - 12, by); g.lineTo(bx, by + 6); g.lineTo(bx + 12, by); g.stroke();
                }
                g.globalAlpha = 1;
            }
        }
        if (sc2 != null) {
            Canvas2D kd = kid();
            g.globalAlpha = Math.max(0, Math.min(1, sc2[2]));
            g.drawImage(kd, Math.round(sc2[0] - kd.width / 2.0), Math.round(sc2[1] - kd.height));
            g.globalAlpha = 1;
            if (F.contains("lit") || F.contains("out")) {
                double lv = F.contains("out") ? Math.max(0, 1 - st / 1.6) : 1;
                g.fillStyle(rgba(255, 200, 90, .35 * lv));
                g.beginPath(); g.arc(sc2[0] + 34, sc2[1] - 38, 34, 0, 6.283); g.fill();
                g.fillStyle(lv > .05 ? "#ffd86b" : "#4a3a2a");
                g.fillRect(sc2[0] + 28, sc2[1] - 46, 12, 16);
            }
        }
        if (sp2 != null) {
            BufferedImage hi = hs(SV.heroCls);
            double bob = sp2[3] != 0 ? Math.abs(Math.sin(t * 10)) * 5 : Math.sin(t * 2) * 2;
            g.drawImage(hi, Math.round(sp2[0] - hi.getWidth() / 2.0), Math.round(sp2[1] - hi.getHeight() - bob));
        }
        weather(t, Data.LC[sh.g].w);
        if (F.contains("night") || F.contains("dark")) {
            g.fillStyle(rgba(4, 4, 12, F.contains("dark") ? .55 : .4));
            g.fillRect(-20, -20, W + 40, H + 40);
        }
        if (F.contains("dawn")) {
            g.fillStyle(rgba(255, 200, 90, Math.min(.3, st * .1)));
            g.fillRect(-20, -20, W + 40, H + 40);
        }
        if (F.contains("flash") && st < .5) {
            g.fillStyle(rgba(255, 255, 255, .8 - st * 1.6));
            g.fillRect(-20, -20, W + 40, H + 40);
        }
        if (eclK > 0) {
            g.fillStyle(rgba(0, 0, 0, .5 * eclK));
            g.fillRect(-20, -20, W + 40, H + 40);
        }
        if (F.contains("memory")) {
            g.fillStyle("rgba(120,80,30,.32)");
            g.fillRect(-20, -20, W + 40, H + 40);
            g.fillStyle(Canvas2D.radial(480, 300, 160, 520, rgba(0, 0, 0, 0), rgba(0, 0, 0, .7)));
            g.fillRect(-20, -20, W + 40, H + 40);
            if (F.contains("out")) {
                g.fillStyle(rgba(0, 0, 10, Math.min(.6, st * .3)));
                g.fillRect(-20, -20, W + 40, H + 40);
            }
        }
        g.restore();
        g.fillStyle("#000");
        g.fillRect(0, 0, W, 36);
        g.fillRect(0, H - 130, W, 130);
        if (sh.ti != null) {
            double a = Math.max(0, Math.min(1, Math.min(st / .5, (sh.auto - st) / .5)));
            g.fillStyle(rgba(5, 4, 14, .85 * a));
            g.fillRect(0, 0, W, H);
            g.globalAlpha = a;
            ft(sh.ti[0], 480, 232, 22, FO, "#ffd86b", "center", "o", null);
            ft(sh.ti[1], 480, 292, 44, FO, "#fff", "center", "o", null);
            g.fillStyle("#ffd86b");
            g.fillRect(300, 312, 360, 4);
            g.globalAlpha = 1;
            return;
        }
        String who = sh.who, L = tr(sh.text);
        String nm = who.equals("H") ? (SV.name.isEmpty() ? "Traveler" : SV.name).toUpperCase() : Data.SPK.get(who);
        g.drawImage(parch(880, 104), 40, 420);
        if (nm != null && !nm.isEmpty()) carve(nm, 64, 450, 16, false, "left", who.equals("E") ? "#e06a6a" : "#ffd86b");
        font("bold", 20, FB);
        int rem = (int) Math.floor(cut.ty * 40);
        List<String> lines = wrap(L, 830);
        for (int i = 0; i < lines.size(); i++) {
            String l = lines.get(i);
            txt(l.substring(0, Math.max(0, Math.min(l.length(), rem))), 64, (nm != null && !nm.isEmpty() ? 478 : 462) + i * 26, 20, who.equals("X") ? "#c9bfa0" : "#f2ecd8");
            rem -= l.length() + 1;
        }
        if (cut.ty * 40 >= L.length() && (int) Math.floor(t * 2) % 2 != 0) txt("ENTER or tap", 900, 510, 14, "#b9b2a0", "right");
        Rc sk = new Rc(840, 44, 100, 34);
        panel(sk, "SKIP", 16, true, false);
    }

    // ---------------------------------------------------------------- ui screens
    static int fit(String s, double mw, int z, int fam, String w) {
        g.font = Fonts.get(w == null ? "bold" : w, z, fam);
        while (g.measureText(s) > mw && z > 9) {
            z--;
            g.font = Fonts.get(w == null ? "bold" : w, z, fam);
        }
        return z;
    }

    static void ft(String s, double x, double y, double z, int fam, String col, String al, String sh, String w) {
        g.font = Fonts.get(w == null ? "bold" : w, z, fam);
        g.textAlign = al == null ? "center" : al;
        if ("o".equals(sh)) {
            g.lineWidth = Math.max(3, z / 5);
            g.strokeStyle("#000");
            g.lineJoin = "round";
            g.strokeText(s, x, y);
        } else if (sh != null) {
            g.fillStyle(sh);
            g.fillText(s, x + 2, y + 2);
        }
        g.fillStyle(col);
        g.fillText(s, x, y);
    }

    static void ft(String s, double x, double y, double z, int fam, String col) { ft(s, x, y, z, fam, col, null, null, null); }

    static void ft(String s, double x, double y, double z, int fam, String col, String al) { ft(s, x, y, z, fam, col, al, null, null); }

    static void ft(String s, double x, double y, double z, int fam, String col, String al, String sh) { ft(s, x, y, z, fam, col, al, sh, null); }

    static void hl(Rc b) {
        hot = true;
        g.save();
        g.shadowColor("#ffe000");
        g.shadowBlur = 24;
        g.strokeStyle("rgba(255,226,40,.95)");
        g.lineWidth = 4;
        g.strokeRect(b.x, b.y, b.w, b.h);
        g.restore();
        g.fillStyle("rgba(255,236,80,.2)");
        g.fillRect(b.x, b.y, b.w, b.h);
    }

    static void pbox(Rc b, boolean live) {
        double x = b.x, y = b.y, w = b.w, h = b.h;
        g.fillStyle("#0a0a0a");
        g.fillRect(x + 6, y, w - 12, h); g.fillRect(x, y + 6, w, h - 12); g.fillRect(x + 3, y + 3, w - 6, h - 6);
        g.fillStyle("#fff");
        g.fillRect(x + 9, y + 4, w - 18, h - 8); g.fillRect(x + 4, y + 9, w - 8, h - 18); g.fillRect(x + 6, y + 6, w - 12, h - 12);
        g.fillStyle("#b4b4b4");
        g.fillRect(x + w - 10, y + 10, 6, h - 20); g.fillRect(x + 10, y + h - 10, w - 20, 6);
        if (live && over(b)) hl(new Rc(x + 2, y + 2, w - 4, h - 4));
    }

    static void pbox(Rc b) { pbox(b, false); }

    static void chev(double x, double y, double w, double h, boolean on) {
        g.fillStyle(on ? "#ffd23a" : "#e8d4a0");
        g.strokeStyle(on ? "#2a1408" : "#a08c60");
        g.lineWidth = 3;
        g.beginPath();
        g.moveTo(x, y);
        g.lineTo(x + w - 8, y);
        g.lineTo(x + w, y + h / 2);
        g.lineTo(x + w - 8, y + h);
        g.lineTo(x, y + h);
        g.lineTo(x + 8, y + h / 2);
        g.closePath();
        g.fill();
        g.stroke();
        if (on) { g.fillStyle("#fff6c0"); g.fillRect(x + 12, y + 5, w - 26, 3); }
    }

    static void uiMenu(double t) {
        g.drawImage(IM.get("menu"), 0, 0);
        ft("BATHALA", 480, 115, 23, FP, "#fff", "center", "o", "normal");
        ft("TOWER", 480, 142, 23, FP, "#fff", "center", "o", "normal");
        String[] names = {"Play", "Option", "Credits"};
        for (int i = 0; i < 3; i++) {
            Rc b = MB[i];
            boolean h = over(b);
            if (h) hl(new Rc(b.x + 4, b.y + 4, b.w - 8, b.h - 8));
            ft(names[i], b.x + b.w / 2, b.y + b.h / 2 + 13, 34, FB, h ? "#8a4a00" : "#0a0a0a", "center", null, "normal");
            double w = g.measureText(names[i]);
            g.fillStyle(h ? "#8a4a00" : "#0a0a0a");
            g.fillRect(b.x + b.w / 2 - w / 2, b.y + b.h / 2 + 18, w, 3);
        }
        ft("Updates:", 716, 220, fit("Updates:", 100, 17, FB, "normal"), FB, "#0a0a0a", "center", null, "normal");
        {
            int zz = Integer.MAX_VALUE;
            for (String l : Data.UPD) zz = Math.min(zz, fit(l, 102, 12, FB, "normal"));
            for (int i = 0; i < Data.UPD.length; i++) ft(Data.UPD[i], 664, 244 + i * 19, zz, FB, "#3a1f10", "left", null, "normal");
        }
        if (over(GEAR)) hl(GEAR);
        if (over(BOOKB)) hl(BOOKB);
    }

    static void uiSet(double t) {
        g.drawImage(IM.get("set"), 0, 0);
        ft("Settings", 476, 132, 46, FB, "#0a0a0a", "center", null, "normal");
        String[] nm = {"Master", "Music", "Effects"};
        double[] vol = {Audio.volM, Audio.volMu, Audio.volSf};
        for (int i = 0; i < 3; i++) {
            double[] b = BARS[i];
            long on = Math.round(vol[i] * 6);
            ft(nm[i], 321, b[1] + b[3] / 2 + 9, fit(nm[i], 104, 26, FB, "normal"), FB, "#0a0a0a", "left", null, "normal");
            for (int j = 0; j < 6; j++) chev(BX + j * 30.4, b[1] + 1, 36, b[3] - 2, j < on);
        }
        String[] tn = {"Screenshake", "Weather"};
        int[] tv = {SV.optShake, SV.optWeather};
        for (int i = 0; i < 2; i++) {
            Rc b = TG[i];
            if (over(b)) hl(b);
            ft(tn[i] + ": " + (tv[i] != 0 ? "On" : "Off"), 474, 328 + i * 38, 26, FB, over(b) ? "#8a4a00" : "#0a0a0a", "center", null, "normal");
        }
        if (msgT > 0) ft(msg, 480, 420, 16, FB, "#0a0a0a", "center", null, "normal");
        if (over(BKB)) hl(BKB);
    }

    static final double[][] HM = {{467, 452}, {475, 452}, {475, 452}, {475, 452}};

    static void uiHeroes(double t) {
        g.drawImage(IM.get("hero"), 0, 0);
        int h = SV.heroCls;
        Data.Hero H0 = Data.HERO[h];
        BufferedImage im = hs(h);
        double[] M = HM[h];
        g.drawImage(im, Math.round(M[0] - im.getWidth() / 2.0), Math.round(M[1] - im.getHeight() + Math.sin(t * 2) * 2));
        int z = 76;
        font("bold", z, FO);
        while (g.measureText(H0.n) > 330 && z > 20) {
            z--;
            font("bold", z, FO);
        }
        ft(H0.n, 473, 73 + z * .35, z, FO, "#0a0a0a", "center", "rgba(0,0,0,.22)");
        {
            int zz = Integer.MAX_VALUE;
            for (String l : H0.t) zz = Math.min(zz, fit(l, 380, 15, FB, "normal"));
            for (int i = 0; i < H0.t.length; i++) ft(H0.t[i], 473, 199 + i * 22, zz, FB, "#0a0a1a", "center", null, "normal");
        }
        ft("PILIIN", 480, 507, 31, FO, "#0a0a0a", "center", "rgba(255,255,255,.4)");
        ft("SKILL (Q): " + H0.ab, 100, 497, 13, FB, "#fff", "left", "o", "normal");
        ft(H0.en, 100, 515, 12, FB, "#fff", "left", "o", "normal");
        for (Rc b : new Rc[]{AL, AR, PB, BKB}) if (over(b)) hl(b);
    }

    static void uiCred(double t) {
        g.drawImage(IM.get("cred"), 0, 0);
        ft("CREATORS OF", 464, 94, 42, FO, "#0a0a0a", "center", "rgba(0,0,0,.2)");
        ft("THE GAME", 465, 154, 42, FO, "#0a0a0a", "center", "rgba(0,0,0,.2)");
        String[] names = {"Laurence Payac", "Kiah Evangelista", "Mcdaniel Medina", "Rich Tolentino"};
        double[] ys = {281, 324, 368, 411};
        for (int i = 0; i < 4; i++) ft(names[i], 90, ys[i], fit(names[i], 300, 30, FB, "normal"), FB, "#0a0a0a", "left", null, "normal");
        ft("Game Info", 681, 271, 20, FB, "#0a0a0a", "center", null, "normal");
        for (int i = 0; i < Data.INFO.length; i++) {
            String l = Data.INFO[i];
            ft(l, 512, 300 + i * 18, fit(l.isEmpty() ? " " : l, 330, 13, FB, "normal"), FB, "#222", "left", null, "normal");
        }
        if (over(BKB)) hl(BKB);
    }

    static void uiMap(double t) {
        g.drawImage(IM.get("map"), 0, 0);
        String[] ls = {"PLAY", "SHOP", "HOW TO PLAY?"};
        int[] zs = {72, 72, 31};
        for (int i = 0; i < 3; i++) {
            Rc b = MP[i];
            boolean h = over(b);
            if (h) hl(new Rc(b.x + 3, b.y + 3, b.w - 6, b.h - 6));
            int zz = fit(ls[i], b.w - 34, zs[i], FO, null);
            ft(ls[i], b.x + b.w / 2, b.y + b.h / 2 + zz * .33, zz, FO, h ? "#b07000" : "#0a0a0a", "center", "rgba(0,0,0,.18)");
        }
        for (int i = 0; i < NODES.length; i++) {
            double[] p = NODES[i];
            boolean un = i < SV.prog, done = i < SV.prog - 1, hv = un && Math.hypot(mx - p[0], my - p[1]) < 18;
            if (hv) hot = true;
            if (!un) {
                g.fillStyle("#3a3a44");
                g.beginPath(); g.arc(p[0], p[1], 14, 0, 6.283); g.fill();
                g.fillStyle("#9a9aa8");
                g.fillRect(p[0] - 5, p[1] - 1, 10, 8);
                g.strokeStyle("#9a9aa8");
                g.lineWidth = 2;
                g.beginPath(); g.arc(p[0], p[1] - 2, 4, 3.14, 6.28); g.stroke();
            } else if (done) {
                g.fillStyle("#4ac86a");
                g.beginPath(); g.arc(p[0], p[1], 14, 0, 6.283); g.fill();
                g.strokeStyle("#fff");
                g.lineWidth = 3;
                g.beginPath(); g.moveTo(p[0] - 6, p[1]); g.lineTo(p[0] - 1, p[1] + 5); g.lineTo(p[0] + 7, p[1] - 5); g.stroke();
            }
            if (i == mapSel || hv) {
                g.save();
                g.shadowColor("#ffe000");
                g.shadowBlur = 20;
                g.strokeStyle("#ffd400");
                g.lineWidth = 4;
                g.beginPath();
                g.arc(p[0], p[1], i == mapSel ? 18 + Math.sin(t * 5) * 2 : 17, 0, 6.283);
                g.stroke();
                g.restore();
            }
        }
        ft("LEVEL " + (mapSel + 1) + ": " + Data.LVN[mapSel], 650, 498, 18, FB, "#fff", "center", "o");
        ft("Boss: " + Data.BOSSL6[mapSel] + "    Coins: " + SV.coins, 650, 522, 14, FB, "#fff", "center", "o");
        pbox(ENB, true);
        ft("ENDLESS", ENB.x + ENB.w / 2, ENB.y + 31, 22, FO, "#0a0a0a", "center");
        if (SV.cs.contains("c" + mapSel)) {
            pbox(RPB, true);
            ft("REPLAY", RPB.x + RPB.w / 2, RPB.y + 31, 20, FO, "#0a0a0a", "center");
        }
        if (over(BKB)) hl(BKB);
    }

    static void uiShop(double t) {
        g.drawImage(IM.get("plain"), 0, 0);
        ft("SHOP", 480, 72, 44, FO, "#0a0a0a", "center", "rgba(0,0,0,.2)");
        pbox(new Rc(700, 24, 230, 46));
        ft("COINS " + SV.coins, 815, 55, 20, FB, "#0a0a0a", "center", null, "normal");
        for (int i = 0; i < Data.ITEMS.length; i++) {
            Data.Item it = Data.ITEMS[i];
            Rc b = shopc(i);
            boolean ow = SV.owned.contains(it.id), eq = SV.eq.contains(it.id);
            pbox(b, true);
            ft(it.n, b.x + b.w / 2, b.y + 34, 18, FB, "#0a0a0a", "center", null, "normal");
            font("bold", 13, FB);
            List<String> ls = wrap(it.d, b.w - 36);
            for (int j = 0; j < ls.size(); j++) ft(ls.get(j), b.x + b.w / 2, b.y + 62 + j * 17, 13, FB, "#333", "center", null, "normal");
            ft(eq ? "EQUIPPED" : ow ? "EQUIP" : "BUY  " + it.c, b.x + b.w / 2, b.y + b.h - 22, 20, FB, eq ? "#1a8a3a" : "#8a4a00", "center", null, "normal");
        }
        pbox(new Rc(330, 462, 300, 48));
        ft("EQUIPPED " + SV.eq.size() + "/3", 480, 494, 20, FB, "#0a0a0a", "center", null, "normal");
        if (msgT > 0) ft(msg, 480, 100, 16, FB, "#0a0a0a", "center", null, "normal");
        if (over(BKB)) hl(BKB);
    }

    static void uiHow(double t) {
        g.drawImage(IM.get("plain"), 0, 0);
        ft("HOW TO PLAY", 480, 72, 40, FO, "#0a0a0a", "center", "rgba(0,0,0,.2)");
        pbox(new Rc(70, 100, 820, 340));
        for (int i = 0; i < Data.HOW.length; i++) ft(Data.HOW[i], 100, 142 + i * 30, 17, FB, "#0a0a0a", "left", null, "normal");
        if (over(BKB)) hl(BKB);
    }

    static void uiBook(double t) {
        g.drawImage(IM.get("plain"), 0, 0);
        ft("CREATURE BOOK", 480, 60, 34, FO, "#0a0a0a", "center", "rgba(0,0,0,.2)");
        for (int i = 0; i < Data.CRN.length; i++) {
            String n = Data.CRN[i];
            Rc b = bcard(i);
            int[] e = bk(n);
            boolean sel = selBook == i;
            pbox(b, true);
            if (sel) {
                g.strokeStyle("#1a6aff");
                g.lineWidth = 3;
                g.strokeRect(b.x + 7, b.y + 7, b.w - 14, b.h - 14);
            }
            BufferedImage im = IM.get(n);
            double s = Math.min(54.0 / im.getHeight(), 96.0 / im.getWidth());
            g.save();
            if (e[0] == 0) g.filter = "brightness(0) opacity(.6)";
            g.drawImage(im, Math.round(b.x + b.w / 2 - im.getWidth() * s / 2), Math.round(b.y + 10), Math.round(im.getWidth() * s), Math.round(im.getHeight() * s));
            g.restore();
            ft(e[0] != 0 ? n : "???", b.x + b.w / 2, b.y + b.h - 14, 12, FB, "#0a0a0a", "center", null, "normal");
        }
        Rc d = new Rc(610, 84, 330, 394);
        String n = Data.CRN[selBook];
        int[] e = bk(n);
        Data.Cr c = Data.CR.get(n);
        pbox(d);
        if (e[0] != 0) {
            BufferedImage im = IM.get(n);
            double s = Math.min(110.0 / im.getHeight(), 200.0 / im.getWidth());
            g.drawImage(im, Math.round(d.x + d.w / 2 - im.getWidth() * s / 2), Math.round(d.y + 16), Math.round(im.getWidth() * s), Math.round(im.getHeight() * s));
            ft(n.toUpperCase(), d.x + d.w / 2, d.y + 158, 22, FO, "#0a0a0a", "center");
            font("bold", 13, FB);
            double yy = d.y + 184;
            for (String l : wrap(c.l, 290)) { ft(l, d.x + 22, yy, 13, FB, "#222", "left", null, "normal"); yy += 17; }
            yy += 8;
            ft("Seen: " + e[0] + "   Defeated: " + e[1], d.x + 22, yy, 13, FB, "#0a0a0a", "left", null, "normal");
            yy += 24;
            ft("DROP: " + c.d, d.x + 22, yy, 15, FB, "#1a5aa0", "left", null, "normal");
            yy += 20;
            ft("Chance: " + c.p + "%   Got: " + e[2], d.x + 22, yy, 13, FB, "#0a0a0a", "left", null, "normal");
            yy += 20;
            font("bold", 13, FB);
            for (String l : wrap(c.x, 290)) { ft(l, d.x + 22, yy, 13, FB, "#222", "left", null, "normal"); yy += 17; }
        } else {
            ft("UNKNOWN CREATURE", d.x + d.w / 2, d.y + 120, 20, FO, "#0a0a0a", "center");
            font("bold", 13, FB);
            List<String> ls = wrap("Meet this creature in battle to learn its story and its drop.", 280);
            for (int i = 0; i < ls.size(); i++) ft(ls.get(i), d.x + d.w / 2, d.y + 160 + i * 18, 13, FB, "#222", "center", null, "normal");
        }
        if (over(BKB)) hl(BKB);
    }

    static void uiName(double t) {
        g.drawImage(IM.get("plain"), 0, 0);
        pbox(new Rc(230, 110, 500, 300));
        ft("What should Nuno Apo call you?", 480, 170, 22, FB, "#0a0a0a", "center", null, "normal");
        pbox(new Rc(290, 200, 380, 64));
        ft(nameInput.toString() + ((int) Math.floor(t * 2) % 2 != 0 ? "_" : " "), 480, 243, 28, FB, "#0a0a0a", "center", null, "normal");
        ft("Type a name, then press ENTER.", 480, 300, 14, FB, "#444", "center", null, "normal");
        pbox(new Rc(400, 332, 160, 50), true);
        ft("OK", 480, 367, 24, FO, "#0a0a0a", "center");
    }

    static void ui() {
        double t = now();
        hot = false;
        switch (state) {
            case "menu": uiMenu(t); break;
            case "set": uiSet(t); break;
            case "heroes": uiHeroes(t); break;
            case "cred": uiCred(t); break;
            case "map": uiMap(t); break;
            case "shop": uiShop(t); break;
            case "howto": uiHow(t); break;
            case "book": uiBook(t); break;
            case "name": uiName(t); break;
            default: break;
        }
        cursorHand = hot;
    }

    static void drawStars() {
        for (int i = 0; i < maxS; i++) star(12 + i * 34, 14, 3, i < stars);
        if (eaten != 0) {
            g.fillStyle("rgba(211,74,74,.95)");
            g.fillRect(12 + stars * 34 + 12, 26, 6, 6);
            txt("STAR EATEN " + eatN + "/3", 12, 56, 11, "#e06a6a");
        }
    }

    // ---------------------------------------------------------------- main draw
    static void draw() {
        double t = now();
        g.clearRect(0, 0, W, H);
        if (isUi()) { ui(); drawTrans(t); return; }
        if (state.equals("cut") && cut != null) { drawCut(t); drawTrans(t); return; }
        g.save();
        if (shake > 0 && SV.optShake != 0) g.translate((Math.random() - .5) * 10 * Math.min(1, shake * 3), 0);
        g.translate(cam.fx, cam.fy);
        g.scale(cam.z, cam.z);
        g.translate(-cam.fx, -cam.fy);
        scene(t, true);
        g.restore();
        if (skyT > 0) {
            g.fillStyle(rgba(220, 230, 255, Math.min(.35, skyT)));
            g.fillRect(0, 0, W, H);
        }
        if (flashT > 0) {
            g.fillStyle(rgba(255, 255, 255, Math.min(.6, flashT * 2.4)));
            g.fillRect(0, 0, W, H);
        }
        drawStars();
        otx(mode.equals("story") ? "WAVE " + wv + "/3" : "WAVE " + wv, 12, 70, 16, "#fff");
        if (mode.equals("story")) otx(Data.LVN[gl], 12, 90, 12, "#e8e2d0");
        Rc ab = new Rc(12, 100, 52, 52);
        int c = SV.heroCls;
        g.drawImage(parch(52, 52), ab.x, ab.y);
        carve("Q", ab.x + 26, ab.y + 24, 22, abCD <= 0);
        txt(Data.HERO[c].k, ab.x + 26, ab.y + 44, 10, "#e3d3a5", "center");
        if (abCD > 0) {
            g.fillStyle("rgba(0,0,0,.6)");
            g.fillRect(ab.x, ab.y, ab.w, ab.h * abCD / Data.HERO[c].cd);
            carve(String.valueOf((int) Math.ceil(abCD)), ab.x + 26, ab.y + 34, 16, false);
        }
        if (thunder > 0) otx("THUNDER x" + thunder + " (SPACE)", 12, 172, 13, "#fff6a8");
        otx("SCORE " + score, 948, 24, 18, "#ffd86b", "right");
        otx("BEST " + Math.max(best, score), 948, 46, 14, "#e8e2d0", "right");
        if (streak > 1) otx("STREAK x" + streak, 948, 68, 14, "#8fe3ff", "right");
        otx("COINS " + SV.coins, 948, 90, 14, "#ffd86b", "right");
        Mon f = front();
        if (state.equals("play") && ban <= 0 && f != null && f.q != null) {
            g.drawImage(parch(630, 96), 165, 10);
            g.strokeStyle(f.boss ? "#d34a4a" : "#c9a24a");
            g.lineWidth = 2;
            g.strokeRect(170, 15, 620, 86);
            int qz = 22;
            font("bold", 22, FB);
            List<String> ql = wrap(f.q.t, 590);
            while (ql.size() > 2 && qz > 14) {
                qz--;
                font("bold", qz, FB);
                ql = wrap(f.q.t, 590);
            }
            for (int i = 0; i < ql.size(); i++) txt(ql.get(i), 480, 40 + i * (qz + 6), qz, "#f2ecd8", "center");
            g.fillStyle("#150f0a");
            g.fillRect(180, 90, 600, 8);
            g.fillStyle(f.tm < 3 ? "#d34a4a" : "#c9a24a");
            g.fillRect(180, 90, 600 * Math.max(0, f.tm / f.tmax), 8);
            for (int i = 0; i < f.q.o.length; i++) {
                String o = f.q.o[i];
                Rc b = new Rc(12 + i * 236, 468, 224, 60);
                boolean d = f.q.dis.contains(i);
                boolean mk = f.q.maskT > 0 && f.q.mask != null && (f.q.mask[0] == i || f.q.mask[1] == i);
                g.globalAlpha = d ? .5 : 1;
                g.drawImage(parch(224, 60), b.x, b.y);
                g.globalAlpha = 1;
                int z = 20;
                font("bold", z, FB);
                while (g.measureText(o) > b.w - 44 && z > 11) {
                    z--;
                    font("bold", z, FB);
                }
                txt("ABCD".substring(i, i + 1), b.x + 10, b.y + 37, 22, d ? "#6a4a4a" : "#ffd86b");
                txt(mk ? "~ ~ ~ ~" : o, b.x + 34, b.y + 37, z, mk ? "#5aa8a8" : d ? "#6a4a4a" : "#f2ecd8");
                if (mk) {
                    g.fillStyle("rgba(40,110,120,.4)");
                    g.fillRect(b.x + 4, b.y + 4, b.w - 8, b.h - 8);
                }
                if (f.q.hint == i) {
                    g.strokeStyle("#ffd23a");
                    g.lineWidth = 4;
                    g.strokeRect(b.x + 2, b.y + 2, b.w - 4, b.h - 4);
                    carve(">", b.x + b.w - 14, b.y + 38, 22, true);
                }
                if (f.q.orb == i) {
                    g.fillStyle(rgba(190, 120, 255, .3 + .2 * Math.sin(t * 6)));
                    g.fillRect(b.x + 4, b.y + 4, b.w - 8, b.h - 8);
                    g.fillStyle("#c78bff");
                    g.beginPath();
                    g.arc(b.x + b.w - 18, b.y + 14, 7, 0, 6.283);
                    g.fill();
                }
            }
        }
        if (learn != null && state.equals("play")) {
            Q q = learn.q;
            g.drawImage(parch(630, 150), 165, 10);
            g.strokeStyle("#d34a4a");
            g.lineWidth = 2;
            g.strokeRect(170, 15, 620, 140);
            carve(learn.pick >= 0 ? "NOT QUITE. THE ANSWER IS" : "TIME UP. THE ANSWER IS", 480, 42, 16, false, "center", "#e8b0a0");
            carve(q.ans, 480, 78, 26, false, "center", "#9ae59a");
            font("bold", 15, FB);
            List<String> fl = wrap(q.f, 590);
            for (int i = 0; i < Math.min(2, fl.size()); i++) txt(fl.get(i), 480, 108 + i * 20, 15, "#f2ecd8", "center");
            g.fillStyle("#150f0a");
            g.fillRect(180, 144, 600, 6);
            g.fillStyle("#c9a24a");
            g.fillRect(180, 144, 600 * Math.max(0, learn.t / 2), 6);
            for (int i = 0; i < q.o.length; i++) {
                String o = q.o[i];
                Rc b = new Rc(12 + i * 236, 468, 224, 60);
                boolean ok = i == q.a, bad = i == learn.pick;
                g.drawImage(parch(224, 60), b.x, b.y);
                g.fillStyle(ok ? "rgba(60,160,80,.45)" : bad ? "rgba(190,50,50,.45)" : "rgba(0,0,0,.35)");
                g.fillRect(b.x + 4, b.y + 4, b.w - 8, b.h - 8);
                int z = 20;
                font("bold", z, FB);
                while (g.measureText(o) > b.w - 44 && z > 11) {
                    z--;
                    font("bold", z, FB);
                }
                txt("ABCD".substring(i, i + 1), b.x + 10, b.y + 37, 22, "#ffd86b");
                txt(o, b.x + 34, b.y + 37, z, "#f2ecd8");
            }
        }
        if (state.equals("play") && ban > 0) {
            g.fillStyle("rgba(5,6,14,.5)");
            g.fillRect(0, 200, W, 96);
            txt(bantxt, W / 2.0, 255, 44, bantxt.startsWith("BOSS") ? "#d34a4a" : "#ffd86b", "center");
            if (!bantxt2.isEmpty()) txt(bantxt2, W / 2.0, 284, 16, "#e3d3a5", "center");
        }
        if (state.equals("talk") && dlg != null) {
            String[] line = dlg.l.get(dlg.i);
            String who = line[0], L = tr(line[1]);
            boolean ev = who.equals("E");
            String nm = who.equals("N") ? "NUNO APO" : ev ? "MALIGNO" : who.equals("H") ? (SV.name.isEmpty() ? "Traveler" : SV.name).toUpperCase() : "";
            g.drawImage(parch(880, 170), 40, 350);
            BufferedImage im = who.equals("N") ? IM.get("Nuno") : ev ? IM.get("Maligno") : who.equals("H") ? hs(SV.heroCls) : null;
            if (im != null) {
                double qx = ev ? 880 - im.getWidth() : 70;
                g.drawImage(im, qx, 508 - im.getHeight());
            }
            if (!nm.isEmpty()) carve(nm, ev ? 70 : 220, 382, 15, false, "left", ev ? "#e06a6a" : "#ffd86b");
            font("bold", 20, FB);
            int rem = (int) Math.floor(dlg.c);
            List<String> ls = wrap(L, ev ? 640 : 620);
            for (int i = 0; i < ls.size(); i++) {
                String l = ls.get(i);
                txt(l.substring(0, Math.max(0, Math.min(l.length(), rem))), ev ? 70 : 220, 414 + i * 28, 20, "#f2ecd8");
                rem -= l.length() + 1;
            }
            if (dlg.c >= L.length() && (int) Math.floor(t * 2) % 2 != 0) txt("ENTER or tap", 900, 508, 14, "#b9b2a0", "right");
        }
        if (state.equals("perk")) {
            g.fillStyle("rgba(5,6,14,.78)");
            g.fillRect(0, 0, W, H);
            ltxt("WAVE CLEARED", W / 2.0, 100, 40, "center");
            ltxt("Choose one blessing. Press 1-3 or tap.", W / 2.0, 140, 18, "center");
            hot = false;
            for (int i = 0; i < choices.size(); i++) {
                Perk p = choices.get(i);
                Rc b = perkc(i);
                panel(b, "", 0, true, false);
                carve(String.valueOf(i + 1), b.x + 14, b.y + 34, 24, false, "left", "#8fe3ff");
                carve(p.n, b.x + b.w / 2, b.y + 70, 26, false);
                font("bold", 16, FB);
                List<String> ls = wrap(p.d, b.w - 40);
                for (int j = 0; j < ls.size(); j++) txt(ls.get(j), b.x + b.w / 2, b.y + 110 + j * 22, 16, "#d8c89a", "center");
            }
            cursorHand = hot;
        }
        if (state.equals("clear")) {
            g.fillStyle("rgba(5,6,14,.75)");
            g.fillRect(0, 0, W, H);
            ltxt("LEVEL CLEARED", W / 2.0, 230, 48, "center");
            ltxt("+" + lastReward + " coins   Total " + SV.coins, W / 2.0, 282, 22, "center");
            ltxt(gl == 5 && mode.equals("story") ? "The Maligno is defeated. ENTER for the map" : "ENTER or tap to return", W / 2.0, 332, 18, "center");
        }
        if (state.equals("pause") || state.equals("over")) {
            g.fillStyle("rgba(5,6,14,.75)");
            g.fillRect(0, 0, W, H);
            if (state.equals("pause")) {
                ltxt("PAUSED", W / 2.0, 240, 48, "center");
                ltxt("Press P or tap to resume", W / 2.0, 296, 20, "center");
            } else {
                ltxt("THE LAST STAR FADES", W / 2.0, 230, 44, "center");
                ltxt("Score " + score + "   Coins +" + runCoins + (mode.equals("endless") ? "   Waves " + (wv - 1) : ""), W / 2.0, 284, 20, "center");
                ltxt("ENTER to retry   ESC for the menu", W / 2.0, 330, 18, "center");
            }
        }
        if (blackT > 0 && state.equals("play")) {
            double a = Math.min(1, Math.min((2.6 - blackT) / .3, blackT / .4));
            g.fillStyle(rgba(0, 0, 0, a * .97));
            g.fillRect(0, 0, W, H);
            g.globalAlpha = a * .6;
            txt("THE SUN IS EATEN", W / 2.0, 280, 26, "#8a6a3a", "center");
            g.globalAlpha = 1;
            drawStars();
        }
        drawTrans(t);
    }
}
