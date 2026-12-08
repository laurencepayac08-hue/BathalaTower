package bathalatower;

import static bathalatower.Audio.noise;
import static bathalatower.Audio.snd;

import bathalatower.Data.Shot;
import java.awt.Color;
import java.awt.image.BufferedImage;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import javax.imageio.ImageIO;
import javax.swing.Timer;

/** Game state, rules and input. This is a direct port of the logic in the HTML game. */
final class Game {
    static final int W = 960, H = 540;
    static final Canvas2D g = new Canvas2D(W, H);
    static final Map<String, BufferedImage> IM = new HashMap<>();
    static final List<String> UIS = Arrays.asList("menu", "set", "heroes", "cred", "map", "shop", "howto", "book", "name");

    // ---------------------------------------------------------------- types
    static final class Rc {
        final double x, y, w, h;
        Rc(double x, double y, double w, double h) { this.x = x; this.y = y; this.w = w; this.h = h; }
    }

    static final class Q {
        String t, f, ans;
        String[] o;
        int a;
        List<Integer> dis = new ArrayList<>();
        int[] mask;
        double maskT;
        int hint = -1, orb = -1;
    }

    static final class Mon {
        String n;
        boolean boss, lock, dying, gone;
        double x, w, h, sp, tm, tmax, lunge, flash, fade, ph;
        int hp, mhp;
        Q q;
    }

    static final class Proj {
        String t;
        double x, y, tm, a;
        Mon m;
        boolean e, hit, d;
        int ph;
    }

    static final class Part {
        double x, y, vx, vy, l, s;
        Color c;
        int w, star;
    }

    static final class Pop {
        String t, c;
        double x, y, l;
    }

    static final class Dlg {
        List<String[]> l;
        int i;
        double c;
        Runnable cb;
    }

    static final class Cut {
        Shot[] s;
        int i;
        double t, ty;
        Runnable cb;
    }

    static final class Learn {
        Q q;
        int pick;
        double t;
    }

    static final class TBub {
        String t;
        double l;
    }

    static final class Trans {
        double p, d;
        Runnable fn;
    }

    static final class Cam {
        double z = 1, tz = 1, fx = 480, fy = 300, tx = 480, ty = 300;
    }

    static final class Perk {
        String n, d;
        BooleanSupplier ok;
        Runnable f;
        Perk(String n, String d, BooleanSupplier ok, Runnable f) { this.n = n; this.d = d; this.ok = ok; this.f = f; }
    }

    static final class P {
        String id, q, a, f;
        List<String> pool;
    }

    // ---------------------------------------------------------------- state
    static String state = "menu", mode = "story", bantxt = "", bantxt2 = "", msg = "", ret = "menu";
    static int gl = 0, wv = 1, stars = 3, maxS = 3, score = 0, streak = 0, thunder = 0, sight = 0, sageN = 0, dbl = 0, armor = 0,
            T3 = 3, T5 = 5, runCoins = 0, lastReward = 0, selBook = 0, mapSel = 0, dif = 0, eaten = 0, eatN = 0, best = 0, after = 0, extra = 0;
    static double sp = 0, ban = 0, shake = 0, flashT = 0, arrT = 0, abCD = 0, freezeT = 0, slow = 1, wslow = 1, gold = 1, coinMul = 1,
            tcool = 0, skyT = 0, skyX = 0, nextL = 5, mx = -1, my = -1, msgT = 0, castT = 0, hx = 100, lastL = 0, blackT = 0, blackCD = 6;
    static boolean shield = false, hot = false, cheated = false;
    static int drag = -1;
    static List<Mon> mons = new ArrayList<>();
    static List<Proj> proj = new ArrayList<>();
    static List<Pop> pops = new ArrayList<>();
    static List<Part> parts = new ArrayList<>();
    static List<String> queue = new ArrayList<>();
    static List<Perk> choices = new ArrayList<>();
    static Dlg dlg = null;
    static Cut cut = null;
    static TBub tbub = null;
    static Trans trans = null;
    static Learn learn = null;
    static final Cam cam = new Cam();
    static boolean cursorHand = false;
    static final StringBuilder nameInput = new StringBuilder();
    static int mi = 0;
    static List<List<P>> QP;
    static final long T0 = System.nanoTime();

    static boolean random01(){return Math.random()<.8;}
    static double now() { return (System.nanoTime() - T0) / 1e9; }

    // ---------------------------------------------------------------- helpers
    static <T> List<T> shuf(List<T> a) {
        List<T> c = new ArrayList<>(a);
        for (int i = c.size() - 1; i > 0; i--) {
            int j = (int) (Math.random() * (i + 1));
            T tmp = c.get(i);
            c.set(i, c.get(j));
            c.set(j, tmp);
        }
        return c;
    }

    static List<Integer> idx4() { return new ArrayList<>(Arrays.asList(0, 1, 2, 3)); }

    static <T> T pick(List<T> a) { return a.get((int) (Math.random() * a.size())); }

    static String pick(String[] a) { return a[(int) (Math.random() * a.length)]; }

    static Color mixc(int[] a, int[] b, double k) {
        return Canvas2D.rgba(Math.round(a[0] + (b[0] - a[0]) * k), Math.round(a[1] + (b[1] - a[1]) * k), Math.round(a[2] + (b[2] - a[2]) * k), 1);
    }

    static String tr(String s) { return s.replace("{n}", SV.name.isEmpty() ? "Traveler" : SV.name); }

    static int[] bk(String n) { return SV.book.computeIfAbsent(n, k -> new int[3]); }

    static boolean over(Rc b) { return mx >= b.x && mx <= b.x + b.w && my >= b.y && my <= b.y + b.h; }

    static boolean has(String id) { return SV.eq.contains(id); }

    static boolean isUi() { return UIS.contains(state); }

    static void save() { SV.save(); }

    static void later(int ms, Runnable r) {
        Timer t = new Timer(ms, e -> r.run());
        t.setRepeats(false);
        t.start();
    }

    static void setCam(double z, double x, double y) { cam.tz = z; cam.tx = x; cam.ty = y; }

    static BufferedImage hs(int c) { return IM.get("hero_" + Data.HN[c]); }

    static BufferedImage img(String n) { return IM.get(n); }

    // ---------------------------------------------------------------- sounds
    static void sThunder() { noise(2.4, 260, .5); noise(1.2, 90, .6); snd(48, 1.8, "sine", .14, 28); }
    static void sBoom() { snd(110, .6, "sine", .2, 30); noise(.6, 400, .35); }
    static void sRoar(boolean big) {
        double f = big ? 90 : 150, d = big ? 1.1 : .5;
        snd(f, d, "sawtooth", big ? .11 : .07, f * .4, 600);
        snd(f * 1.02, d, "sawtooth", big ? .09 : .05, f * .38, 500);
        noise(big ? 1 : .45, 700, .12, "bandpass");
    }
    static void sFire() { noise(.35, 1800, .12, "bandpass"); snd(300, .3, "sawtooth", .04, 120, 900); }
    static void sElec() { noise(.3, 5000, .1, "highpass"); snd(1400, .25, "square", .04, 200); }
    static void sStrike() {
        noise(.4, 6000, .12, "highpass");
        snd(2200, .35, "sine", .07, 300);
        double[] fs = {1200, 1600, 2000, 2600};
        for (int i = 0; i < fs.length; i++) {
            final double f = fs[i];
            later(90 + i * 70, () -> snd(f, .2, "sine", .04));
        }
    }
    static void sSlash() { noise(.18, 5000, .1, "highpass"); snd(1400, .2, "sawtooth", .05, 300); }

    // ---------------------------------------------------------------- questions
    static String cap1(String s) { return s.substring(0, 1).toUpperCase() + s.substring(1); }

    static List<List<P>> buildQ() {
        List<List<P>> T = new ArrayList<>();
        for (int i = 0; i < 3; i++) T.add(new ArrayList<>());
        java.util.function.Consumer<Object[]> dummy = null;
        for (int t = 0; t < Data.QT.length; t++) {
            for (int i = 0; i < Data.QT[t].length; i++) {
                String[] r = Data.QT[t][i];
                add(T, t, "h" + t + i, r[0], r[1], new ArrayList<>(Arrays.asList(r).subList(2, r.length)), Data.QF[t][i]);
            }
        }
        List<String> we = new ArrayList<>();
        for (Object o : Data.WORDS) we.add(Json.str(Json.list(o).get(1)));
        for (Object o : Data.WORDS) {
            List<Object> x = Json.list(o);
            String w = Json.str(x.get(0)), e = Json.str(x.get(1));
            add(T, 0, "w" + w, "What does \"" + w + "\" mean in Filipino?", e, without(we, e), "\"" + w + "\" means " + e.toLowerCase() + ".");
        }
        for (Object o : Data.SYM) {
            List<Object> x = Json.list(o);
            String k = Json.str(x.get(0)), a = Json.str(x.get(1));
            List<String> p = new ArrayList<>();
            for (Object q : Json.list(x.get(2))) p.add(Json.str(q));
            add(T, 0, "s" + k, "Which is the Philippine national " + k + "?", a, p, "The national " + k + " is " + a + ".");
        }
        List<String> fn = new ArrayList<>();
        for (Object o : Data.FOOD) fn.add(Json.str(Json.list(o).get(0)));
        for (Object o : Data.FOOD) {
            List<Object> x = Json.list(o);
            String n = Json.str(x.get(0)), d = Json.str(x.get(1));
            add(T, 1, "f" + n, "Which dish is " + d + "?", n, without(fn, n), n + " is " + d + ".");
        }
        List<String> places = new ArrayList<>(Arrays.asList(Data.PLACES));
        for (Object o : Data.LAND) {
            List<Object> x = Json.list(o);
            String n = Json.str(x.get(0)), a = Json.str(x.get(1));
            add(T, 1, "l" + n, "Where is " + n + "?", a, without(places, a), cap1(n) + " is in " + a + ".");
        }
        List<String> fp = new ArrayList<>();
        for (Object o : Data.FEST) fp.add(Json.str(Json.list(o).get(1)));
        fp.add("Manila");
        fp.add("Zamboanga City");
        for (Object o : Data.FEST) {
            List<Object> x = Json.list(o);
            String f = Json.str(x.get(0)), p = Json.str(x.get(1));
            add(T, 1, "v" + f, "Where is the " + f + " festival held?", p, without(fp, p), "The " + f + " festival is held in " + p + ".");
        }
        List<Integer> ys = new ArrayList<>();
        for (Object o : Data.EVT) ys.add((int) Json.num(Json.list(o).get(1), 0));
        for (Object o : Data.EVT) {
            List<Object> x = Json.list(o);
            String e = Json.str(x.get(0));
            int y = (int) Json.num(x.get(1), 0);
            LinkedHashSet<Integer> set = new LinkedHashSet<>(Arrays.asList(y - 10, y - 5, y - 3, y + 3, y + 5, y + 10));
            set.addAll(ys);
            List<String> c = new ArrayList<>();
            for (int v : set) if (v != y && v <= 2024) c.add(String.valueOf(v));
            add(T, 2, "e" + y, "Which year matches this event: " + e + "?", String.valueOf(y), c, "In " + y + ", " + e + ".");
        }
        List<String> pnames = new ArrayList<>();
        for (Object o : Data.PPL) pnames.add(Json.str(Json.list(o).get(1)));
        pnames.addAll(Arrays.asList("Andres Bonifacio", "Emilio Aguinaldo", "Antonio Luna", "Marcelo del Pilar", "Lapulapu"));
        for (Object o : Data.PPL) {
            List<Object> x = Json.list(o);
            String d = Json.str(x.get(0)), n = Json.str(x.get(1));
            add(T, 2, "p" + n, "Who " + d + "?", n, without(pnames, n), n + " " + d + ".");
        }
        List<String> dn = new ArrayList<>();
        for (Object o : Data.DEI) dn.add(Json.str(Json.list(o).get(1)));
        dn.add("Bathala");
        for (Object o : Data.DEI) {
            List<Object> x = Json.list(o);
            String d = Json.str(x.get(0)), n = Json.str(x.get(1));
            add(T, 2, "d" + n, "In Tagalog myth, who is the deity of the " + d + "?", n, without(dn, n), n + " is the Tagalog deity of the " + d + ".");
        }
        List<String> crn = Arrays.asList(Data.CRN);
        for (String n : Data.CRN) {
            boolean major = Arrays.asList(Data.MAJOR).contains(n);
            add(T, major ? 2 : 1, "c" + n, "Which creature is this? " + Data.CR.get(n).l, n, without(crn, n), "This is the " + n + ", a creature of Philippine folklore.");
        }
        return T;
    }

    static List<String> without(List<String> l, String x) {
        List<String> r = new ArrayList<>();
        for (String s : l) if (!s.equals(x)) r.add(s);
        return r;
    }

    static void add(List<List<P>> T, int t, String id, String q, String a, List<String> pool, String f) {
        P p = new P();
        p.id = id; p.q = q; p.a = a; p.pool = pool; p.f = f;
        T.get(t).add(p);
    }

    static final List<Perk> PERKS = new ArrayList<>();

    static {
        PERKS.add(new Perk("Mending", "Restore 1 star", null, () -> { stars = Math.min(cap(), stars + 1); }));
        PERKS.add(new Perk("Slow Curse", "Monsters move 15% slower", () -> slow > .55, () -> { slow *= .85; }));
        PERKS.add(new Perk("Sage Sight", "Hide one wrong answer on every question", () -> sight < 2, () -> { sight++; }));
        PERKS.add(new Perk("Golden Soul", "Earn 25% more score", null, () -> { gold += .25; }));
        PERKS.add(new Perk("Thunder", "Gain a charge. Press SPACE to hit every monster", null, () -> { thunder++; }));
        PERKS.add(new Perk("Stone Wall", "Bosses cost 1 star less when they leak", () -> armor < 1, () -> { armor++; }));
        PERKS.add(new Perk("Hourglass", "Add 3 seconds to every question", () -> extra < 9, () -> { extra += 3; }));
    }

    // ---------------------------------------------------------------- dialogue and cutscenes
    static void say(List<String[]> lines, Runnable cb) {
        dlg = new Dlg();
        dlg.l = lines; dlg.i = 0; dlg.c = 0; dlg.cb = cb;
        state = "talk";
    }

    static void advance() {
        if (dlg == null) return;
        String L = tr(dlg.l.get(dlg.i)[1]);
        if (dlg.c < L.length()) { dlg.c = L.length(); return; }
        dlg.i++;
        dlg.c = 0;
        if (dlg.i >= dlg.l.size()) {
            Runnable cb = dlg.cb;
            dlg = null;
            state = "play";
            if (cb != null) cb.run();
        }
    }

    static void startCut(String id, Runnable cb) {
        cut = new Cut();
        cut.s = Data.CUTS.get(id); cut.i = 0; cut.t = 0; cut.ty = 0; cut.cb = cb;
        state = "cut";
        cutEnter();
    }

    static void runCuts(List<String> ids, Runnable cb) {
        if (ids.isEmpty()) { cb.run(); return; }
        String id = ids.remove(0);
        SV.cs.add(id);
        save();
        startCut(id, () -> runCuts(ids, cb));
    }

    static void cutNext() {
        String L = tr(cut.s[cut.i].text);
        if (cut.ty * 40 < L.length()) { cut.ty = L.length() / 40.0; return; }
        cut.i++;
        cut.t = 0;
        cut.ty = 0;
        if (cut.i >= cut.s.length) {
            Runnable cb = cut.cb;
            cut = null;
            cb.run();
        } else cutEnter();
    }

    static void replay(String id) {
        go(() -> startCut(id, () -> go(() -> { state = "map"; })));
    }

    static void cutEnter() {
        Shot sh = cut.s[cut.i];
        if (sh == null) return;
        List<String> f = Arrays.asList(sh.fx.split(","));
        if (f.contains("eclipse")) snd(60, 2.8, "sine", .12, 35);
        if (f.contains("kubo")) { snd(660, .3, "sine", .05); snd(990, .5, "sine", .05); }
        if (f.contains("gate")) { snd(70, 1.4, "sawtooth", .06, 40); noise(1.2, 500, .12); }
        if (f.contains("memory")) snd(520, 1, "sine", .05, 260);
        if (f.contains("carry")) noise(1.5, 1200, .08, "bandpass");
        if (f.contains("flash")) sThunder();
        if (f.contains("shake")) sBoom();
        if (f.contains("tracks")) noise(1.2, 900, .06);
    }

    // ---------------------------------------------------------------- run setup
    static void breakStreak() { streak = 0; eatN = 0; }

    static int cap() { return maxS - eaten; }

    static void resetRun() {
        cheated = false; score = 0; breakStreak(); eaten = 0; learn = null; blackT = 0; blackCD = 6;
        mons = new ArrayList<>(); proj = new ArrayList<>(); pops = new ArrayList<>(); parts = new ArrayList<>();
        slow = 1; wslow = 1; sight = 0; sageN = 0; dbl = 0; gold = 1; thunder = 0; armor = 0; extra = 0; runCoins = 0;
        coinMul = 1; maxS = 3; T3 = 3; T5 = 5; abCD = 0; freezeT = 0; tbub = null;
        int c = SV.heroCls;
        if (has("roof")) maxS = 4;
        if (has("lamp")) extra += 2;
        if (has("scroll")) thunder = 1;
        if (has("eye")) sight = 1;
        if (has("pouch")) coinMul = 1.5;
        if (has("bell")) slow = .9;
        if (has("crown")) { T3 = 2; T5 = 4; }
        stars = maxS;
    }

    static List<String[]> lines(String[]... l) { return new ArrayList<>(Arrays.asList(l)); }

    static void startLevel(int g0) {
        mode = "story";
        gl = g0;
        dif = (int) Math.round(g0 * 2.8);
        wv = 1;
        resetRun();
        List<String> seq = new ArrayList<>();
        if (!SV.cs.contains("pro")) seq.add("pro");
        if (!SV.cs.contains("c" + gl)) seq.add("c" + gl);
        final boolean played = seq.contains("c" + gl);
        runCuts(seq, () -> {
            List<String[]> L = new ArrayList<>();
            if (!played) L.add(Data.LINTRO[gl]);
            if (gl == 0 && !SV.cs.contains("tut")) {
                SV.cs.add("tut");
                L.add(new String[]{"N", "Answer with keys 1 to 4 or A to D. A right answer throws fire. Three in a row calls lightning. Five in a row calls the blue strike."});
                L.add(new String[]{"N", "Press Q to use your hero skill. SPACE casts Thunder when you hold a charge."});
            }
            beginWave(true, L.isEmpty() ? null : L);
        });
    }

    static void startEndless() {
        mode = "endless";
        gl = 0;
        dif = 0;
        wv = 1;
        resetRun();
        beginWave(true, lines(new String[]{"N", "Endless mode. The waves never stop, {n}. Survive as long as you can."},
                new String[]{"E", "Each wave is a bigger storm. Let us see how long that roof lasts."}));
    }

    static boolean isBossWave() { return mode.equals("story") ? wv == 3 : wv % 3 == 0; }

    static String bossName() {
        if (mode.equals("story")) return Data.BOSSL6[gl];
        int k = wv / 3;
        return k % 3 == 0 ? Data.MAJOR[(k / 3 - 1) % 3] : pick(Data.MINI);
    }

    static void beginWave(boolean first, List<String[]> lines) {
        state = "play";
        shield = false;
        wslow = 1;
        sp = .5;
        ban = 1.8;
        bantxt2 = "";
        bantxt = mode.equals("story") ? "WAVE " + wv + " of 3" : "WAVE " + wv;
        int n = Math.min(12, 2 + (dif / 3) + wv + (dif > 9 ? 1 : 0));
        int pn = 5 + (int) Math.floor(dif * .35);
        List<String> pool = new ArrayList<>(Arrays.asList(Data.NORMS).subList(0, Math.min(pn, Data.NORMS.length)));
        queue = new ArrayList<>();
        for (int i = 0; i < n; i++) queue.add(pick(pool));
        if (isBossWave()) queue.add(bossName());
        setCam(1, 150, 330);
        cam.z = 1.35;
        cam.fx = 150;
        cam.fy = 330;
        if (lines != null) say(lines, null);
    }

    static boolean isMajor(String n) { return Arrays.asList(Data.MAJOR).contains(n); }

    static Mon mk(String n, boolean boss) {
        BufferedImage i = IM.get(n);
        boolean major = isMajor(n);
        Mon m = new Mon();
        m.n = n; m.boss = boss; m.x = 1020; m.w = i.getWidth(); m.h = i.getHeight();
        m.hp = boss ? (major ? 5 + 2 * (int) Math.floor(dif / 5.0) + (mode.equals("endless") ? (wv / 9) : 0) : 3 + (dif / 4)) : 1;
        m.mhp = 0;
        m.sp = Math.min(85, (boss ? 20 : 26) + dif * 3);
        m.ph = Math.random() * 6;
        return m;
    }

    static int qTier() {
        double r = Math.random();
        if (dif < 5) return r < .8 ? 0 : 1;
        if (dif < 10) return r < .2 ? 0 : r < .8 ? 1 : 2;
        return r < .1 ? 0 : r < .4 ? 1 : 2;
    }

    static P pickQ(int t) {
        List<Integer> order = new ArrayList<>();
        order.add(t);
        List<Integer> others = new ArrayList<>();
        for (int x = 0; x < 3; x++) if (x != t) others.add(x);
        others.sort((a, b) -> Math.abs(a - t) - Math.abs(b - t));
        order.addAll(others);
        for (int tt : order) {
            List<P> un = new ArrayList<>();
            for (P p : QP.get(tt)) if (!SV.seenQ.contains(p.id)) un.add(p);
            if (!un.isEmpty()) return pick(un);
        }
        SV.seenQ.clear();
        return pick(QP.get(t));
    }

    static Q newQ(Mon m) {
        P p = pickQ(qTier());
        SV.seenQ.add(p.id);
        List<String> pool = shuf(without(p.pool, p.a));
        List<String> opts = new ArrayList<>();
        opts.add(p.a);
        opts.addAll(pool.subList(0, Math.min(3, pool.size())));
        List<String> o = shuf(opts);
        Q q = new Q();
        q.t = p.q; q.o = o.toArray(new String[0]); q.a = o.indexOf(p.a); q.f = p.f; q.ans = p.a;
        int k = sight + (sageN > 0 ? 1 : 0);
        if (sageN > 0) sageN--;
        List<Integer> w = new ArrayList<>();
        for (int i : shuf(idx4())) if (i != q.a) w.add(i);
        for (int i = 0; i < Math.min(k, 2); i++) q.dis.add(w.get(i));
        if (m != null && m.boss && m.n.equals("Naga")) {
            List<Integer> s = shuf(idx4());
            q.mask = new int[]{s.get(0), s.get(1)};
            q.maskT = 3;
        }
        return q;
    }

    static void startLearn(Mon f, int i) {
        if (f.q == null) return;
        learn = new Learn();
        learn.q = f.q; learn.pick = i; learn.t = 2;
        f.q = null;
        snd(330, .15, "triangle", .05);
    }

    static double qtime(boolean b) {
        return (b ? Math.max(4, 9 - .4 * dif) : Math.max(5, 14 - .6 * dif)) + extra;
    }

    static Mon front() {
        Mon f = null;
        for (Mon m : mons) if (!m.dying && !m.gone && !m.lock && (f == null || m.x < f.x)) f = m;
        return f;
    }

    static final Map<String, String[]> PAL = new HashMap<>();

    static {
        PAL.put("slash", new String[]{"#ffffff", "#e8e8ff", "#ffd86b", "#fff3b0"});
        PAL.put("arrow", new String[]{"#fff3b0", "#ffd86b", "#c9a24a", "#ffffff"});
        PAL.put("orb", new String[]{"#c78bff", "#8a4af0", "#ffffff", "#e8c8ff"});
        PAL.put("bolt", new String[]{"#4aa8ff", "#8fe3ff", "#fff6a8", "#ffffff"});
        PAL.put("fire", new String[]{"#ff5a2e", "#ff9a2e", "#ffd86b", "#fff3b0"});
        PAL.put("elec", new String[]{"#4aa8ff", "#8fe3ff", "#fff6a8", "#ffffff"});
        PAL.put("strike", new String[]{"#bfe8ff", "#5ab0ff", "#ffffff", "#e8f6ff"});
        PAL.put("soul", new String[]{"#8fe3ff", "#ffffff", "#b58cff", "#ffd86b"});
    }

    static Part part(double x, double y, double vx, double vy, double l, Color c, double s, int w, int star) {
        Part p = new Part();
        p.x = x; p.y = y; p.vx = vx; p.vy = vy; p.l = l; p.c = c; p.s = s; p.w = w; p.star = star;
        return p;
    }

    static void burst(double x, double y, int n, boolean boss, String pal) {
        String[] C = PAL.get(pal == null ? "soul" : pal);
        for (int i = 0; i < n; i++) {
            double a = Math.random() * 6.28, v = 60 + Math.random() * 180;
            parts.add(part(x, y, Math.cos(a) * v, Math.sin(a) * v - 60, .5 + Math.random() * .6, Canvas2D.css(pick(C)), boss ? 7 : 5, 0,
                    "strike".equals(pal) && i % 2 == 0 ? 1 : 0));
        }
    }

    static void wisps(double x, double y, boolean boss) {
        for (int i = 0; i < (boss ? 8 : 4); i++)
            parts.add(part(x + (Math.random() - .5) * 30, y, (Math.random() - .5) * 30, -60 - Math.random() * 40, 1.4, Canvas2D.css("#8fe3ff"), 6, 1, 0));
    }

    static void pop(String t, double x, double y, String c) {
        Pop p = new Pop();
        p.t = t; p.x = x; p.y = y; p.c = c; p.l = 1.4;
        pops.add(p);
    }

    static final double[][] ORG = {{130, 400}, {136, 396}, {142, 352}, {132, 408}};

    static void fire(Mon f, int n) {
        int c = SV.heroCls;
        boolean e = n >= T3;
        double[] o = ORG[c];
        castT = .25;
        Proj p = new Proj();
        if (n >= T5) {
            p.t = "strike"; p.x = f.x; p.y = -30; p.m = f;
            proj.add(p);
            sStrike();
            return;
        }
        p.m = f; p.e = e;
        if (c == 0) {
            p.t = "slash"; p.ph = 0; p.tm = 0; p.x = 0; p.y = 0;
        } else if (c == 1) {
            p.t = "arrow"; p.x = o[0]; p.y = o[1]; p.a = 0;
            snd(900, .12, "square", .04, 300);
            noise(.15, 3000, .06, "bandpass");
        } else if (c == 2) {
            p.t = "bolt"; p.x = o[0]; p.y = o[1]; p.tm = 0;
            sElec();
        } else {
            p.t = "orb"; p.x = o[0]; p.y = o[1];
            snd(400, .3, "sine", .06, 900);
        }
        proj.add(p);
    }

    static void trail(Proj p) {
        if (p.t.equals("arrow"))
            parts.add(part(p.x - Math.cos(p.a) * 22, p.y - Math.sin(p.a) * 22, 0, 0, .18, Canvas2D.css(p.e ? "#8fe3ff" : "#fff3b0"), 3, 1, 0));
        else if (p.t.equals("orb"))
            parts.add(part(p.x + (Math.random() - .5) * 10, p.y + (Math.random() - .5) * 10, -30, (Math.random() - .5) * 30, .4,
                    Canvas2D.css(pick(PAL.get("orb"))), p.e ? 5 : 4, 1, 0));
        else for (int i = 0; i < 2; i++)
            parts.add(part(p.x + (Math.random() - .5) * 14, p.y, (Math.random() - .5) * 40, 20, .6, Canvas2D.css(pick(PAL.get("strike"))), 5, 1, 1));
    }

    static void taunt(String[] a) {
        if (tcool > 0 || Math.random() < .35) return;
        tbub = new TBub();
        tbub.t = pick(a);
        tbub.l = 2.4;
        tcool = 3.5;
    }

    static void dropFx(String e, Mon m) {
        Data.Cr c = Data.CR.get(m.n);
        pop("DROP: " + c.d, m.x, 380 - m.h, "#8fe3ff");
        snd(880, .12, "sine", .06);
        snd(1320, .18, "sine", .05);
        if (e.equals("star")) stars = Math.min(cap(), stars + 1);
        else if (e.equals("thunder")) thunder++;
        else if (e.equals("freeze")) freezeT = Math.max(freezeT, 3);
        else if (e.equals("double")) dbl = 5;
        else if (e.equals("time")) { Mon f = front(); if (f != null && f.q != null) f.tm += 4; }
        else if (e.equals("slow")) wslow = Math.min(wslow, .9);
        else if (e.equals("sage")) sageN = 3;
        else if (e.equals("bossA")) { SV.coins += 80; runCoins += 80; stars = Math.min(cap(), stars + 1); }
        else if (e.startsWith("coin")) { int v = Integer.parseInt(e.substring(4)); SV.coins += v; runCoins += v; }
    }

    static void onKill(Mon m) {
        if (m.n.equals("Bakunawa") && eaten != 0) { eaten = 0; stars = Math.min(maxS, stars + 1); }
        int[] b = bk(m.n);
        b[1]++;
        int cn = (int) Math.round((m.boss ? 10 : 1) * coinMul);
        SV.coins += cn;
        runCoins += cn;
        if (m.boss) {
            int v = (int) Math.round(500 * gold);
            score += v;
            pop("+" + v, m.x, 400 - m.h, "#ffd86b");
        }
        Data.Cr c = Data.CR.get(m.n);
        if (c != null && Math.random() * 100 < c.p) { b[2]++; dropFx(c.e, m); }
    }

    static void hurt(Mon m, String t) {
        if (t == null) t = "soul";
        m.hp--;
        double y = 452 - m.h / 2;
        if (m.hp <= 0) {
            m.dying = true;
            m.fade = .5;
            burst(m.x, y, m.boss ? 46 : 22, m.boss, t);
            wisps(m.x, y, m.boss);
            cam.z = Math.min(1.4, cam.z + (m.boss ? .12 : .04));
            shake = m.boss ? .7 : .15;
            onKill(m);
            if (m.boss) { sBoom(); sRoar(true); sThunder(); }
            else { sRoar(false); snd(480, .2, "triangle", .05); }
        } else {
            m.q = null;
            burst(m.x, y, 10, false, t);
            snd(200, .2, "sine", .14, 70);
        }
    }

    static void thunderCast() {
        if (!state.equals("play") || ban > 0 || thunder < 1) return;
        List<Mon> t = new ArrayList<>();
        for (Mon m : mons) if (!m.dying && !m.gone) t.add(m);
        if (t.isEmpty()) return;
        thunder--;
        flashT = .25;
        shake = .3;
        sThunder();
        for (Mon m : t) { m.lock = false; hurt(m, null); }
    }

    static void useAbility() {
        if (!state.equals("play") || ban > 0 || abCD > 0 || learn != null) return;
        Mon f = front();
        if (f == null || f.q == null) return;
        int c = SV.heroCls;
        Q q = f.q;
        if (c == 0) {
            List<Integer> w = new ArrayList<>();
            for (int i : shuf(idx4())) if (i != q.a && !q.dis.contains(i)) w.add(i);
            if (w.isEmpty()) return;
            for (int i = 0; i < Math.min(2, w.size()); i++) q.dis.add(w.get(i));
            snd(700, .2, "triangle", .06, 300);
        } else if (c == 1) {
            q.hint = q.a;
            snd(880, .25, "sine", .06, 1320);
        } else if (c == 2) {
            f.tm += 6;
            f.tmax = Math.max(f.tmax, f.tm);
            snd(440, .3, "sine", .06, 660);
        } else {
            if (Math.random() < .75) q.orb = q.a;
            else {
                List<Integer> w = new ArrayList<>();
                for (int i = 0; i < 4; i++) if (i != q.a) w.add(i);
                q.orb = pick(w);
            }
            snd(660, .3, "sine", .06, 990);
        }
        abCD = Data.HERO[c].cd;
    }

    static void answer(int i) {
        if (!state.equals("play") || ban > 0 || trans != null || learn != null || i < 0 || i > 3) return;
        Mon f = front();
        if (f == null || f.q == null || f.q.dis.contains(i)) return;
        if (i == f.q.a) {
            int b = (int) Math.round((100 + Math.max(0, f.tm) * 10) * (1 + Math.min(streak, 5) * .2) * gold * (dbl > 0 ? 2 : 1));
            if (dbl > 0) dbl--;
            score += b;
            streak++;
            eatN++;
            if (eaten != 0 && eatN >= 3) {
                eaten = 0;
                stars = Math.min(cap(), stars + 1);
                pop("STAR RETURNED", 100, 330, "#ffd23a");
                snd(880, .2, "sine", .06);
            }
            f.lock = true;
            fire(f, streak);
            if (streak == T5) taunt(Data.TS);
            pop("+" + b, f.x, 430 - f.h, "#ffd86b");
        } else {
            breakStreak();
            f.lunge += 70;
            f.flash = .25;
            snd(120, .25, "sawtooth");
            taunt(Data.TM);
            startLearn(f, i);
        }
    }

    static void end() {
        state = "over";
        setCam(1, 480, 300);
        if (!cheated && score > best) { best = score; SV.best = best; }
        save();
        snd(110, .6, "triangle", .08);
    }

    static void levelDone() {
        lastReward = (int) Math.round((15 + 8 * dif) * coinMul);
        SV.coins += lastReward;
        runCoins += lastReward;
        if (mode.equals("story") && gl == SV.prog - 1 && SV.prog < 6) SV.prog++;
        if (!cheated && score > best) { best = score; SV.best = best; }
        save();
        setCam(1, 480, 300);
        if (gl == 5 && mode.equals("story") && !SV.cs.contains("fin")) {
            List<String> ids = new ArrayList<>();
            ids.add("fin");
            runCuts(ids, () -> { state = "clear"; });
        } else state = "clear";
    }

    static void openPerk() {
        after = wv;
        List<Perk> ok = new ArrayList<>();
        for (Perk p : PERKS) if (p.ok == null || p.ok.getAsBoolean()) ok.add(p);
        List<Perk> s = shuf(ok);
        choices = new ArrayList<>(s.subList(0, Math.min(3, s.size())));
        state = "perk";
        setCam(1, 480, 300);
    }

    static void pickPerk(int i) {
        if (!state.equals("perk") || i < 0 || i > 2 || i >= choices.size()) return;
        choices.get(i).f.run();
        snd(520, .1, "triangle");
        snd(780, .2, "triangle");
        wv++;
        if (mode.equals("endless")) {
            dif = Math.min(14, (wv - 1) >> 1);
            gl = (wv - 1) % 6;
        }
        beginWave(false, null);
    }

    static void waveClear() {
        save();
        if (mode.equals("story") && wv >= 3) levelDone();
        else openPerk();
    }

    // ---------------------------------------------------------------- update
    static void upd(double dt) {
        if (learn != null) {
            learn.t -= dt;
            if (learn.t <= 0) learn = null;
            return;
        }
        if (ban > 0) {
            ban -= dt;
            if (ban <= 0) setCam(1, 480, 300);
            return;
        }
        abCD = Math.max(0, abCD - dt);
        freezeT = Math.max(0, freezeT - dt);
        boolean minokawa = false;
        for (Mon m : mons) if (m.n.equals("Minokawa") && m.boss && !m.dying) minokawa = true;
        if (minokawa) {
            blackCD -= dt;
            if (blackCD <= 0) {
                blackT = 2.6;
                blackCD = 9 + Math.random() * 3;
                snd(70, .8, "sine", .12, 30);
            }
        } else blackT = 0;
        blackT = Math.max(0, blackT - dt);
        if (!queue.isEmpty()) {
            sp -= dt;
            if (sp <= 0) {
                String n = queue.remove(0);
                boolean boss = queue.isEmpty() && isBossWave();
                Mon m = mk(n, boss);
                m.mhp = m.hp;
                mons.add(m);
                bk(n)[0] = 1;
                if (boss) {
                    sRoar(true);
                    ban = 2.2;
                    bantxt = "BOSS: " + n.toUpperCase();
                    bantxt2 = n.equals("Naga") ? "THE FLOOD HIDES TWO ANSWERS" : n.equals("Minokawa") ? "THE SUN WILL BE EATEN" : n.equals("Bakunawa") ? "A STAR WILL BE DEVOURED" : "";
                    if (n.equals("Bakunawa") && stars > 1) { stars--; eaten = 1; eatN = 0; }
                    if (n.equals("Minokawa")) { blackCD = 3; blackT = 0; }
                    setCam(1.3, 720, 330);
                    tbub = new TBub();
                    tbub.t = "Rise, " + n + "!";
                    tbub.l = 2.4;
                } else {
                    bantxt2 = "";
                    if (Math.random() < .3) sRoar(false);
                }
                sp = Math.max(1.3, 3 - .1 * dif);
            }
        }
        Mon f = front();
        if (f != null) {
            if (f.q == null) {
                f.q = newQ(f);
                f.tmax = f.tm = qtime(f.boss);
            }
            if (freezeT <= 0) {
                f.tm -= dt;
                if (f.q.maskT > 0) f.q.maskT -= dt;
                if (f.tm <= 0) {
                    breakStreak();
                    f.lunge += 70;
                    f.flash = .25;
                    snd(120, .25, "sawtooth");
                    taunt(Data.TM);
                    startLearn(f, -1);
                }
            }
        }
        for (Mon m : mons) {
            m.flash = Math.max(0, m.flash - dt);
            if (m.dying) { m.fade -= dt; continue; }
            if (freezeT <= 0) {
                m.x -= m.sp * slow * wslow * dt;
                if (m.lunge > 0) {
                    double d = Math.min(m.lunge, 300 * dt);
                    m.x -= d;
                    m.lunge -= d;
                }
            }
            if (m.x <= 175) {
                m.gone = true;
                breakStreak();
                if (shield) {
                    shield = false;
                    pop("BLOCKED", 175, 380, "#8fe3ff");
                    snd(500, .15, "triangle");
                } else {
                    stars -= m.boss ? Math.max(1, 2 - armor) : 1;
                    shake = .35;
                    sBoom();
                    taunt(Data.TH);
                    if (stars <= 0) { stars = 0; end(); return; }
                }
            }
        }
        for (Proj p : proj) {
            Mon m = p.m;
            if (p.t.equals("slash")) {
                if (m.gone && !p.hit) { p.d = true; continue; }
                Proj firstSlash = null;
                for (Proj q : proj) if (q.t.equals("slash")) { firstSlash = q; break; }
                if (firstSlash != p) continue;
                if (p.ph == 0) {
                    if (m.dying || m.gone) { p.d = true; continue; }
                    double tx = Math.max(150, m.x - 64);
                    int dirn = tx > hx ? 1 : -1;
                    hx += dirn * 1900 * dt;
                    if ((dirn > 0 && hx >= tx) || (dirn < 0 && hx <= tx)) {
                        hx = tx;
                        p.ph = 1;
                        p.tm = 0;
                        p.hit = true;
                        m.lock = false;
                        hurt(m, "slash");
                        sSlash();
                        burst(m.x, 452 - m.h / 2, 12, false, "slash");
                    } else parts.add(part(hx - 20, 430 - Math.random() * 60, -60, 0, .25, Canvas2D.css("#fff"), 4, 1, 0));
                } else {
                    p.tm += dt;
                    if (p.tm > .22) p.d = true;
                }
                continue;
            }
            if (m.gone) { p.d = true; continue; }
            if (p.t.equals("bolt")) {
                p.tm += dt;
                if (!p.hit && p.tm >= .1) { p.hit = true; m.lock = false; hurt(m, "bolt"); }
                if (p.tm > .3) p.d = true;
                continue;
            }
            if (p.t.equals("strike")) p.x = m.x;
            double dx = m.x - p.x, dy = 450 - m.h / 2 - p.y, d = Math.hypot(dx, dy);
            double v = p.t.equals("strike") ? 3600 : p.t.equals("arrow") ? 1500 : p.t.equals("orb") ? 850 : 900;
            p.a = Math.atan2(dy, dx);
            if (d < 24 + v * dt) {
                p.d = true;
                m.lock = false;
                hurt(m, p.t);
                if (p.t.equals("strike") && !m.dying && m.hp > 0) hurt(m, p.t);
            } else {
                p.x += dx / d * v * dt;
                p.y += dy / d * v * dt;
                trail(p);
            }
        }
        mons.removeIf(m -> m.gone || (m.dying && m.fade <= 0));
        proj.removeIf(p -> p.d);
        if (state.equals("play") && queue.isEmpty() && mons.isEmpty() && proj.isEmpty()) waveClear();
    }

    static void misc(double dt) {
        boolean anySlash = false;
        for (Proj p : proj) if (p.t.equals("slash")) { anySlash = true; break; }
        if (!anySlash) hx += (100 - hx) * Math.min(1, dt * 14);
        if (tbub != null) tbub.l -= dt;
        msgT = Math.max(0, msgT - dt);
        tcool = Math.max(0, tcool - dt);
        skyT = Math.max(0, skyT - dt);
        castT = Math.max(0, castT - dt);
        arrT = Math.max(0, arrT - dt);
        if (state.equals("play") && ban <= 0 && Data.LC[gl].lt != 0 && SV.optWeather != 0) {
            nextL -= dt;
            if (nextL <= 0) {
                nextL = Math.max(3, 11 - dif * .5) * (.6 + Math.random() * .8);
                skyT = .3;
                skyX = 100 + Math.random() * 760;
                sThunder();
            }
        }
        if (state.equals("play") && stars <= 1 && Math.random() < dt * 10)
            parts.add(part(60 + Math.random() * 100, 210, 10, -30, 1.6, Canvas2D.css("#5a5560"), 6, 1, 0));
        for (Pop p : pops) { p.l -= dt; p.y -= 30 * dt; }
        pops.removeIf(p -> p.l <= 0);
        for (Part p : parts) {
            p.l -= dt;
            p.x += p.vx * dt;
            p.y += p.vy * dt;
            if (p.w == 0) p.vy += 300 * dt;
        }
        parts.removeIf(p -> p.l <= 0);
        shake = Math.max(0, shake - dt);
        flashT = Math.max(0, flashT - dt);
        double k = Math.min(1, dt * 3.5);
        cam.z += (cam.tz - cam.z) * k;
        cam.fx += (cam.tx - cam.fx) * k;
        cam.fy += (cam.ty - cam.fy) * k;
        if (state.equals("talk") && dlg != null) {
            String L = tr(dlg.l.get(dlg.i)[1]);
            int b = (int) Math.floor(dlg.c);
            if (dlg.c < L.length()) {
                dlg.c = Math.min(L.length(), dlg.c + dt * 45);
                if ((int) Math.floor(dlg.c) > b && (int) Math.floor(dlg.c) % 3 == 0) snd(520, .03, "square", .02);
            }
        }
        if (state.equals("cut") && cut != null) {
            cut.t += dt;
            cut.ty += dt;
            Shot sh = cut.s[cut.i];
            if (sh != null && sh.auto > 0 && cut.t > sh.auto) cutNext();
        }
    }

    // ---------------------------------------------------------------- transitions
    static void go(Runnable fn) {
        if (trans != null) return;
        trans = new Trans();
        trans.p = 0;
        trans.d = 1;
        trans.fn = fn;
        snd(300, .4, "sine", .04, 600);
    }

    static void transUpd(double dt) {
        if (trans == null) return;
        trans.p += trans.d * dt / .5;
        if (trans.d > 0 && trans.p >= 1) {
            trans.p = 1;
            trans.d = -1;
            trans.fn.run();
        } else if (trans.d < 0 && trans.p <= 0) trans = null;
    }

    // ---------------------------------------------------------------- UI rectangles
    static final Rc[] MB = {new Rc(394, 178, 172, 68), new Rc(394, 267, 172, 67), new Rc(394, 355, 172, 69)};
    static final Rc GEAR = new Rc(6, 484, 56, 56), BOOKB = new Rc(884, 468, 74, 70), BKB = new Rc(10, 459, 78, 75);
    static final double[][] BARS = {{429, 158, 188, 29}, {429, 195, 188, 28}, {429, 233, 188, 28}};
    static final double BX = 429, BW = 188;
    static final Rc[] TG = {new Rc(340, 306, 268, 34), new Rc(340, 345, 268, 34)};
    static final Rc AL = new Rc(163, 279, 83, 119), AR = new Rc(735, 269, 82, 119), PB = new Rc(411, 470, 138, 56);
    static final Rc[] MP = {new Rc(24, 110, 298, 78), new Rc(17, 221, 298, 77), new Rc(19, 332, 298, 77)};
    static final double[][] NODES = {{544, 169}, {470, 244}, {559, 299}, {670, 294}, {798, 260}, {759, 151}};
    static final Rc ENB = new Rc(110, 478, 200, 46), RPB = new Rc(320, 478, 150, 46);

    static Rc shopc(int i) { return new Rc(30 + (i % 4) * 228, 108 + (i >> 2) * 172, 212, 156); }
    static Rc perkc(int i) { return new Rc(60 + i * 296, 170, 280, 200); }
    static Rc bcard(int i) { return new Rc(30 + (i % 4) * 142, 84 + (i / 4) * 108, 132, 98); }

    // ---------------------------------------------------------------- actions
    static void cheat() {
        if (!state.equals("play") || learn != null) return;
        cheated = true;
        queue.clear();
        proj = new ArrayList<>();
        for (Mon m : mons) if (!m.dying && !m.gone) { m.lock = false; m.hp = 1; hurt(m, "strike"); }
        flashT = .35;
        shake = .4;
        sThunder();
    }

    static void startSel() { go(() -> startLevel(mapSel)); }

    static void toMap() {
        go(() -> {
            mapSel = Math.min(SV.prog - 1, 5);
            state = "map";
        });
    }

    static void openName() {
        nameInput.setLength(0);
        nameInput.append(SV.name);
        state = "name";
    }

    static void confirmName() {
        String s = nameInput.toString().trim();
        if (s.length() > 12) s = s.substring(0, 12);
        SV.name = s.isEmpty() ? "Traveler" : s;
        save();
        go(() -> { state = "heroes"; });
    }

    static void playFlow() {
        go(() -> {
            if (!SV.name.isEmpty()) state = "heroes";
            else openName();
        });
    }

    static void cycle(int d) {
        SV.heroCls = (SV.heroCls + d + 4) % 4;
        snd(520, .08, "triangle");
    }

    static void pickHero() {
        snd(660, .1, "triangle");
        snd(990, .15, "triangle");
        save();
        toMap();
    }

    static void openScreen(String s) {
        go(() -> {
            ret = state;
            state = s;
        });
    }

    static void act() {
        snd(440, .08);
        if (state.equals("talk")) advance();
        else if (state.equals("cut")) cutNext();
        else if (state.equals("pause")) state = "play";
        else if (state.equals("over")) go(() -> { if (mode.equals("story")) startLevel(gl); else startEndless(); });
        else if (state.equals("clear")) go(() -> {
            mapSel = Math.min(SV.prog - 1, 5);
            state = mode.equals("story") ? "map" : "menu";
        });
    }

    static void toMenu() {
        go(() -> {
            state = "menu";
            save();
        });
    }

    static void shopClick(int i) {
        Data.Item it = Data.ITEMS[i];
        if (!SV.owned.contains(it.id)) {
            if (SV.coins >= it.c) {
                SV.coins -= it.c;
                SV.owned.add(it.id);
                if (SV.eq.size() < 3) SV.eq.add(it.id);
                msg = "Bought " + it.n;
                snd(660, .1, "triangle");
                snd(990, .15, "triangle");
            } else {
                msg = "Not enough coins";
                snd(120, .2, "sawtooth");
            }
        } else {
            int k = SV.eq.indexOf(it.id);
            if (k >= 0) { SV.eq.remove(k); snd(300, .08, "triangle"); }
            else if (SV.eq.size() < 3) { SV.eq.add(it.id); snd(520, .1, "triangle"); }
            else { msg = "Only 3 slots. Unequip one first."; snd(120, .2, "sawtooth"); }
        }
        msgT = 2;
        save();
    }

    static void setBar(int i, double x) {
        double cur = i == 0 ? Audio.volM : i == 1 ? Audio.volMu : Audio.volSf;
        int n = (int) Math.ceil((x - BX) / (BW / 6));
        n = Math.max(0, Math.min(6, n));
        if (n == 1 && Math.round(cur * 6) == 1 && drag == -1) n = 0;
        double v = n / 6.0;
        if (i == 0) Audio.volM = v;
        else if (i == 1) Audio.volMu = v;
        else Audio.volSf = v;
    }

    // ---------------------------------------------------------------- input
    static void keyDown(String k) {
        Audio.initMusic();
        if (trans != null) return;
        if (k.equals("m") && !state.equals("name")) { Audio.mute = !Audio.mute; return; }
        if (state.equals("name")) { if (k.equals("enter")) confirmName(); return; }
        if (state.equals("cut")) {
            if (k.equals("enter") || k.equals(" ")) cutNext();
            else if (k.equals("escape")) { Runnable cb = cut.cb; cut = null; cb.run(); }
            return;
        }
        if (state.equals("menu")) {
            if (k.equals("enter") || k.equals(" ") || k.equals("p")) playFlow();
            else if (k.equals("o")) openScreen("set");
            else if (k.equals("c")) openScreen("cred");
            else if (k.equals("b")) openScreen("book");
            return;
        }
        if (state.equals("heroes")) {
            if (k.equals("arrowleft")) cycle(-1);
            else if (k.equals("arrowright")) cycle(1);
            else if (k.equals("enter")) pickHero();
            else if (k.equals("escape")) toMenu();
            return;
        }
        if (state.equals("map")) {
            if (k.equals("enter")) startSel();
            else if (k.equals("arrowleft") || k.equals("arrowup")) mapSel = Math.max(0, mapSel - 1);
            else if (k.equals("arrowright") || k.equals("arrowdown")) mapSel = Math.min(Math.min(SV.prog - 1, 5), mapSel + 1);
            else if (k.equals("escape")) go(() -> { state = "heroes"; });
            else if (k.equals("s")) openScreen("shop");
            else if (k.equals("h")) openScreen("howto");
            return;
        }
        if (isUi()) {
            if (k.equals("escape")) go(() -> {
                state = ret.equals("map") ? "map" : "menu";
                save();
            });
            return;
        }
        if (k.equals("enter") || (k.equals(" ") && !state.equals("play"))) { act(); return; }
        if (k.equals(" ") && state.equals("play")) { thunderCast(); return; }
        if (k.equals("l")) {
            double nw = now() * 1000;
            if (nw - lastL < 700) { lastL = 0; cheat(); } else lastL = nw;
            return;
        }
        if (k.equals("q")) { useAbility(); return; }
        if (k.equals("p")) {
            if (state.equals("play")) state = "pause";
            else if (state.equals("pause")) state = "play";
        } else if (k.equals("escape")) {
            toMenu();
        } else {
            int i = "1234".indexOf(k), j = "abcd".indexOf(k);
            int n = i >= 0 ? i : j;
            if (k.length() != 1) n = -1;
            if (state.equals("perk")) pickPerk(n);
            else answer(n);
        }
    }

    static void nameTyped(char c) {
        if (!state.equals("name")) return;
        if (c == '\b') {
            if (nameInput.length() > 0) nameInput.setLength(nameInput.length() - 1);
        } else if ((c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z') || (c >= '0' && c <= '9') || c == '_' || c == ' ' || c == '-') {
            if (nameInput.length() < 12) nameInput.append(c);
        }
    }

    static boolean hit(Rc b, double x, double y) { return x >= b.x && x <= b.x + b.w && y >= b.y && y <= b.y + b.h; }

    static void pointerDown(double x, double y) {
        mx = x;
        my = y;
        Audio.initMusic();
        if (trans != null) return;
        if (state.equals("cut")) {
            if (hit(new Rc(840, 44, 100, 34), x, y)) { Runnable cb = cut.cb; cut = null; cb.run(); }
            else { snd(440, .08); cutNext(); }
            return;
        }
        if (state.equals("name")) {
            if (hit(new Rc(400, 332, 160, 50), x, y)) confirmName();
            return;
        }
        if (state.equals("menu")) {
            snd(440, .08);
            if (hit(MB[0], x, y)) playFlow();
            else if (hit(MB[1], x, y) || hit(GEAR, x, y)) openScreen("set");
            else if (hit(MB[2], x, y)) openScreen("cred");
            else if (hit(BOOKB, x, y)) openScreen("book");
            return;
        }
        if (state.equals("set")) {
            if (hit(BKB, x, y)) { go(() -> { state = "menu"; save(); }); return; }
            for (int i = 0; i < 3; i++) {
                double[] b = BARS[i];
                if (y > b[1] - 8 && y < b[1] + b[3] + 8 && x > BX - 30 && x < BX + BW + 30) {
                    drag = i;
                    setBar(i, x);
                    drag = i;
                    return;
                }
            }
            if (hit(TG[0], x, y)) { SV.optShake ^= 1; save(); }
            else if (hit(TG[1], x, y)) { SV.optWeather ^= 1; save(); }
            return;
        }
        if (state.equals("cred")) { if (hit(BKB, x, y)) toMenu(); return; }
        if (state.equals("heroes")) {
            if (hit(AL, x, y)) cycle(-1);
            else if (hit(AR, x, y)) cycle(1);
            else if (hit(PB, x, y)) pickHero();
            else if (hit(BKB, x, y)) toMenu();
            return;
        }
        if (state.equals("map")) {
            if (hit(BKB, x, y)) go(() -> { state = "heroes"; });
            else if (hit(MP[0], x, y)) startSel();
            else if (hit(MP[1], x, y)) openScreen("shop");
            else if (hit(MP[2], x, y)) openScreen("howto");
            else if (hit(ENB, x, y)) go(Game::startEndless);
            else if (SV.cs.contains("c" + mapSel) && hit(RPB, x, y)) replay("c" + mapSel);
            else for (int i = 0; i < NODES.length; i++) {
                double[] p = NODES[i];
                if (i < SV.prog && Math.hypot(x - p[0], y - p[1]) < 18) { mapSel = i; snd(520, .08, "triangle"); }
            }
            return;
        }
        if (state.equals("shop")) {
            if (hit(BKB, x, y)) go(() -> { state = ret; save(); });
            else for (int i = 0; i < Data.ITEMS.length; i++) if (hit(shopc(i), x, y)) shopClick(i);
            return;
        }
        if (state.equals("howto")) { if (hit(BKB, x, y)) go(() -> { state = ret; }); return; }
        if (state.equals("book")) {
            if (hit(BKB, x, y)) go(() -> { state = ret; });
            else for (int i = 0; i < Data.CRN.length; i++) if (hit(bcard(i), x, y)) { selBook = i; snd(400, .06, "triangle"); }
            return;
        }
        if (state.equals("perk")) {
            for (int i = 0; i < 3; i++) if (hit(perkc(i), x, y)) pickPerk(i);
            return;
        }
        if (state.equals("play") && ban <= 0) {
            if (hit(new Rc(12, 100, 52, 52), x, y)) { useAbility(); return; }
            for (int i = 0; i < 4; i++) if (hit(new Rc(12 + i * 236, 468, 224, 60), x, y)) answer(i);
            return;
        }
        act();
    }

    static void pointerMove(double x, double y) {
        mx = x;
        my = y;
        if (drag != -1 && state.equals("set")) setBar(drag, mx);
    }

    static void pointerUp() {
        if (drag != -1) { drag = -1; save(); }
    }

    static void hidden() {
        save();
        if (state.equals("play")) state = "pause";
    }

    // ---------------------------------------------------------------- loop
    static double last = -1;

    static void loop() {
        double ts = now() * 1000;
        double dt = last < 0 ? .05 : Math.min(.05, (ts - last) / 1000);
        last = ts;
        transUpd(dt);
        Audio.musicTick(isUi());
        if (state.equals("play") && trans == null) upd(dt);
        misc(dt);
        Render.draw();
    }

    // ---------------------------------------------------------------- startup
    static BufferedImage load(String name) throws Exception {
        try (java.io.InputStream in = Game.class.getResourceAsStream("res/img/" + name + ".png")) {
            BufferedImage src = ImageIO.read(in);
            BufferedImage out = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D gg = out.createGraphics();
            gg.drawImage(src, 0, 0, null);
            gg.dispose();
            return out;
        }
    }

    static void init() throws Exception {
        SV.load();
        best = SV.best;
        for (String n : Data.CRN) IM.put(n, load("spr_" + n));
        IM.put("Nuno", load("spr_Nuno"));
        IM.put("Maligno", load("spr_Maligno"));
        for (String k : new String[]{"menu", "set", "hero", "cred", "plain", "map", "stone"}) IM.put(k, load(k));
        for (String h : Data.HN) IM.put("hero_" + h, load("hero_" + h));
        QP = buildQ();
        g.smoothing = false;
        Render.init();
        Timer gen = new Timer(420, e -> {
            if (!Audio.acReady || Audio.mute || state.equals("pause") || (Audio.musReady && isUi())) return;
            int mp = (state.equals("play") || state.equals("talk") || state.equals("perk") || state.equals("cut")) ? gl % 3 : 0;
            boolean boss = false;
            if (state.equals("play")) for (Mon m : mons) if (m.boss) boss = true;
            double k = boss ? 1.5 : 1;
            double n = Data.NM[mp][mi++ % 8] * k;
            Audio.musMode = true;
            snd(n, .45, "triangle", .03);
            if (mi % 2 == 0) snd(n / 2, .6, "sine", .045);
            Audio.musMode = false;
        });
        gen.start();
    }
}
