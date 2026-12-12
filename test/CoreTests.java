import com.yousef.echostrike.core.*;
import java.util.ArrayList;
import java.util.List;

public class CoreTests {
    static int pass = 0, fail = 0;
    static void check(String what, boolean ok) {
        if (ok) { pass++; System.out.println("PASS  " + what); }
        else { fail++; System.out.println("FAIL  " + what); }
    }

    public static void main(String[] a) throws Exception {
        SoundBank bank = new SoundBank();
        check("sound bank built", bank.droneLoop.pcm.length > 1000 && bank.pistolShot.pcm.length > 1000);

        // ---- world basics
        World w = new World(bank);
        w.start(false);
        check("wave 1 spawned 3 enemies", w.enemies.size() == 3 && w.wave == 1);
        check("player starts full", w.player.health == 100f && w.player.weapon().ammo == 12);

        // put one drone dead ahead at 6 m, others far away
        for (Enemy e : w.enemies) { e.x = 200; e.z = 200; }
        Enemy target = w.enemies.get(0);
        target.x = 0; target.z = 6; target.health = 30;
        w.player.yaw = 0;
        w.fire();
        check("shot spends a round", w.player.weapon().ammo == 11);
        check("drone took damage", target.health < 30f);
        w.player.fireCooldown = 0;
        w.fire();
        check("second shot kills drone", !target.alive && w.kills == 1);
        check("score went up", w.score >= 10);

        // empty magazine
        while (w.player.weapon().ammo > 0) { w.player.fireCooldown = 0; w.fire(); }
        int before = w.player.weapon().ammo;
        w.player.fireCooldown = 0;
        w.fire();
        check("no negative ammo", w.player.weapon().ammo == before && before == 0);
        w.reload();
        check("reload starts", w.player.reloading());
        w.update(1.4, 0, 0);
        check("reload refills magazine", w.player.weapon().ammo == 12);

        // weapons
        w.cycleWeapon(1);
        check("switched to rifle", w.player.weapon().name.equals("Rifle"));
        w.cycleWeapon(1);
        check("switched to shotgun", w.player.weapon().name.equals("Shotgun"));
        w.cycleWeapon(1);
        check("cycles back to pistol", w.player.weapon().name.equals("Pistol"));

        // heal
        w.player.health = 40; w.player.medkits = 2;
        w.heal();
        check("heal gives 40 and spends a medkit", w.player.health == 80f && w.player.medkits == 1);
        w.heal();
        check("second heal tops up to 100", w.player.health == 100f && w.player.medkits == 0);
        w.heal();
        check("no medkits left is harmless", w.player.health == 100f && w.player.medkits == 0);

        // status line
        String st = w.statusText();
        check("status mentions health and ammo", st.contains("Health") && st.contains("Pistol"));
        check("status mentions a direction", st.contains("left") || st.contains("right")
                || st.contains("ahead") || st.contains("behind") || st.contains("No enemies"));

        // ---- long simulation, no exceptions, waves progress
        World sim = new World(bank);
        sim.start(false);
        List<World.Ev> evs = new ArrayList<World.Ev>();
        boolean sawSpeech = false, sawSfx = false;
        int frames = 60 * 90;
        for (int i = 0; i < frames; i++) {
            sim.update(1.0 / 60, 0.2f, 0.5f);
            sim.player.fireCooldown = 0;
            sim.fire();
            sim.drainEvents(evs);
            for (World.Ev e : evs) {
                if (e.type == World.Ev.SPEECH) sawSpeech = true;
                if (e.type == World.Ev.SFX) sawSfx = true;
            }
            evs.clear();
            if (sim.over) break;
        }
        check("90 s of simulation ran", true);
        check("speech events were produced", sawSpeech);
        check("sound events were produced", sawSfx);
        System.out.println("      sim: wave=" + sim.wave + " kills=" + sim.kills
                + " score=" + sim.score + " over=" + sim.over + " health=" + sim.player.health);

        // ---- death path
        World d = new World(bank);
        d.start(false);
        d.player.health = 5f;
        Enemy atk = d.enemies.get(0);
        for (Enemy e : d.enemies) { e.x = 300; e.z = 300; }
        atk.x = 0.5f; atk.z = 0.5f; atk.attackTimer = 0;
        d.update(0.05, 0, 0);
        check("player dies from a close enemy", d.over && d.player.health == 0f);
        d.drainEvents(evs);
        boolean deathLine = false;
        for (World.Ev e : evs) if (e.type == World.Ev.SPEECH && e.text.startsWith("You are down")) deathLine = true;
        check("death is announced", deathLine);

        // ---- gestures
        final StringBuilder log = new StringBuilder();
        GestureController.Sink sink = new GestureController.Sink() {
            public void fire() { log.append("fire;"); }
            public void switchWeapon(int dir) { log.append("weapon").append(dir).append(';'); }
            public void reload() { log.append("reload;"); }
            public void heal() { log.append("heal;"); }
            public void status() { log.append("status;"); }
            public void pause() { log.append("pause;"); }
        };
        GestureController g = new GestureController(sink, 540f, 24f, 90f, 180f, 200f, 380);

        g.down(1, 200, 800, 1000);
        g.move(1, 320, 700, 1100);
        check("left drag turns right", g.turn() > 0.3f);
        check("left drag up walks forward", g.walk() > 0.3f);
        g.up(1, 320, 700, 1300);
        check("left drag does not speak status", log.length() == 0);
        check("stick recentres on release", g.turn() == 0f && g.walk() == 0f);

        g.down(2, 200, 500, 2000); g.up(2, 202, 501, 2150);
        check("left tap asks for status", log.toString().equals("status;"));

        log.setLength(0);
        g.down(3, 800, 900, 3000); g.up(3, 802, 902, 3150);
        check("right tap fires", log.toString().equals("fire;"));

        log.setLength(0);
        g.down(4, 800, 900, 4000);
        g.tick(4400);
        check("holding the right half bursts", g.bursting());
        g.up(4, 800, 900, 4500);
        check("release stops the burst", !g.bursting());

        log.setLength(0);
        g.down(5, 800, 900, 5000); g.move(5, 800, 700, 5150); g.up(5, 800, 700, 5200);
        check("swipe up changes weapon", log.toString().equals("weapon1;"));
        log.setLength(0);
        g.down(5, 800, 700, 5300); g.move(5, 800, 900, 5450); g.up(5, 800, 900, 5500);
        check("swipe down changes weapon back", log.toString().equals("weapon-1;"));

        log.setLength(0);
        g.down(6, 800, 900, 6000); g.down(7, 700, 800, 6080);
        g.up(6, 800, 900, 6200); g.up(7, 700, 800, 6250);
        check("two finger tap reloads", log.toString().equals("reload;"));

        log.setLength(0);
        g.down(8, 800, 600, 7000); g.down(9, 700, 610, 7080);
        g.move(8, 800, 800, 7200); g.move(9, 700, 810, 7200);
        g.up(8, 800, 800, 7300); g.up(9, 700, 810, 7350);
        check("two finger swipe down heals", log.toString().equals("heal;"));

        log.setLength(0);
        g.down(10, 800, 900, 8000); g.down(11, 700, 900, 8050); g.down(12, 600, 900, 8100);
        check("three fingers pauses", log.toString().equals("pause;"));

        // ---- mixer: positional audio actually pans
        AudioScene sc = new AudioScene(4, 8);
        Mixer mx = new Mixer(4, 8);
        float[] out = new float[512 * 2];
        sc.listenerYaw = 0; sc.listenerX = 0; sc.listenerZ = 0;
        Emitter left = sc.emitters[0];
        left.sound = bank.droneLoop; left.x = -6; left.z = 0; left.active = true; left.volume = 1f;
        for (int i = 0; i < 20; i++) mx.mix(out, 512, sc);   // let it settle
        double[] lr = energy(out);
        check("a source on the left is louder on the left", lr[0] > lr[1] * 2.5);

        left.x = 6;
        for (int i = 0; i < 20; i++) mx.mix(out, 512, sc);
        lr = energy(out);
        check("a source on the right is louder on the right", lr[1] > lr[0] * 2.5);

        left.x = 0; left.z = 40;
        for (int i = 0; i < 20; i++) mx.mix(out, 512, sc);
        double[] farE = energy(out);
        left.z = 2;
        for (int i = 0; i < 20; i++) mx.mix(out, 512, sc);
        double[] nearE = energy(out);
        check("distance changes loudness", (nearE[0] + nearE[1]) > (farE[0] + farE[1]) * 3);
        check("output stays inside range", finiteAndBounded(out));

        left.active = false;
        for (int i = 0; i < 4; i++) mx.mix(out, 512, sc);
        double[] silent = energy(out);
        check("inactive source is silent", silent[0] + silent[1] < 1e-6);

        // one shot pans and decays
        sc.play(bank.pistolShot, -6, 0, 1f);
        mx.mix(out, 512, sc);
        double[] shot = energy(out);
        check("one-shot plays and pans left", shot[0] > shot[1]);
        check("one-shot output bounded", finiteAndBounded(out));

        System.out.println("\n" + pass + " passed, " + fail + " failed");
        if (fail > 0) System.exit(1);
    }

    static double[] energy(float[] out) {
        double l = 0, r = 0;
        for (int i = 0; i < out.length; i += 2) { l += out[i] * out[i]; r += out[i + 1] * out[i + 1]; }
        return new double[]{Math.sqrt(l), Math.sqrt(r)};
    }

    static boolean finiteAndBounded(float[] out) {
        for (float v : out) {
            if (Float.isNaN(v) || Float.isInfinite(v)) return false;
            if (Math.abs(v) > 1.001f) return false;
        }
        return true;
    }
}
