import com.yousef.echostrike.core.*;

/**
 * A blind player: it only uses what the audio gives it, the stereo pan of the
 * nearest enemy and its loudness. If this can survive a few waves, the game is
 * actually playable by ear.
 */
public class BotTest {
    public static void main(String[] a) {
        SoundBank bank = new SoundBank();
        World w = new World(bank);
        w.start(false);
        double dt = 1.0 / 60;
        double t = 0;
        int reloads = 0, heals = 0, shots = 0;
        while (t < 420 && !w.over) {
            t += dt;
            // what the player hears: pan of the nearest enemy
            Enemy near = null;
            float best = Float.MAX_VALUE;
            for (Enemy e : w.enemies) {
                if (!e.alive) continue;
                float d = (float) Math.hypot(e.x - w.player.x, e.z - w.player.z);
                if (d < best) { best = d; near = e; }
            }
            float turn = 0, walk = 0;
            if (near != null) {
                float dx = near.x - w.player.x, dz = near.z - w.player.z;
                float d = (float) Math.hypot(dx, dz);
                float pan = (dx * (float) Math.cos(w.player.yaw) - dz * (float) Math.sin(w.player.yaw)) / Math.max(0.01f, d);
                float front = (dx * (float) Math.sin(w.player.yaw) + dz * (float) Math.cos(w.player.yaw)) / Math.max(0.01f, d);
                if (Math.abs(pan) > 0.10f) turn = pan > 0 ? 0.85f : -0.85f;
                else if (front < 0) turn = 0.9f;          // behind: keep spinning
                if (Math.abs(pan) < 0.13f && front > 0 && d < 22f) { w.fire(); shots++; }
                if (d < 6f && front < 0) walk = 0.4f;      // step away from something behind
            }
            if (w.player.weapon().ammo == 0 && !w.player.reloading()) { w.reload(); reloads++; }
            if (w.player.health < 45 && w.player.medkits > 0) { w.heal(); heals++; }
            w.update(dt, turn, walk);
            w.events.clear();
        }
        System.out.println("survived " + String.format("%.0f", t) + " s, wave " + w.wave
                + ", kills " + w.kills + ", score " + w.score
                + ", shots " + shots + ", reloads " + reloads + ", heals " + heals
                + (w.over ? ", died" : ", still alive"));
    }
}
