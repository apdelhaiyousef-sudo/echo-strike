package com.yousef.echostrike;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.media.AudioManager;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityManager;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;

import com.yousef.echostrike.core.SoundBank;

/** One activity, four screens built from real widgets so TalkBack can drive the menus. */
public class MainActivity extends Activity implements GameView.Listener {

    private FrameLayout root;
    private GameView game;
    private SoundBank bank;
    private Speaker speaker;
    private Prefs prefs;

    private ScrollView menuScreen, helpScreen, settingsScreen, aboutScreen;
    private LinearLayout pauseOverlay, overOverlay;
    private TextView footer, overTitle, overBody, rateLabel;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        prefs = new Prefs(this);
        bank = new SoundBank();
        speaker = new Speaker();
        speaker.setRate(prefs.rate());
        setVolumeControlStream(AudioManager.STREAM_MUSIC);

        root = new FrameLayout(this);
        root.setBackgroundColor(Color.rgb(6, 8, 12));
        setContentView(root);

        buildMenu();
        buildHelp();
        buildSettings();
        buildAbout();
        buildPause();
        buildGameOver();
        showOnly(menuScreen);

        speaker.init(this, new Speaker.Ready() {
            public void onReady(boolean ok) {
                if (ok) {
                    announce("Echo Strike. Main menu. Play, tutorial, how to play, settings, about.");
                } else {
                    announce("Echo Strike. The phone has no speech engine, so the voice is off. "
                            + "The game still plays by sound.");
                }
            }
        });
    }

    // ---- ui helpers ------------------------------------------------------

    private int dp(float v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private Button bigButton(String label, View.OnClickListener l) {
        Button b = new Button(this);
        b.setText(label);
        b.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
        b.setAllCaps(false);
        b.setMinHeight(dp(72));
        b.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(76)));
        ((LinearLayout.LayoutParams) b.getLayoutParams()).bottomMargin = dp(12);
        b.setOnClickListener(l);
        return b;
    }

    private TextView heading(String text, float sp) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp);
        t.setTextColor(Color.WHITE);
        t.setPadding(0, dp(8), 0, dp(8));
        return t;
    }

    private ScrollView screen(String title, LinearLayout body) {
        ScrollView sv = new ScrollView(this);
        sv.setFillViewport(true);
        LinearLayout outer = new LinearLayout(this);
        outer.setOrientation(LinearLayout.VERTICAL);
        outer.setPadding(dp(20), dp(28), dp(20), dp(28));
        outer.addView(heading(title, 30));
        outer.addView(body);
        sv.addView(outer);
        sv.setVisibility(View.GONE);
        root.addView(sv, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        return sv;
    }

    private LinearLayout column() {
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        return l;
    }

    private void buildMenu() {
        LinearLayout body = column();
        TextView sub = heading("An audio-only arena shooter. Offline, no account, no ads.", 16);
        sub.setTextColor(Color.rgb(150, 162, 178));
        body.addView(sub);
        body.addView(bigButton("Play", new View.OnClickListener() {
            public void onClick(View v) { startPlay(false); }
        }));
        body.addView(bigButton("Tutorial", new View.OnClickListener() {
            public void onClick(View v) { startPlay(true); }
        }));
        body.addView(bigButton("How to play", new View.OnClickListener() {
            public void onClick(View v) { showOnly(helpScreen); announce(HELP_TITLE); }
        }));
        body.addView(bigButton("Settings", new View.OnClickListener() {
            public void onClick(View v) { showOnly(settingsScreen); announce("Settings."); }
        }));
        body.addView(bigButton("About", new View.OnClickListener() {
            public void onClick(View v) { showOnly(aboutScreen); announce("About Echo Strike."); }
        }));
        footer = heading("", 16);
        footer.setTextColor(Color.rgb(150, 162, 178));
        body.addView(footer);
        menuScreen = screen("Echo Strike", body);
    }

    private static final String HELP_TITLE = "How to play.";

    private void buildHelp() {
        LinearLayout body = column();
        TextView t = new TextView(this);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        t.setTextColor(Color.rgb(220, 228, 240));
        t.setText("The screen is split in two.\n\n"
                + "LEFT HALF\n"
                + "Drag right or left to turn. Drag up to walk forward, down to step back. "
                + "Tap it to hear your health, ammo, medkits, wave and the nearest enemy.\n\n"
                + "RIGHT HALF\n"
                + "Tap to fire once. Hold to keep firing. Swipe up or down to change weapon.\n\n"
                + "TWO FINGERS\n"
                + "Tap with two fingers to reload. Swipe down with two fingers to heal.\n\n"
                + "THREE FINGERS\n"
                + "Tap to pause.\n\n"
                + "ENEMIES\n"
                + "Drone: a high wobbling whine, fast and fragile.\n"
                + "Brute: deep slow thumps, heavy damage.\n"
                + "Stalker: dry clicks, circles sideways, quiet.\n\n"
                + "Direction is in the stereo image: a sound on your left is louder in the left "
                + "ear. Distance is in the loudness and the brightness. Headphones help.");
        body.addView(t);
        body.addView(bigButton("Back", new View.OnClickListener() {
            public void onClick(View v) { showOnly(menuScreen); announce("Main menu."); }
        }));
        helpScreen = screen("How to play", body);
    }

    private void buildSettings() {
        LinearLayout body = column();
        rateLabel = heading("Voice speed: " + String.format("%.2f", prefs.rate()), 18);
        body.addView(rateLabel);
        SeekBar bar = new SeekBar(this);
        bar.setMax(90);
        bar.setProgress((int) ((prefs.rate() - 0.7f) * 100));
        bar.setContentDescription("Voice speed");
        bar.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(60)));
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            public void onProgressChanged(SeekBar sb, int p, boolean fromUser) {
                float rate = 0.7f + p / 100f;
                rateLabel.setText("Voice speed: " + String.format("%.2f", rate));
            }
            public void onStartTrackingTouch(SeekBar sb) { }
            public void onStopTrackingTouch(SeekBar sb) {
                float rate = 0.7f + sb.getProgress() / 100f;
                prefs.setRate(rate);
                speaker.setRate(rate);
                speaker.say("Voice speed set. Wave two. Health one hundred.", true, null, null);
            }
        });
        body.addView(bar);

        body.addView(heading("Difficulty", 18));
        RadioGroup rg = new RadioGroup(this);
        rg.setOrientation(RadioGroup.VERTICAL);
        String[] names = {"Relaxed", "Normal", "Hard"};
        for (int i = 0; i < names.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(1000 + i);
            rb.setText(names[i]);
            rb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
            rb.setMinHeight(dp(64));
            rb.setChecked(prefs.difficulty() == i);
            rg.addView(rb);
        }
        rg.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            public void onCheckedChanged(RadioGroup g, int id) {
                int level = id - 1000;
                prefs.setDifficulty(level);
                if (game != null) game.applyDifficulty(level);
                speaker.say((level == 0 ? "Relaxed" : level == 2 ? "Hard" : "Normal") + " difficulty.", true, null, null);
            }
        });
        body.addView(rg);

        body.addView(bigButton("Turn TalkBack off for play", new View.OnClickListener() {
            public void onClick(View v) {
                speaker.say("Turn TalkBack off while you play. The game speaks everything itself, "
                        + "and TalkBack would take the gestures.", true, null, null);
                try {
                    startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS));
                } catch (Throwable ignored) { }
            }
        }));
        body.addView(bigButton("Play the tutorial again", new View.OnClickListener() {
            public void onClick(View v) {
                prefs.resetTutorial();
                speaker.say("The tutorial will play next time you start.", true, null, null);
            }
        }));
        body.addView(bigButton("Back", new View.OnClickListener() {
            public void onClick(View v) { showOnly(menuScreen); announce("Main menu."); }
        }));
        settingsScreen = screen("Settings", body);
    }

    private void buildAbout() {
        LinearLayout body = column();
        TextView t = new TextView(this);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 17);
        t.setTextColor(Color.rgb(210, 218, 232));
        t.setText("Echo Strike 1.0\n\n"
                + "A first-person arena shooter played entirely by ear, built for Android.\n\n"
                + "Every sound you hear is generated by the game's own code when it starts: "
                + "no samples, no music files, no other game's audio. The voice comes from the "
                + "text-to-speech engine already on your phone.\n\n"
                + "It works with no connection at all. There is no account, no advertising, no "
                + "purchase and no permission to reach the internet.\n\n"
                + "The play area is hidden from TalkBack on purpose, because the game speaks "
                + "everything itself and TalkBack would swallow the gestures. The menus are "
                + "ordinary Android controls and work with TalkBack as usual.");
        body.addView(t);
        body.addView(bigButton("Back", new View.OnClickListener() {
            public void onClick(View v) { showOnly(menuScreen); announce("Main menu."); }
        }));
        aboutScreen = screen("About", body);
    }

    private void buildPause() {
        pauseOverlay = new LinearLayout(this);
        pauseOverlay.setOrientation(LinearLayout.VERTICAL);
        pauseOverlay.setBackgroundColor(Color.rgb(6, 8, 12));
        pauseOverlay.setPadding(dp(20), dp(40), dp(20), dp(20));
        pauseOverlay.addView(heading("Paused", 30));
        pauseOverlay.addView(bigButton("Resume", new View.OnClickListener() {
            public void onClick(View v) { resumeGame(); }
        }));
        pauseOverlay.addView(bigButton("Restart", new View.OnClickListener() {
            public void onClick(View v) { startPlay(false); }
        }));
        pauseOverlay.addView(bigButton("Main menu", new View.OnClickListener() {
            public void onClick(View v) { toMenu(); }
        }));
        pauseOverlay.setVisibility(View.GONE);
        root.addView(pauseOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    private void buildGameOver() {
        overOverlay = new LinearLayout(this);
        overOverlay.setOrientation(LinearLayout.VERTICAL);
        overOverlay.setBackgroundColor(Color.rgb(6, 8, 12));
        overOverlay.setPadding(dp(20), dp(40), dp(20), dp(20));
        overTitle = heading("Wave cleared", 30);
        overBody = heading("", 20);
        overBody.setTextColor(Color.rgb(190, 200, 215));
        overOverlay.addView(overTitle);
        overOverlay.addView(overBody);
        overOverlay.addView(bigButton("Play again", new View.OnClickListener() {
            public void onClick(View v) { startPlay(false); }
        }));
        overOverlay.addView(bigButton("Main menu", new View.OnClickListener() {
            public void onClick(View v) { toMenu(); }
        }));
        overOverlay.setVisibility(View.GONE);
        root.addView(overOverlay, new FrameLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
    }

    // ---- flow ------------------------------------------------------------

    private void showOnly(View screen) {
        View[] all = {menuScreen, helpScreen, settingsScreen, aboutScreen};
        for (View v : all) if (v != null) v.setVisibility(v == screen ? View.VISIBLE : View.GONE);
        if (screen == menuScreen) refreshFooter();
    }

    private void hideScreens() {
        View[] all = {menuScreen, helpScreen, settingsScreen, aboutScreen, pauseOverlay, overOverlay};
        for (View v : all) if (v != null) v.setVisibility(View.GONE);
    }

    private void refreshFooter() {
        if (footer == null) return;
        int bw = prefs.bestWave(), bs = prefs.bestScore();
        footer.setText(bw > 0
                ? "Best: wave " + bw + ", score " + bs + "."
                : "No runs yet. The tutorial is a good place to start.");
    }

    private void startPlay(boolean tutorial) {
        if (!tutorial && !prefs.tutorialDone()) tutorial = true;   // first run teaches itself
        hideScreens();
        if (game == null) {
            game = new GameView(this, bank, speaker, this);
            root.addView(game, 0, new FrameLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));
        }
        game.setVisibility(View.VISIBLE);
        game.applyDifficulty(prefs.difficulty());
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        speaker.stop();
        if (talkbackOn()) {
            speaker.say("TalkBack is on. Turn it off while you play: the game speaks everything "
                    + "itself and TalkBack would take your gestures. You can do it from Settings.",
                    true, null, null);
        }
        game.startGame(tutorial);
    }

    private void resumeGame() {
        pauseOverlay.setVisibility(View.GONE);
        if (game != null) {
            game.setPaused(false);
            announce("Resumed.");
        }
    }

    private void toMenu() {
        if (game != null) {
            game.stopGame();
            game.setVisibility(View.GONE);
        }
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        showOnly(menuScreen);
        announce("Main menu.");
    }

    // ---- GameView.Listener ----------------------------------------------

    public void onGameOver(int wave, int kills, int score) {
        prefs.recordResult(wave, score);
        overTitle.setText("Wave " + wave);
        overBody.setText("Kills " + kills + ". Score " + score + ".\n"
                + "Best: wave " + prefs.bestWave() + ", score " + prefs.bestScore() + ".");
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        overOverlay.setVisibility(View.VISIBLE);
        if (game != null) game.setVisibility(View.GONE);
        announce("Wave " + wave + ". Kills " + kills + ". Score " + score
                + ". Play again, or main menu.");
    }

    public void onPauseRequested() {
        if (game != null) game.setPaused(true);
        pauseOverlay.setVisibility(View.VISIBLE);
        announce("Paused. Resume, restart, or main menu.");
    }

    public void onTutorialFinished() {
        prefs.setTutorialDone();
        if (game != null) game.setVisibility(View.GONE);
        getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        showOnly(menuScreen);
        announce("Main menu.");
    }

    // ---- misc ------------------------------------------------------------

    private boolean talkbackOn() {
        AccessibilityManager am = (AccessibilityManager) getSystemService(ACCESSIBILITY_SERVICE);
        return am != null && am.isTouchExplorationEnabled();
    }

    /** The game speaks its own screen names, but stays quiet when TalkBack already reads them. */
    private void announce(String text) {
        if (speaker == null || talkbackOn()) return;
        speaker.say(text, true, null, null);
    }

    @Override
    public void onBackPressed() {
        if (pauseOverlay != null && pauseOverlay.getVisibility() == View.VISIBLE) {
            resumeGame();
            return;
        }
        if (game != null && game.getVisibility() == View.VISIBLE) {
            onPauseRequested();
            return;
        }
        if (menuScreen == null || menuScreen.getVisibility() != View.VISIBLE) {
            showOnly(menuScreen);
            announce("Main menu.");
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (game != null && game.getVisibility() == View.VISIBLE) onPauseRequested();
        if (speaker != null) speaker.stop();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (game != null) game.stopGame();
        if (speaker != null) speaker.shutdown();
    }
}
