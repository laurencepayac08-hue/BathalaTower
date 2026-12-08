package bathalatower;

import java.io.BufferedInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Arrays;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.SourceDataLine;

/**
 * Sound engine. The game synthesises every effect the same way the web version does
 * (oscillator or noise, optional biquad filter, exponential gain fall) and mixes them
 * on one audio thread. The menu song loops from a WAV file.
 */
final class Audio {
    static final int SR = 44100;

    // volume sliders (the JS VOL object)
    static double volM = .8, volMu = .5, volSf = .8;
    static boolean mute = false;
    static boolean musMode = false;
    /** True once the first sound was requested, like the JS AudioContext. */
    static boolean acReady = false;

    static double vk() {
        return volM * (musMode ? volMu : volSf);
    }

    // ---- mixer ----
    private static final class Voice {
        float[] d;
        int pos;
    }

    private static final ArrayList<Voice> voices = new ArrayList<>();
    private static SourceDataLine line;
    private static boolean lineFailed = false;

    static void ctx() {
        if (acReady) return;
        acReady = true;
        try {
            AudioFormat fmt = new AudioFormat(SR, 16, 2, true, false);
            line = AudioSystem.getSourceDataLine(fmt);
            line.open(fmt, 3072 * 4);
            line.start();
            Thread t = new Thread(Audio::run, "audio-mixer");
            t.setDaemon(true);
            t.start();
        } catch (Throwable e) {
            line = null;
            lineFailed = true;
        }
    }

    private static void addVoice(float[] d) {
        if (lineFailed || line == null) return;
        Voice v = new Voice();
        v.d = d;
        synchronized (voices) {
            if (voices.size() > 64) voices.remove(0);
            voices.add(v);
        }
    }

    // ---- music state ----
    static volatile boolean musReady = false;
    private static boolean mLoad = false;
    private static short[] mus;
    private static int musRate = 32000;
    private static volatile boolean mSrc = false;
    private static volatile double mGain = 0;
    private static double musPos = 0;

    private static void run() {
        final int F = 512;
        float[] mix = new float[F];
        byte[] buf = new byte[F * 4];
        double lastGain = 0;
        while (true) {
            Arrays.fill(mix, 0f);
            synchronized (voices) {
                for (int vi = voices.size() - 1; vi >= 0; vi--) {
                    Voice v = voices.get(vi);
                    int n = Math.min(F, v.d.length - v.pos);
                    for (int i = 0; i < n; i++) mix[i] += v.d[v.pos + i];
                    v.pos += n;
                    if (v.pos >= v.d.length) voices.remove(vi);
                }
            }
            short[] m = mus;
            if (mSrc && m != null) {
                double g1 = mGain;
                double step = musRate / (double) SR;
                for (int i = 0; i < F; i++) {
                    double gg = lastGain + (g1 - lastGain) * (i + 1) / F;
                    int i0 = (int) musPos;
                    int i1 = i0 + 1 >= m.length ? 0 : i0 + 1;
                    double fr = musPos - i0;
                    double s = (m[i0] * (1 - fr) + m[i1] * fr) / 32768.0;
                    mix[i] += (float) (s * gg);
                    musPos += step;
                    if (musPos >= m.length) musPos -= m.length;
                }
                lastGain = g1;
            } else {
                lastGain = mSrc ? mGain : 0;
            }
            for (int i = 0; i < F; i++) {
                float x = mix[i];
                if (x > 1f) x = 1f;
                else if (x < -1f) x = -1f;
                short s = (short) Math.round(x * 32767f);
                buf[i * 4] = (byte) (s & 255);
                buf[i * 4 + 1] = (byte) ((s >> 8) & 255);
                buf[i * 4 + 2] = (byte) (s & 255);
                buf[i * 4 + 3] = (byte) ((s >> 8) & 255);
            }
            try {
                line.write(buf, 0, buf.length);
            } catch (Throwable e) {
                return;
            }
        }
    }

    // ---- menu music ----
    static void initMusic() {
        if (mLoad) return;
        mLoad = true;
        try {
            ctx();
            Thread t = new Thread(() -> {
                try (InputStream raw = Audio.class.getResourceAsStream("res/audio/night_shade.wav");
                     AudioInputStream in = AudioSystem.getAudioInputStream(new BufferedInputStream(raw, 1 << 16))) {
                    AudioFormat f = in.getFormat();
                    int ch = f.getChannels();
                    long frames = in.getFrameLength();
                    short[] out = new short[(int) frames];
                    byte[] chunk = new byte[4096 * 2 * ch];
                    int w = 0;
                    int fs = 2 * ch;
                    int r;
                    while (w < out.length && (r = in.read(chunk, 0, chunk.length)) > 0) {
                        for (int p = 0; p + fs <= r && w < out.length; p += fs) {
                            out[w++] = (short) ((chunk[p] & 255) | (chunk[p + 1] << 8));
                        }
                    }
                    musRate = (int) f.getSampleRate();
                    mus = out;
                    musReady = true;
                } catch (Throwable e) {
                    mLoad = false;
                }
            }, "music-loader");
            t.setDaemon(true);
            t.start();
        } catch (Throwable e) {
            mLoad = false;
        }
    }

    static void musicTick(boolean uiState) {
        if (!acReady) return;
        boolean want = musReady && !mute && uiState;
        if (want && !mSrc) {
            mGain = 0;
            musPos = 0;
            mSrc = true;
        }
        if (mSrc) {
            double tgt = want ? volM * volMu * .9 : 0;
            mGain += (tgt - mGain) * .08;
            if (!want && mGain < .003) mSrc = false;
        }
    }

    // ---- synth ----
    private static final class Biquad {
        double b0, b1, b2, a1, a2, x1, x2, y1, y2;

        static Biquad make(String type, double f0, double q) {
            Biquad b = new Biquad();
            double w = 2 * Math.PI * f0 / SR, cs = Math.cos(w), sn = Math.sin(w);
            double a0, nb0, nb1, nb2, na1, na2;
            if (type.equals("bandpass")) {
                double al = sn / (2 * q);
                nb0 = al; nb1 = 0; nb2 = -al;
                a0 = 1 + al; na1 = -2 * cs; na2 = 1 - al;
            } else {
                double al = sn / (2 * Math.pow(10, q / 20));
                if (type.equals("highpass")) {
                    nb0 = (1 + cs) / 2; nb1 = -(1 + cs); nb2 = (1 + cs) / 2;
                } else {
                    nb0 = (1 - cs) / 2; nb1 = 1 - cs; nb2 = (1 - cs) / 2;
                }
                a0 = 1 + al; na1 = -2 * cs; na2 = 1 - al;
            }
            b.b0 = nb0 / a0; b.b1 = nb1 / a0; b.b2 = nb2 / a0; b.a1 = na1 / a0; b.a2 = na2 / a0;
            return b;
        }

        double process(double x) {
            double y = b0 * x + b1 * x1 + b2 * x2 - a1 * y1 - a2 * y2;
            x2 = x1; x1 = x; y2 = y1; y1 = y;
            return y;
        }
    }

    private static double blep(double t, double dt) {
        if (t < dt) {
            t /= dt;
            return t + t - t * t - 1;
        } else if (t > 1 - dt) {
            t = (t - 1) / dt;
            return t * t + t + t + 1;
        }
        return 0;
    }

    static void snd(double f, double d) { snd(f, d, "square", 0, 0, 0); }
    static void snd(double f, double d, String t) { snd(f, d, t, 0, 0, 0); }
    static void snd(double f, double d, String t, double v) { snd(f, d, t, v, 0, 0); }
    static void snd(double f, double d, String t, double v, double f2) { snd(f, d, t, v, f2, 0); }

    static void snd(double f, double d, String type, double v, double f2, double ff) {
        if (mute) return;
        try {
            ctx();
            if (type == null) type = "square";
            double vv = v == 0 ? .05 : v;
            double g0 = Math.max(.0002, vv * vk());
            int n = (int) Math.round(d * SR);
            if (n <= 0) return;
            float[] out = new float[n];
            Biquad bq = ff > 0 ? Biquad.make("lowpass", ff, 1) : null;
            double phase = 0;
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                double freq = f2 > 0 ? f * Math.pow(f2 / f, t / d) : f;
                double dt = freq / SR;
                double s;
                switch (type) {
                    case "sine":
                        s = Math.sin(2 * Math.PI * phase);
                        break;
                    case "triangle":
                        s = 4 * Math.abs(phase - Math.floor(phase + .5)) - 1;
                        s = -s;
                        break;
                    case "sawtooth":
                        s = 2 * phase - 1 - blep(phase, dt);
                        break;
                    default:
                        s = (phase < .5 ? 1 : -1) + blep(phase, dt) - blep((phase + .5) % 1.0, dt);
                }
                if (bq != null) s = bq.process(s);
                out[i] = (float) (s * g0 * Math.pow(.001 / g0, t / d));
                phase += dt;
                if (phase >= 1) phase -= 1;
            }
            addVoice(out);
        } catch (Throwable e) {
            // ignore audio failures
        }
    }

    static void noise(double d, double ff, double v) { noise(d, ff, v, "lowpass"); }

    static void noise(double d, double ff, double v, String type) {
        if (mute) return;
        try {
            ctx();
            int n = (int) (SR * d);
            if (n <= 0) return;
            double g0 = Math.max(.0002, v * vk());
            Biquad bq = Biquad.make(type == null ? "lowpass" : type, ff, 1);
            float[] out = new float[n];
            for (int i = 0; i < n; i++) {
                double t = i / (double) SR;
                double s = bq.process(Math.random() * 2 - 1);
                out[i] = (float) (s * g0 * Math.pow(.001 / g0, t / d));
            }
            addVoice(out);
        } catch (Throwable e) {
            // ignore audio failures
        }
    }
}
