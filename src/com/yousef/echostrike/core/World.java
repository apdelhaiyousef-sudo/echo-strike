package com.yousef.echostrike.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** The simulation: player, enemies, waves, weapons. No Android classes here. */
public final class World {

    public static final int MAX_ENEMIES = 8;

    /** Something the presentation layer should do: say a line, or play a sound. */
    public static final class Ev {
        public static final int SPEECH = 0, SFX = 1;
        public final int type;
        public final String text;
        public final Sound sound;
        public final float x, z, gain;
        Ev(int type, String text, Sound sound, float x, float z, float gain) {
            this.type = type; this.text = text; this.sound = sound;
            this.x = x; this.z = z; this.gain = gain;
        }
    }

    public final Player player = new Player();
    public final List<Enemy> enemies = new ArrayList<Enemy>();
    public final AudioScene scene;
    public final SoundBank bank;
    public final List<Ev> events = new ArrayList<Ev>();

    public int wave;
    public int score;
    public int kills;
    public boolean over;
    public boolean paused;
    public boolean practiceMode;
    public boolean betweenWaves;
    public float waveTimer;
    /** Difficulty: 0.6 relaxed, 1.0 normal, 1.4 hard. Scales damage taken. */
    public float damageScale = 1f;

    private final Random random = new Random(20261212L);
    private float time;
    private float speedScale = 1f;
    private float healthScale = 1f;
    private float footstepTimer;
    private float lastTargetSpeak = -99f;
    private float lastKillSpeak = -99f;
    private float lastEmptySpeak = -99f;
    private float lastHurtSpeak = -99f;
    private int announcedEnemy = -1;

    public World(SoundBank bank) {
        this.bank = bank;
        this.scene = new AudioScene(MAX_ENEMIES, 24);
    }

    public void start(boolean practice) {
        practiceMode = practice;
        enemies.clear();
        events.clear();
        player.reset();
        wave = 1;
        score = 0;
        kills = 0;
        over = false;
        paused = false;
        betweenWaves = false;
        time = 0;
        speedScale = 1f;
        healthScale = 1f;
        for (Emitter e : scene.emitters) e.active = false;
        scene.listenerX = 0; scene.listenerZ = 0; scene.listenerYaw = 0;
        scene.masterGain = 1f;
        scene.duck = 1f;
        if (!practice) {
            startWave(1);
        }
    }

    public void spawnPractice() {
        Enemy e = new Enemy(EnemyType.DRONE, 0, 7f);
        e.slot = 0;
        enemies.add(e);
        Emitter em = scene.emitters[0];
        em.sound = bank.droneLoop;
        em.x = e.x; em.z = e.z; em.volume = e.type.volume; em.active = true;
        sfx(bank.spawnWarp, e.x, e.z, 0.8f);
    }

    public int aliveCount() {
        int n = 0;
        for (Enemy e : enemies) if (e.alive) n++;
        return n;
    }

    public void update(double dt, float turn, float walk) {
        if (paused || over) return;
        time += (float) dt;
        Player p = player;

        p.yaw += turn * Player.TURN_SPEED * dt;
        while (p.yaw > Math.PI) p.yaw -= 2 * Math.PI;
        while (p.yaw < -Math.PI) p.yaw += 2 * Math.PI;

        p.walking = Math.abs(walk) > 0.10f;
        if (p.walking) {
            float sp = Player.WALK_SPEED * walk * (float) dt;
            p.x += (float) Math.sin(p.yaw) * sp;
            p.z += (float) Math.cos(p.yaw) * sp;
            float r = (float) Math.hypot(p.x, p.z);
            if (r > 26f) { p.x *= 26f / r; p.z *= 26f / r; }
            footstepTimer -= dt;
            if (footstepTimer <= 0f) { footstepTimer = 0.48f; sfx(bank.footstep, p.x, p.z, 0.45f); }
        }

        if (p.fireCooldown > 0f) p.fireCooldown -= (float) dt;
        if (p.reloadLeft > 0f) {
            p.reloadLeft -= (float) dt;
            if (p.reloadLeft <= 0f) {
                p.reloadLeft = 0f;
                Weapon w = p.weapon();
                w.ammo = w.magSize;
                p.ammoWarned = false;
                sfx(bank.reloadSound, p.x, p.z, 0.5f);
                speak("Reloaded. " + w.ammo + " " + w.ammoWord() + ".");
            }
        }

        scene.listenerX = p.x;
        scene.listenerZ = p.z;
        scene.listenerYaw = p.yaw;

        for (int i = 0; i < enemies.size(); i++) {
            Enemy e = enemies.get(i);
            Emitter em = scene.emitters[i < scene.emitters.length ? i : scene.emitters.length - 1];
            if (!e.alive) { em.active = false; continue; }

            float dx = p.x - e.x, dz = p.z - e.z;
            float d = (float) Math.hypot(dx, dz);
            if (d < 0.001f) d = 0.001f;
            float speed = e.type.speed * speedScale;

            if (e.type == EnemyType.STALKER && d > 2.4f) {
                float nx = dx / d, nz = dz / d;
                float sx = -nz * e.strafeSign, sz = nx * e.strafeSign;
                e.x += (nx * 0.72f + sx * 0.70f) * speed * (float) dt;
                e.z += (nz * 0.72f + sz * 0.70f) * speed * (float) dt;
                if (random.nextFloat() < 0.004f) e.strafeSign = -e.strafeSign;
            } else if (d > 1.5f) {
                e.x += dx / d * speed * (float) dt;
                e.z += dz / d * speed * (float) dt;
            }

            e.attackTimer -= (float) dt;
            if (d <= 1.9f && e.attackTimer <= 0f) {
                e.attackTimer = e.type.attackInterval;
                hurtPlayer(e.type.damage, e);
            }

            if (e.type.markerInterval > 0f) {
                e.markerTimer -= (float) dt;
                if (e.markerTimer <= 0f) {
                    e.markerTimer = e.type.markerInterval;
                    if (e.type == EnemyType.BRUTE) {
                        sfx(bank.bruteStep, e.x, e.z, 1f);
                        if (random.nextFloat() < 0.3f) sfx(bank.bruteBreath, e.x, e.z, 0.45f);
                    } else {
                        sfx(bank.stalkerTick, e.x, e.z, 0.85f);
                    }
                }
            }

            em.x = e.x;
            em.z = e.z;
            em.volume = e.type.volume;
            em.active = e.type.markerInterval == 0f;
        }

        announceTarget();

        if (!practiceMode) {
            if (!betweenWaves && aliveCount() == 0) {
                betweenWaves = true;
                waveTimer = 3.2f;
                score += 25;
                player.medkits = Math.min(3, player.medkits + 1);
                speak("Wave " + wave + " clear. Score " + score + ". Medkit ready.");
                sfx(bank.waveHorn, player.x, player.z, 0.5f);
            } else if (betweenWaves) {
                waveTimer -= (float) dt;
                if (waveTimer <= 0f) {
                    betweenWaves = false;
                    startWave(wave + 1);
                }
            }
        }
    }

    private void startWave(int n) {
        wave = n;
        healthScale = 1f + 0.10f * (n - 1);
        speedScale = 1f + 0.03f * (n - 1);
        enemies.clear();
        for (Emitter e : scene.emitters) e.active = false;
        int count = Math.min(2 + n, MAX_ENEMIES);
        for (int i = 0; i < count; i++) {
            EnemyType t;
            float r = random.nextFloat();
            if (n == 1) t = EnemyType.DRONE;
            else if (n == 2) t = r < 0.6f ? EnemyType.DRONE : EnemyType.STALKER;
            else if (n == 3) t = r < 0.45f ? EnemyType.DRONE : (r < 0.8f ? EnemyType.STALKER : EnemyType.BRUTE);
            else t = r < 0.40f ? EnemyType.DRONE : (r < 0.72f ? EnemyType.STALKER : EnemyType.BRUTE);
            double ang = random.nextDouble() * Math.PI * 2;
            float rad = 22f + random.nextFloat() * 8f;
            Enemy e = new Enemy(t, player.x + (float) (Math.sin(ang) * rad),
                    player.z + (float) (Math.cos(ang) * rad));
            e.slot = i;
            enemies.add(e);
            Emitter em = scene.emitters[i];
            em.sound = t == EnemyType.DRONE ? bank.droneLoop : null;
            em.x = e.x; em.z = e.z; em.volume = t.volume; em.active = t == EnemyType.DRONE;
            sfx(bank.spawnWarp, e.x, e.z, 0.35f);
        }
        speak("Wave " + n + ". " + count + (count == 1 ? " enemy." : " enemies."));
        sfx(bank.waveHorn, player.x, player.z, 0.55f);
    }

    // ---- actions ---------------------------------------------------------

    public void fire() {
        if (over || paused) return;
        Player p = player;
        Weapon w = p.weapon();
        if (p.reloading() || p.fireCooldown > 0f) return;
        if (w.ammo <= 0) {
            p.fireCooldown = 0.3f;
            sfx(bank.emptyClick, p.x, p.z, 0.9f);
            if (time - lastEmptySpeak > 2.5f) { lastEmptySpeak = time; speak("Empty. Reload."); }
            return;
        }
        w.ammo--;
        p.fireCooldown = w.fireInterval;
        if (!p.ammoWarned && w.ammo <= Math.max(1, w.magSize / 4)) {
            p.ammoWarned = true;
            speak("Ammo low, " + w.ammo + " " + w.ammoWord() + ".");
        }
        Sound s = w.name.equals("Pistol") ? bank.pistolShot
                : w.name.equals("Rifle") ? bank.rifleShot : bank.shotgunShot;
        sfx(s, p.x, p.z, 1f);

        List<Enemy> hits = new ArrayList<Enemy>();
        float fx = (float) Math.sin(p.yaw), fz = (float) Math.cos(p.yaw);
        for (Enemy e : enemies) {
            if (!e.alive) continue;
            float dx = e.x - p.x, dz = e.z - p.z;
            float d = (float) Math.hypot(dx, dz);
            if (d > w.range || d < 0.01f) continue;
            float cosA = (dx * fx + dz * fz) / d;
            if (cosA < Math.cos(w.spreadRad)) continue;
            hits.add(e);
        }
        if (hits.isEmpty()) return;
        // nearest first
        for (int i = 0; i < hits.size(); i++) {
            for (int j = i + 1; j < hits.size(); j++) {
                float di = dist2(hits.get(i)), dj = dist2(hits.get(j));
                if (dj < di) { Enemy tmp = hits.get(i); hits.set(i, hits.get(j)); hits.set(j, tmp); }
            }
        }
        int n = Math.min(w.pellets, hits.size());
        for (int i = 0; i < n; i++) damageEnemy(hits.get(i), w.damage);
    }

    private float dist2(Enemy e) {
        float dx = e.x - player.x, dz = e.z - player.z;
        return dx * dx + dz * dz;
    }

    private void damageEnemy(Enemy e, float dmg) {
        if (!e.alive) return;
        e.health -= dmg;
        if (e.health <= 0f) {
            e.alive = false;
            kills++;
            score += e.type == EnemyType.BRUTE ? 40 : e.type == EnemyType.STALKER ? 25 : 10;
            sfx(bank.killSound, e.x, e.z, 1f);
            if (time - lastKillSpeak > 1.2f) {
                lastKillSpeak = time;
                speak("Kill. " + (e.type == EnemyType.BRUTE ? "Brute down. " : "") + aliveCount() + " left.");
            }
        } else {
            sfx(bank.hitSound, e.x, e.z, 1f);
        }
    }

    private void hurtPlayer(float dmg, Enemy from) {
        Player p = player;
        if (over) return;
        p.health -= dmg * damageScale;
        sfx(bank.hurtSound, p.x, p.z, 1f);
        if (p.health <= 0f) {
            p.health = 0f;
            over = true;
            scene.silence();
            sfx(bank.playerDeath, p.x, p.z, 1f);
            speak("You are down. Wave " + wave + ". " + kills + " kills. Score " + score + ".");
        } else if (p.health < 35f && time - lastHurtSpeak > 3.5f) {
            lastHurtSpeak = time;
            speak("Health " + (int) p.health + ". Heal now.");
        }
    }

    public void reload() {
        if (over || paused) return;
        Player p = player;
        if (p.reloading()) return;
        Weapon w = p.weapon();
        if (w.ammo >= w.magSize) { speak("Magazine full."); return; }
        p.reloadLeft = w.reloadTime;
        p.reloadTotal = w.reloadTime;
        speak("Reloading " + w.name + ".");
    }

    public void heal() {
        if (over || paused) return;
        Player p = player;
        if (p.medkits <= 0) { speak("No medkits left."); return; }
        if (p.health >= Player.MAX_HEALTH) { speak("Health is full."); return; }
        p.medkits--;
        p.health = Math.min(Player.MAX_HEALTH, p.health + 40f);
        sfx(bank.healSound, p.x, p.z, 0.8f);
        speak("Health " + (int) p.health + ". " + p.medkits + " medkits left.");
    }

    public void cycleWeapon(int dir) {
        if (over || paused) return;
        Player p = player;
        p.weaponIndex = (p.weaponIndex + dir + p.weapons.length) % p.weapons.length;
        p.fireCooldown = Math.max(p.fireCooldown, 0.25f);
        p.reloadLeft = 0f;
        p.ammoWarned = false;
        Weapon w = p.weapon();
        sfx(bank.uiBlip, p.x, p.z, 0.5f);
        speak(w.name + ". " + w.ammo + " " + w.ammoWord() + ".");
    }

    // ---- speech helpers --------------------------------------------------

    public String statusText() {
        Player p = player;
        StringBuilder sb = new StringBuilder();
        sb.append("Health ").append((int) Math.ceil(p.health)).append(". ");
        Weapon w = p.weapon();
        sb.append(w.name).append(", ").append(w.ammo).append(' ').append(w.ammoWord()).append(". ");
        if (p.reloading()) sb.append("Reloading. ");
        sb.append(p.medkits).append(p.medkits == 1 ? " medkit. " : " medkits. ");
        sb.append("Wave ").append(wave).append(", ").append(aliveCount()).append(" enemies left. ");
        Enemy n = nearest();
        if (n != null) {
            sb.append("Nearest ").append(n.type.label).append(", ")
                    .append(directionWord(n)).append(", ").append(distanceWord(n)).append('.');
        } else {
            sb.append("No enemies.");
        }
        return sb.toString();
    }

    private Enemy nearest() {
        Enemy best = null;
        float bd = Float.MAX_VALUE;
        for (Enemy e : enemies) {
            if (!e.alive) continue;
            float d = dist2(e);
            if (d < bd) { bd = d; best = e; }
        }
        return best;
    }

    private float panOf(Enemy e) {
        float dx = e.x - player.x, dz = e.z - player.z;
        float d = (float) Math.hypot(dx, dz);
        if (d < 0.01f) return 0f;
        float p = (dx * (float) Math.cos(player.yaw) - dz * (float) Math.sin(player.yaw)) / d;
        return Math.max(-1f, Math.min(1f, p));
    }

    private String directionWord(Enemy e) {
        float pan = panOf(e);
        float dx = e.x - player.x, dz = e.z - player.z;
        float d = (float) Math.hypot(dx, dz);
        float front = d < 0.01f ? 1f : (dx * (float) Math.sin(player.yaw) + dz * (float) Math.cos(player.yaw)) / d;
        if (Math.abs(pan) < 0.28f) return front > 0 ? "ahead" : "behind";
        return pan < 0 ? "left" : "right";
    }

    private String distanceWord(Enemy e) {
        float d = (float) Math.sqrt(dist2(e));
        if (d < 6f) return "close";
        if (d < 14f) return "nearby";
        return "far";
    }

    private void announceTarget() {
        if (time - lastTargetSpeak < 2.5f) return;
        Enemy best = null;
        float bd = Float.MAX_VALUE;
        for (int i = 0; i < enemies.size(); i++) {
            Enemy e = enemies.get(i);
            if (!e.alive) continue;
            float dx = e.x - player.x, dz = e.z - player.z;
            float d = (float) Math.hypot(dx, dz);
            if (d > 11f) continue;
            float cosA = d < 0.01f ? 1f : (dx * (float) Math.sin(player.yaw) + dz * (float) Math.cos(player.yaw)) / d;
            if (cosA < 0.5f) continue;   // within about 60 degrees of the crosshair
            if (d < bd) { bd = d; best = e; }
        }
        if (best == null) { announcedEnemy = -1; return; }
        int id = best.slot;
        if (id == announcedEnemy) return;
        announcedEnemy = id;
        lastTargetSpeak = time;
        speak("Target " + best.type.label + ", " + directionWord(best) + ", " + distanceWord(best) + ".");
    }

    private void speak(String text) { events.add(new Ev(Ev.SPEECH, text, null, 0, 0, 0)); }

    private void sfx(Sound s, float x, float z, float gain) {
        events.add(new Ev(Ev.SFX, null, s, x, z, gain));
    }

    /** Move the queued events into the caller's list, then empty the queue. */
    public void drainEvents(List<Ev> out) {
        out.addAll(events);
        events.clear();
    }
}
