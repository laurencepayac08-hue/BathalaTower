package bathalatower;

import java.awt.image.BufferedImage;
import java.awt.image.DataBufferInt;
import java.util.IdentityHashMap;
import java.util.HashMap;
import java.util.Map;

/** Emulates the CSS filter() functions the game uses on canvas draws. */
final class Filters {
    private static final Map<BufferedImage, Map<String, BufferedImage>> cache = new IdentityHashMap<>();

    static BufferedImage apply(BufferedImage src, String spec) {
        Map<String, BufferedImage> m = cache.computeIfAbsent(src, k -> new HashMap<>());
        BufferedImage r = m.get(spec);
        if (r == null) {
            r = run(src, spec);
            m.put(spec, r);
        }
        return r;
    }

    private static BufferedImage run(BufferedImage src, String spec) {
        int w = src.getWidth(), h = src.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        int[] in = src.getRGB(0, 0, w, h, null, 0, w);
        // parse "name(arg) name(arg)"
        java.util.List<String> names = new java.util.ArrayList<>();
        java.util.List<Double> args = new java.util.ArrayList<>();
        java.util.regex.Matcher mt = java.util.regex.Pattern.compile("([a-z\\-]+)\\(([^)]*)\\)").matcher(spec);
        while (mt.find()) {
            names.add(mt.group(1));
            String a = mt.group(2).trim();
            double v = Double.parseDouble(a.replace("deg", ""));
            args.add(v);
        }
        for (int i = 0; i < in.length; i++) {
            int p = in[i];
            double a = (p >>> 24) / 255.0, r = ((p >> 16) & 255) / 255.0, g = ((p >> 8) & 255) / 255.0, b = (p & 255) / 255.0;
            for (int k = 0; k < names.size(); k++) {
                String n = names.get(k);
                double v = args.get(k);
                if (n.equals("brightness")) {
                    r = clamp(r * v); g = clamp(g * v); b = clamp(b * v);
                } else if (n.equals("opacity")) {
                    a = clamp(a * v);
                } else if (n.equals("saturate")) {
                    double nr = (0.213 + 0.787 * v) * r + (0.715 - 0.715 * v) * g + (0.072 - 0.072 * v) * b;
                    double ng = (0.213 - 0.213 * v) * r + (0.715 + 0.285 * v) * g + (0.072 - 0.072 * v) * b;
                    double nb = (0.213 - 0.213 * v) * r + (0.715 - 0.715 * v) * g + (0.072 + 0.928 * v) * b;
                    r = clamp(nr); g = clamp(ng); b = clamp(nb);
                } else if (n.equals("hue-rotate")) {
                    double rad = Math.toRadians(v), c = Math.cos(rad), s = Math.sin(rad);
                    double nr = (0.213 + c * 0.787 - s * 0.213) * r + (0.715 - c * 0.715 - s * 0.715) * g + (0.072 - c * 0.072 + s * 0.928) * b;
                    double ng = (0.213 - c * 0.213 + s * 0.143) * r + (0.715 + c * 0.285 + s * 0.140) * g + (0.072 - c * 0.072 - s * 0.283) * b;
                    double nb = (0.213 - c * 0.213 - s * 0.787) * r + (0.715 - c * 0.715 + s * 0.715) * g + (0.072 + c * 0.928 + s * 0.072) * b;
                    r = clamp(nr); g = clamp(ng); b = clamp(nb);
                }
            }
            in[i] = ((int) Math.round(a * 255) << 24) | ((int) Math.round(r * 255) << 16) | ((int) Math.round(g * 255) << 8) | (int) Math.round(b * 255);
        }
        out.setRGB(0, 0, w, h, in, 0, w);
        return out;
    }

    private static double clamp(double v) {
        return v < 0 ? 0 : v > 1 ? 1 : v;
    }
}
