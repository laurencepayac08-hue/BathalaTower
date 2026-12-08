package bathalatower;

import java.awt.Font;
import java.awt.font.TextAttribute;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;

/** Loads the three game fonts (Tomorrow, Press Start 2P, Orbitron) from the resources folder. */
final class Fonts {
    static final int FB = 0, FP = 1, FO = 2;
    private static Font tomorrowR, tomorrowB, orbitronB, pressR;
    private static final Map<String, Font> cache = new HashMap<>();

    static {
        tomorrowR = load("Tomorrow-Regular.ttf");
        tomorrowB = load("Tomorrow-Bold.ttf");
        orbitronB = load("Orbitron-Bold.ttf");
        pressR = load("PressStart2P-Regular.ttf");
    }

    private static Font load(String name) {
        try (InputStream in = Fonts.class.getResourceAsStream("res/font/" + name)) {
            if (in != null) return Font.createFont(Font.TRUETYPE_FONT, in);
        } catch (Exception e) {
            // fall through to the fallback font
        }
        return new Font(Font.MONOSPACED, Font.BOLD, 12);
    }

    static Font get(String weight, double size, int fam) {
        boolean bold = !"normal".equals(weight);
        String key = fam + (bold ? "b" : "n") + size;
        Font f = cache.get(key);
        if (f != null) return f;
        Font base;
        if (fam == FP) base = pressR;
        else if (fam == FO) base = orbitronB;
        else base = bold ? tomorrowB : tomorrowR;
        Map<TextAttribute, Object> a = new HashMap<>();
        a.put(TextAttribute.SIZE, (float) size);
        a.put(TextAttribute.KERNING, TextAttribute.KERNING_ON);
        f = base.deriveFont(a);
        cache.put(key, f);
        return f;
    }
}
