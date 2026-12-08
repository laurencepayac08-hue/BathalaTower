package bathalatower;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** The save data (the JS SV object). Stored as JSON in the user's home folder. */
final class SV {
    static String name = "";
    static int coins = 0;
    static Set<String> owned = new LinkedHashSet<>();
    static List<String> eq = new ArrayList<>();
    static int prog = 1;
    static int heroCls = 0;
    /** creature name to {seen, killed, drops} */
    static Map<String, int[]> book = new LinkedHashMap<>();
    static Set<String> cs = new LinkedHashSet<>();
    static int optShake = 1, optWeather = 1;
    static int best = 0;
    static Set<String> seenQ = new LinkedHashSet<>();

    private static File file() {
        File dir = new File(System.getProperty("user.home"), ".bathala_tower");
        dir.mkdirs();
        return new File(dir, "bathalaSave2.json");
    }

    static void load() {
        try {
            File f = file();
            if (!f.exists()) return;
            Map<String, Object> o = Json.map(Json.parse(new String(Files.readAllBytes(f.toPath()), StandardCharsets.UTF_8)));
            if (o.containsKey("name")) name = Json.str(o.get("name"));
            coins = (int) Json.num(o.get("coins"), coins);
            owned = new LinkedHashSet<>(Json.map(o.get("owned")).keySet());
            eq = new ArrayList<>();
            for (Object x : Json.list(o.get("eq"))) eq.add(Json.str(x));
            prog = (int) Json.num(o.get("prog"), prog);
            heroCls = (int) Json.num(Json.map(o.get("hero")).get("cls"), 0);
            book = new LinkedHashMap<>();
            for (Map.Entry<String, Object> e : Json.map(o.get("book")).entrySet()) {
                Map<String, Object> b = Json.map(e.getValue());
                book.put(e.getKey(), new int[]{(int) Json.num(b.get("s"), 0), (int) Json.num(b.get("k"), 0), (int) Json.num(b.get("d"), 0)});
            }
            cs = new LinkedHashSet<>(Json.map(o.get("cs")).keySet());
            Map<String, Object> vol = Json.map(o.get("vol"));
            Audio.volM = Json.num(vol.get("m"), Audio.volM);
            Audio.volMu = Json.num(vol.get("mu"), Audio.volMu);
            Audio.volSf = Json.num(vol.get("sf"), Audio.volSf);
            Map<String, Object> opt = Json.map(o.get("opt"));
            optShake = (int) Json.num(opt.get("shake"), 1);
            optWeather = (int) Json.num(opt.get("weather"), 1);
            best = (int) Json.num(o.get("best"), 0);
            seenQ = new LinkedHashSet<>(Json.map(o.get("seenQ")).keySet());
        } catch (Exception e) {
            // a broken save file is ignored, defaults stay
        }
    }

    private static Map<String, Object> flags(Set<String> s) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (String k : s) m.put(k, 1);
        return m;
    }

    static void save() {
        try {
            Map<String, Object> o = new LinkedHashMap<>();
            o.put("name", name);
            o.put("coins", coins);
            o.put("owned", flags(owned));
            o.put("eq", new ArrayList<Object>(eq));
            o.put("prog", prog);
            Map<String, Object> hero = new LinkedHashMap<>();
            hero.put("cls", heroCls);
            o.put("hero", hero);
            Map<String, Object> bk = new LinkedHashMap<>();
            for (Map.Entry<String, int[]> e : book.entrySet()) {
                Map<String, Object> b = new LinkedHashMap<>();
                b.put("s", e.getValue()[0]);
                b.put("k", e.getValue()[1]);
                b.put("d", e.getValue()[2]);
                bk.put(e.getKey(), b);
            }
            o.put("book", bk);
            o.put("cs", flags(cs));
            Map<String, Object> vol = new LinkedHashMap<>();
            vol.put("m", Audio.volM);
            vol.put("mu", Audio.volMu);
            vol.put("sf", Audio.volSf);
            o.put("vol", vol);
            Map<String, Object> opt = new LinkedHashMap<>();
            opt.put("shake", optShake);
            opt.put("weather", optWeather);
            o.put("opt", opt);
            o.put("best", best);
            o.put("seenQ", flags(seenQ));
            Files.write(file().toPath(), Json.write(o).getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            // saving is best effort, like the localStorage try/catch
        }
    }
}
