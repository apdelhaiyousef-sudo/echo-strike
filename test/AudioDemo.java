import com.yousef.echostrike.core.*;
import java.io.*;

/** Renders 9 seconds of the real engine to a WAV so the audio can be checked outside Android. */
public class AudioDemo {
    public static void main(String[] a) throws Exception {
        SoundBank bank = new SoundBank();
        AudioScene scene = new AudioScene(4, 24);
        Mixer mixer = new Mixer(4, 24);
        Emitter drone = scene.emitters[0];
        drone.sound = bank.droneLoop;
        drone.active = true;
        drone.volume = 1f;

        int rate = Synth.RATE;
        double seconds = 9.0;
        int total = (int) (rate * seconds);
        float[] out = new float[1024 * 2];
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        DataOutputStream dos = new DataOutputStream(bos);

        double[] leftE = new double[9], rightE = new double[9];
        for (int done = 0; done < total; done += 1024) {
            double t = (double) done / rate;
            // the drone walks from far left, past the front, to the right
            double sweep = Math.min(1.0, t / 5.0);
            double ang = Math.PI * sweep - Math.PI / 2;
            drone.x = (float) (Math.sin(ang) * 9);
            drone.z = (float) (Math.cos(ang) * 9);
            if (t > 5.0 && t < 5.02) scene.play(bank.pistolShot, 0, 0, 1f);
            if (t > 6.0 && t < 6.02) scene.play(bank.bruteStep, 6, 2, 1f);
            if (t > 6.8 && t < 6.82) scene.play(bank.stalkerTick, -5, 0, 1f);
            if (t > 7.4 && t < 7.42) scene.play(bank.rifleShot, 0, 0, 1f);
            if (t > 8.0 && t < 8.02) scene.play(bank.killSound, 0, 4, 1f);

            mixer.mix(out, 1024, scene);
            int sec = (int) Math.min(8, t);
            for (int i = 0; i < out.length; i += 2) {
                leftE[sec] += out[i] * out[i];
                rightE[sec] += out[i + 1] * out[i + 1];
                short l = (short) (Math.max(-1f, Math.min(1f, out[i])) * 32000);
                short r = (short) (Math.max(-1f, Math.min(1f, out[i + 1])) * 32000);
                dos.writeShort(Short.reverseBytes(l));
                dos.writeShort(Short.reverseBytes(r));
            }
        }
        byte[] pcm = bos.toByteArray();
        float peak = 0f;
        for (int i = 0; i < pcm.length; i += 2) {
            int v = (short) ((pcm[i] & 0xff) | (pcm[i + 1] << 8));
            peak = Math.max(peak, Math.abs(v));
        }
        float k = peak > 0 ? (0.9f * 32767f) / peak : 1f;
        for (int i = 0; i < pcm.length; i += 2) {
            int v = (short) ((pcm[i] & 0xff) | (pcm[i + 1] << 8));
            int s2 = (int) (v * k);
            if (s2 > 32767) s2 = 32767;
            if (s2 < -32768) s2 = -32768;
            pcm[i] = (byte) (s2 & 0xff);
            pcm[i + 1] = (byte) ((s2 >> 8) & 0xff);
        }
        System.out.println("demo peak gain applied: " + String.format("%.2f", k));
        File f = new File("/downloads/echo-strike-audio-demo.wav");
        DataOutputStream w = new DataOutputStream(new FileOutputStream(f));
        w.writeBytes("RIFF");
        writeLE(w, 36 + pcm.length);
        w.writeBytes("WAVEfmt ");
        writeLE(w, 16);
        writeLE16(w, 1);            // PCM
        writeLE16(w, 2);            // stereo
        writeLE(w, rate);
        writeLE(w, rate * 4);       // byte rate
        writeLE16(w, 4);            // block align
        writeLE16(w, 16);           // bits per sample
        w.writeBytes("data");
        writeLE(w, pcm.length);
        w.write(pcm);
        w.close();

        System.out.println("wrote " + f + "  " + f.length() + " bytes");
        for (int s = 0; s < 9; s++) {
            double l = Math.sqrt(leftE[s] / (rate)), r = Math.sqrt(rightE[s] / (rate));
            System.out.printf("second %d: left %.3f  right %.3f  %s%n", s, l, r,
                    l > r * 1.3 ? "LEFT" : r > l * 1.3 ? "RIGHT" : "centred");
        }
    }

    static void writeLE16(DataOutputStream d, int v) throws IOException {
        d.write(v & 0xff);
        d.write((v >> 8) & 0xff);
    }

    static void writeLE(DataOutputStream d, int v) throws IOException {
        d.write(v & 0xff);
        d.write((v >> 8) & 0xff);
        d.write((v >> 16) & 0xff);
        d.write((v >> 24) & 0xff);
    }
}
