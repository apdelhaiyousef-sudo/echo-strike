package com.yousef.echostrike.core;

import java.util.Random;

/** Small offline synthesis toolkit. Every sound in the game is built from these. */
public final class Synth {
    public static final int RATE = 44100;

    private Synth() {}

    public static int frames(double seconds) { return (int) Math.round(seconds * RATE); }

    /** Deterministic white noise so a given sound is identical on every run. */
    public static float[] noise(double seconds, long seed) {
        int n = frames(seconds);
        float[] b = new float[n];
        Random r = new Random(seed);
        for (int i = 0; i < n; i++) b[i] = (float) (r.nextDouble() * 2.0 - 1.0);
        return b;
    }

    /** Sine/triangle/saw tone with a linear attack and exponential decay envelope. */
    public static float[] tone(double freq, double seconds, int wave, double amp, double attack) {
        int n = frames(seconds);
        float[] b = new float[n];
        int atk = Math.max(1, (int) (attack * RATE));
        double phase = 0;
        for (int i = 0; i < n; i++) {
            phase += freq / RATE;
            if (phase >= 1) phase -= 1;
            double s;
            if (wave == 1) s = 2 * Math.abs(2 * phase - 1) - 1;        // triangle
            else if (wave == 2) s = 2 * phase - 1;                      // saw
            else if (wave == 3) s = Math.sin(2 * Math.PI * phase) >= 0 ? 1 : -1; // square
            else s = Math.sin(2 * Math.PI * phase);                     // sine
            double env = i < atk ? (double) i / atk : Math.exp(-4.0 * (i - atk) / Math.max(1, n - atk));
            b[i] = (float) (s * env * amp);
        }
        return b;
    }

    /** Tone whose pitch slides from f0 to f1. */
    public static float[] sweep(double f0, double f1, double seconds, int wave, double amp) {
        int n = frames(seconds);
        float[] b = new float[n];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = (double) i / n;
            double f = f0 + (f1 - f0) * t;
            phase += f / RATE;
            if (phase >= 1) phase -= 1;
            double s = wave == 2 ? 2 * phase - 1 : Math.sin(2 * Math.PI * phase);
            double env = Math.exp(-3.2 * t);
            b[i] = (float) (s * env * amp);
        }
        return b;
    }

    /** Low sine thump, the body of an explosion or a heavy footstep. */
    public static float[] thump(double f0, double f1, double seconds, double amp) {
        int n = frames(seconds);
        float[] b = new float[n];
        double phase = 0;
        for (int i = 0; i < n; i++) {
            double t = (double) i / n;
            double f = f0 + (f1 - f0) * t;
            phase += f / RATE;
            if (phase >= 1) phase -= 1;
            b[i] = (float) (Math.sin(2 * Math.PI * phase) * Math.exp(-5.0 * t) * amp);
        }
        return b;
    }

    public static float[] silence(double seconds) { return new float[frames(seconds)]; }

    /** One-pole low pass; used both to build sounds and to muffle distant emitters. */
    public static float[] lowpass(float[] x, double cutoffHz) {
        float[] y = new float[x.length];
        double a = Math.exp(-2 * Math.PI * cutoffHz / RATE);
        double prev = 0;
        for (int i = 0; i < x.length; i++) {
            prev = (1 - a) * x[i] + a * prev;
            y[i] = (float) prev;
        }
        return y;
    }

    public static float[] highpass(float[] x, double cutoffHz) {
        float[] y = new float[x.length];
        double a = Math.exp(-2 * Math.PI * cutoffHz / RATE);
        double prevIn = 0, prevOut = 0;
        for (int i = 0; i < x.length; i++) {
            prevOut = a * (prevOut + x[i] - prevIn);
            prevIn = x[i];
            y[i] = (float) prevOut;
        }
        return y;
    }

    public static float[] gain(float[] x, double g) {
        float[] y = new float[x.length];
        for (int i = 0; i < x.length; i++) y[i] = (float) (x[i] * g);
        return y;
    }

    /** Fade the first and last few ms so a looping buffer never clicks. */
    public static float[] defade(float[] x, double seconds) {
        int n = Math.min(x.length / 2, frames(seconds));
        for (int i = 0; i < n; i++) {
            float k = (float) i / n;
            x[i] *= k;
            x[x.length - 1 - i] *= k;
        }
        return x;
    }

    /** Mix b into a starting at offset frames, clipping the tail to a's length. */
    public static float[] add(float[] a, float[] b, int offset) {
        for (int i = 0; i < b.length; i++) {
            int j = i + offset;
            if (j < 0) continue;
            if (j >= a.length) break;
            a[j] += b[i];
        }
        return a;
    }

    public static float[] concat(float[]... parts) {
        int n = 0;
        for (float[] p : parts) n += p.length;
        float[] out = new float[n];
        int o = 0;
        for (float[] p : parts) {
            System.arraycopy(p, 0, out, o, p.length);
            o += p.length;
        }
        return out;
    }

    public static float[] scaleTo(float[] x, double peak) {
        double max = 0;
        for (float v : x) max = Math.max(max, Math.abs(v));
        if (max < 1e-6) return x;
        return gain(x, peak / max);
    }

    /** Ring modulate: gives metallic, mechanical character. */
    public static float[] ring(float[] x, double freq, double depth) {
        float[] y = new float[x.length];
        for (int i = 0; i < x.length; i++) {
            double m = Math.sin(2 * Math.PI * freq * i / RATE);
            y[i] = (float) (x[i] * (1 - depth + depth * m));
        }
        return y;
    }

    /** Amplitude tremolo, used for the drone's wobble. */
    public static float[] tremolo(float[] x, double freq, double depth) {
        float[] y = new float[x.length];
        for (int i = 0; i < x.length; i++) {
            double m = 0.5 + 0.5 * Math.sin(2 * Math.PI * freq * i / RATE);
            y[i] = (float) (x[i] * (1 - depth + depth * m));
        }
        return y;
    }
}
