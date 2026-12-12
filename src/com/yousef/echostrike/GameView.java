package com.yousef.echostrike;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.os.Handler;
import android.os.Looper;
import android.view.MotionEvent;
import android.view.View;

import com.yousef.echostrike.core.Enemy;
import com.yousef.echostrike.core.GestureController;
import com.yousef.echostrike.core.Player;
import com.yousef.echostrike.core.SoundBank;
import com.yousef.echostrike.core.Weapon;
import com.yousef.echostrike.core.World;

import java.util.ArrayList;
import java.util.List;

/**
 * The play surface. It is deliberately excluded from the accessibility tree:
 * TalkBack would eat the gestures, and the game already speaks everything.
 */
public final class GameView extends View implements GestureController.Sink {

    public interface Listener {
        void onGameOver(int wave, int kills, int score);
        void onPauseRequested();
        void onTutorialFinished();
    }

    private static final long FRAME_MS = 16;

    private final SoundBank bank;
    private final World world;
    private final AudioEngine engine;
    private final Speaker speaker;
    private final Listener listener;
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final List<World.Ev> evs = new ArrayList<World.Ev>();

    private GestureController gestures;
    private boolean running;
    private boolean paused;
    private long lastFrameNs;
    private float density;
    private int widthPx, heightPx;

    private boolean tutorial;
    private int tutorialStep;
    private boolean waitingForKill;
    private int killAtStart;
    private long overAt;
    private boolean reportedOver;

    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint barPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint dimPaint = new Paint(Paint.ANTI_ALIAS_FLAG);

    public GameView(Context ctx, SoundBank bank, Speaker speaker, Listener l) {
        super(ctx);
        this.bank = bank;
        this.speaker = speaker;
        this.listener = l;
        this.world = new World(bank);
        this.engine = new AudioEngine(world.scene);
        this.density = getResources().getDisplayMetrics().density;
        setBackgroundColor(Color.rgb(6, 8, 12));
        setFocusable(true);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO_HIDE_DESCENDANTS);
        textPaint.setColor(Color.WHITE);
        textPaint.setTypeface(Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD));
        barPaint.setColor(Color.rgb(61, 220, 132));
        dimPaint.setColor(Color.rgb(120, 130, 145));
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        super.onSizeChanged(w, h, ow, oh);
        widthPx = w;
        heightPx = h;
        float slop = 24 * density;
        float swipe = 72 * density;
        float turnRange = Math.min(w * 0.15f, 300 * density);
        float walkRange = h * 0.22f;
        gestures = new GestureController(this, w / 2f, slop, swipe, turnRange, walkRange, 350);
    }

    public void startGame(boolean practice) {
        engine.start();
        engine.resume();          // a restart out of the pause menu must unmute the mixer
        tutorialEnding = false;
        world.start(practice);
        tutorial = practice;
        tutorialStep = 0;
        waitingForKill = false;
        reportedOver = false;
        paused = false;
        running = true;
        lastFrameNs = System.nanoTime();
        if (practice) {
            speaker.say("Echo Strike. An audio arena shooter. Everything happens by sound. "
                    + "Tap anywhere to continue.", true, null, null);
        }
        handler.removeCallbacks(tick);
        handler.postDelayed(tick, FRAME_MS);
        invalidate();
    }

    public void setPaused(boolean p) {
        paused = p;
        if (p) {
            engine.pause();
            speaker.stop();
            handler.removeCallbacks(tick);
        } else {
            engine.resume();
            lastFrameNs = System.nanoTime();
            handler.removeCallbacks(tick);
            handler.postDelayed(tick, FRAME_MS);
        }
        invalidate();
    }

    public void stopGame() {
        running = false;
        handler.removeCallbacks(tick);
        world.scene.silence();
        engine.stop();
    }

    public void applyDifficulty(int level) {
        world.damageScale = level == 0 ? 0.6f : level == 2 ? 1.4f : 1f;
    }

    private final Runnable tick = new Runnable() {
        public void run() {
            if (!running || paused) return;
            long now = System.nanoTime();
            double dt = (now - lastFrameNs) / 1e9;
            lastFrameNs = now;
            if (dt > 0.08) dt = 0.08;
            if (dt < 0) dt = 0;

            if (tutorial && tutorialStep < Tutorial.LINES.length) {
                world.update(dt, 0, 0);
            } else {
                if (gestures != null) {
                    gestures.tick(android.os.SystemClock.uptimeMillis());
                    world.update(dt, gestures.turn(), gestures.walk());
                    if (gestures.bursting()) world.fire();
                } else {
                    world.update(dt, 0, 0);
                }
            }

            drainEvents();

            if (tutorial && world.over && waitingForKill) {
                // shot down during the practice: set it up again rather than ending the tutorial
                world.start(true);
                world.spawnPractice();
                killAtStart = 0;
                reportedOver = false;
                speaker.say("You were hit. Try again. Turn towards the whine and fire.", true, duckOn, duckOff);
            }

            if (tutorial && waitingForKill && world.kills > killAtStart) {
                waitingForKill = false;
                tutorialStep = Tutorial.LINES.length;
                speaker.say("Tutorial complete. Good hunting.", true, null, null);
                overAt = android.os.SystemClock.uptimeMillis() + 2600;
                reportedOver = false;
                tutorialEnding = true;
            }

            if (tutorialEnding && android.os.SystemClock.uptimeMillis() >= overAt) {
                tutorialEnding = false;
                stopGame();
                listener.onTutorialFinished();
                return;
            }

            if (world.over && !reportedOver) {
                reportedOver = true;
                overAt = android.os.SystemClock.uptimeMillis() + 2600;
            }
            if (reportedOver && !tutorial && android.os.SystemClock.uptimeMillis() >= overAt) {
                stopGame();
                listener.onGameOver(world.wave, world.kills, world.score);
                return;
            }

            invalidate();
            handler.postDelayed(this, FRAME_MS);
        }
    };

    private boolean tutorialEnding;

    private void drainEvents() {
        evs.clear();
        world.drainEvents(evs);
        for (int i = 0; i < evs.size(); i++) {
            World.Ev e = evs.get(i);
            if (e.type == World.Ev.SPEECH) {
                boolean urgent = e.text.startsWith("You are down") || e.text.startsWith("Wave ");
                speaker.say(e.text, urgent, duckOn, duckOff);
            } else if (e.type == World.Ev.SFX) {
                world.scene.play(e.sound, e.x, e.z, e.gain);
            }
        }
        evs.clear();
    }

    private final Runnable duckOn = new Runnable() {
        public void run() { world.scene.duck = 0.45f; }
    };
    private final Runnable duckOff = new Runnable() {
        public void run() { world.scene.duck = 1f; }
    };

    // ---- gestures --------------------------------------------------------

    @Override
    public boolean onTouchEvent(MotionEvent ev) {
        if (!running || paused) return true;
        if (tutorial && tutorialStep < Tutorial.LINES.length) {
            if (ev.getActionMasked() == MotionEvent.ACTION_UP) {
                tutorialStep++;
                if (tutorialStep < Tutorial.LINES.length) {
                    speaker.say(Tutorial.LINES[tutorialStep], true, duckOn, duckOff);
                } else {
                    waitingForKill = true;
                    killAtStart = world.kills;
                    world.spawnPractice();
                }
            }
            return true;
        }
        long t = ev.getEventTime();
        switch (ev.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                int idx = ev.getActionIndex();
                if (gestures != null) gestures.down(ev.getPointerId(idx), ev.getX(idx), ev.getY(idx), t);
                break;
            }
            case MotionEvent.ACTION_MOVE: {
                if (gestures != null) {
                    for (int i = 0; i < ev.getPointerCount(); i++) {
                        gestures.move(ev.getPointerId(i), ev.getX(i), ev.getY(i), t);
                    }
                }
                break;
            }
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP: {
                int idx = ev.getActionIndex();
                if (gestures != null) gestures.up(ev.getPointerId(idx), ev.getX(idx), ev.getY(idx), t);
                break;
            }
            case MotionEvent.ACTION_CANCEL:
                if (gestures != null) gestures.cancel();
                break;
        }
        return true;
    }

    // ---- Sink ------------------------------------------------------------

    public void fire() { world.fire(); }
    public void switchWeapon(int dir) { world.cycleWeapon(dir); }
    public void reload() { world.reload(); }
    public void heal() { world.heal(); }
    public void status() { speaker.say(world.statusText(), true, duckOn, duckOff); }
    public void pause() { listener.onPauseRequested(); }

    // ---- drawing ---------------------------------------------------------

    @Override
    protected void onDraw(Canvas c) {
        super.onDraw(c);
        Player p = world.player;
        float d = density;

        textPaint.setTextSize(22 * d);
        textPaint.setColor(Color.rgb(160, 170, 185));
        c.drawText("ECHO STRIKE", 20 * d, 40 * d, textPaint);

        textPaint.setTextSize(48 * d);
        textPaint.setColor(Color.WHITE);
        c.drawText(String.valueOf((int) Math.ceil(p.health)), 20 * d, 100 * d, textPaint);
        textPaint.setTextSize(18 * d);
        textPaint.setColor(Color.rgb(140, 150, 165));
        c.drawText("HEALTH", 20 * d, 122 * d, textPaint);

        // health bar
        float barW = widthPx - 40 * d;
        c.drawRect(20 * d, 134 * d, 20 * d + barW, 146 * d, dimPaint);
        barPaint.setColor(p.health > 35 ? Color.rgb(61, 220, 132) : Color.rgb(235, 87, 87));
        c.drawRect(20 * d, 134 * d, 20 * d + barW * Math.max(0, p.health) / Player.MAX_HEALTH, 146 * d, barPaint);

        Weapon w = p.weapon();
        textPaint.setTextSize(26 * d);
        textPaint.setColor(Color.WHITE);
        c.drawText(w.name + "   " + w.ammo + " " + w.ammoWord(), 20 * d, 190 * d, textPaint);
        if (p.reloading()) {
            textPaint.setColor(Color.rgb(255, 200, 90));
            textPaint.setTextSize(18 * d);
            float frac = 1f - p.reloadLeft / Math.max(0.01f, p.reloadTotal);
            c.drawRect(20 * d, 200 * d, 20 * d + barW * frac, 208 * d, textPaint);
            c.drawText("RELOADING", 20 * d, 228 * d, textPaint);
        }

        textPaint.setColor(Color.rgb(160, 170, 185));
        textPaint.setTextSize(18 * d);
        c.drawText("WAVE " + world.wave + "   ENEMIES " + world.aliveCount()
                + "   MEDKITS " + p.medkits + "   SCORE " + world.score, 20 * d, heightPx - 60 * d, textPaint);

        // a quiet radar, purely as a courtesy for sighted players
        float cx = widthPx / 2f, cy = 250 * d, r = 62 * d;
        dimPaint.setColor(Color.rgb(30, 38, 48));
        c.drawCircle(cx, cy, r, dimPaint);
        barPaint.setColor(Color.rgb(45, 55, 70));
        c.drawCircle(cx, cy, r, barPaint);
        dimPaint.setColor(Color.rgb(61, 220, 132));
        for (Enemy e : world.enemies) {
            if (!e.alive) continue;
            float dx = e.x - p.x, dz = e.z - p.z;
            float dist = (float) Math.hypot(dx, dz);
            float px = dx, pz = dz;
            float cos = (float) Math.cos(-p.yaw), sin = (float) Math.sin(-p.yaw);
            float rx = px * cos - pz * sin;
            float rz = px * sin + pz * cos;
            float scale = (r - 8 * d) / 26f;
            float edge = (float) Math.hypot(rx, rz) * scale;
            if (edge > r - 4 * d) { float k = (r - 4 * d) / edge; rx *= k; rz *= k; }
            c.drawCircle(cx + rx * scale, cy - rz * scale, 3 * d, dimPaint);
        }

        if (tutorial && tutorialStep < Tutorial.LINES.length) {
            textPaint.setColor(Color.rgb(210, 220, 235));
            textPaint.setTextSize(20 * d);
            c.drawText("TUTORIAL " + (tutorialStep + 1) + "/" + Tutorial.LINES.length,
                    20 * d, heightPx - 120 * d, textPaint);
            textPaint.setTextSize(18 * d);
            textPaint.setColor(Color.rgb(150, 160, 175));
            c.drawText("Tap anywhere to continue", 20 * d, heightPx - 92 * d, textPaint);
        }

        if (paused) {
            textPaint.setColor(Color.rgb(240, 245, 255));
            textPaint.setTextSize(30 * d);
            c.drawText("PAUSED", widthPx / 2f - 60 * d, heightPx / 2f, textPaint);
        }
    }
}
