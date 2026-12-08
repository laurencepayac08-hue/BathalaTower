package bathalatower;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Static game content, read from res/data.json (taken from the original game). */
final class Data {
    static final class Cr { String l, d, e, x; int p; }
    static final class Hero { String n, k, ab, en; int cd; String[] t; }
    static final class Item { String id, n, d; int c; }
    /** One cutscene shot (the JS S(...) objects). */
    static final class Shot {
        int g;
        String who, text, fx = "";
        double[] h, n, m, c;
        boolean k;
        String[] ti;
        double auto;
    }
    static final class Lc { String w; int lt; double fog; }
    static final class Sc { int[] top, hor, far, near; double[] sunN; String sunC; int st; String k; }

    static String[] NORMS, MINI, MAJOR, MAPN, LVN, BOSSL6, HN, PLACES, UPD, INFO, HOW, TM, TH, TS, GT;
    static LinkedHashMap<String, Cr> CR = new LinkedHashMap<>();
    static String[] CRN;
    static Hero[] HERO;
    static Item[] ITEMS;
    static String[][][] QT;
    static String[][] QF, LINTRO;
    static List<Object> WORDS, SYM, FOOD, LAND, FEST, EVT, PPL, DEI;
    static Map<String, String> SPK = new LinkedHashMap<>();
    static double[][] NM;
    static Lc[] LC;
    static Sc[] SC;
    static Map<String, Shot[]> CUTS = new LinkedHashMap<>();

    static String[] strs(Object o) {
        List<Object> l = Json.list(o);
        String[] r = new String[l.size()];
        for (int i = 0; i < r.length; i++) r[i] = Json.str(l.get(i));
        return r;
    }

    static double[] dbls(Object o) {
        if (!(o instanceof List)) return null;
        List<Object> l = Json.list(o);
        double[] r = new double[l.size()];
        for (int i = 0; i < r.length; i++) r[i] = Json.num(l.get(i), 0);
        return r;
    }

    static int[] ints(Object o) {
        double[] d = dbls(o);
        int[] r = new int[d.length];
        for (int i = 0; i < r.length; i++) r[i] = (int) d[i];
        return r;
    }

    private static Shot shot(Object o) {
        Map<String, Object> m = Json.map(o);
        Shot s = new Shot();
        s.g = (int) Json.num(m.get("g"), 0);
        List<Object> t = Json.list(m.get("t"));
        s.who = Json.str(t.get(0));
        s.text = Json.str(t.get(1));
        if (m.containsKey("fx")) s.fx = Json.str(m.get("fx"));
        s.h = dbls(m.get("h"));
        s.n = dbls(m.get("n"));
        s.m = dbls(m.get("m"));
        s.c = dbls(m.get("c"));
        s.k = m.containsKey("k");
        if (m.containsKey("ti")) s.ti = strs(m.get("ti"));
        s.auto = Json.num(m.get("auto"), 0);
        return s;
    }

    static {
        String txt;
        try (InputStream in = Data.class.getResourceAsStream("res/data.json")) {
            txt = new String(in.readAllBytes(), StandardCharsets.UTF_8);
        } catch (Exception e) {
            throw new RuntimeException("data.json missing", e);
        }
        Map<String, Object> d = Json.map(Json.parse(txt));
        NORMS = strs(d.get("NORMS")); MINI = strs(d.get("MINI")); MAJOR = strs(d.get("MAJOR"));
        MAPN = strs(d.get("MAPN")); LVN = strs(d.get("LVN")); BOSSL6 = strs(d.get("BOSSL6"));
        HN = strs(d.get("HN")); PLACES = strs(d.get("PLACES")); UPD = strs(d.get("UPD"));
        INFO = strs(d.get("INFO")); HOW = strs(d.get("HOW")); TM = strs(d.get("TM"));
        TH = strs(d.get("TH")); TS = strs(d.get("TS")); GT = strs(d.get("GT"));
        for (Map.Entry<String, Object> e : Json.map(d.get("CR")).entrySet()) {
            Map<String, Object> m = Json.map(e.getValue());
            Cr c = new Cr();
            c.l = Json.str(m.get("l")); c.d = Json.str(m.get("d")); c.e = Json.str(m.get("e")); c.x = Json.str(m.get("x"));
            c.p = (int) Json.num(m.get("p"), 0);
            CR.put(e.getKey(), c);
        }
        CRN = CR.keySet().toArray(new String[0]);
        List<Object> hl = Json.list(d.get("HERO"));
        HERO = new Hero[hl.size()];
        for (int i = 0; i < HERO.length; i++) {
            Map<String, Object> m = Json.map(hl.get(i));
            Hero h = new Hero();
            h.n = Json.str(m.get("n")); h.k = Json.str(m.get("k")); h.ab = Json.str(m.get("ab")); h.en = Json.str(m.get("en"));
            h.cd = (int) Json.num(m.get("cd"), 0); h.t = strs(m.get("t"));
            HERO[i] = h;
        }
        List<Object> il = Json.list(d.get("ITEMS"));
        ITEMS = new Item[il.size()];
        for (int i = 0; i < ITEMS.length; i++) {
            Map<String, Object> m = Json.map(il.get(i));
            Item it = new Item();
            it.id = Json.str(m.get("id")); it.n = Json.str(m.get("n")); it.d = Json.str(m.get("d")); it.c = (int) Json.num(m.get("c"), 0);
            ITEMS[i] = it;
        }
        List<Object> qt = Json.list(d.get("QT"));
        QT = new String[qt.size()][][];
        for (int t = 0; t < QT.length; t++) {
            List<Object> rows = Json.list(qt.get(t));
            QT[t] = new String[rows.size()][];
            for (int i = 0; i < rows.size(); i++) QT[t][i] = strs(rows.get(i));
        }
        List<Object> qf = Json.list(d.get("QF"));
        QF = new String[qf.size()][];
        for (int t = 0; t < QF.length; t++) QF[t] = strs(qf.get(t));
        List<Object> li = Json.list(d.get("LINTRO"));
        LINTRO = new String[li.size()][];
        for (int i = 0; i < LINTRO.length; i++) LINTRO[i] = strs(li.get(i));
        WORDS = Json.list(d.get("WORDS")); SYM = Json.list(d.get("SYM")); FOOD = Json.list(d.get("FOOD"));
        LAND = Json.list(d.get("LAND")); FEST = Json.list(d.get("FEST")); EVT = Json.list(d.get("EVT"));
        PPL = Json.list(d.get("PPL")); DEI = Json.list(d.get("DEI"));
        for (Map.Entry<String, Object> e : Json.map(d.get("SPK")).entrySet()) SPK.put(e.getKey(), Json.str(e.getValue()));
        List<Object> nm = Json.list(d.get("NM"));
        NM = new double[nm.size()][];
        for (int i = 0; i < NM.length; i++) NM[i] = dbls(nm.get(i));
        List<Object> lc = Json.list(d.get("LC"));
        LC = new Lc[lc.size()];
        for (int i = 0; i < LC.length; i++) {
            Map<String, Object> m = Json.map(lc.get(i));
            Lc c = new Lc();
            c.w = Json.str(m.get("w")); c.lt = (int) Json.num(m.get("lt"), 0); c.fog = Json.num(m.get("fog"), 0);
            LC[i] = c;
        }
        List<Object> sc = Json.list(d.get("SC"));
        SC = new Sc[sc.size()];
        for (int i = 0; i < SC.length; i++) {
            Map<String, Object> m = Json.map(sc.get(i));
            Sc s = new Sc();
            s.top = ints(m.get("top")); s.hor = ints(m.get("hor")); s.far = ints(m.get("far")); s.near = ints(m.get("near"));
            List<Object> sun = Json.list(m.get("sun"));
            s.sunN = new double[]{Json.num(sun.get(0), 0), Json.num(sun.get(1), 0), Json.num(sun.get(2), 0)};
            s.sunC = Json.str(sun.get(3));
            s.st = (int) Json.num(m.get("st"), 0);
            s.k = Json.str(m.get("k"));
            SC[i] = s;
        }
        for (Map.Entry<String, Object> e : Json.map(d.get("CUTS")).entrySet()) {
            List<Object> l = Json.list(e.getValue());
            Shot[] arr = new Shot[l.size()];
            for (int i = 0; i < arr.length; i++) arr[i] = shot(l.get(i));
            CUTS.put(e.getKey(), arr);
        }
        List<Object> pro = Json.list(d.get("PRO"));
        Shot[] pa = new Shot[pro.size()];
        for (int i = 0; i < pa.length; i++) pa[i] = shot(pro.get(i));
        CUTS.put("pro", pa);
    }
}
