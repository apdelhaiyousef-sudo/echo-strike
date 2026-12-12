package com.yousef.echostrike.core;

/**
 * Every sound in Echo Strike, synthesised from oscillators and noise at startup.
 * No audio files ship with the app and nothing is sampled from another game.
 */
public final class SoundBank {

    public final Sound droneLoop;      // drone: high wobbling whine, loops while alive
    public final Sound bruteStep;      // brute: deep footfall
    public final Sound bruteBreath;    // brute: low growl
    public final Sound stalkerTick;    // stalker: dry double click
    public final Sound pistolShot;
    public final Sound rifleShot;
    public final Sound shotgunShot;
    public final Sound hitSound;
    public final Sound killSound;
    public final Sound reloadSound;
    public final Sound healSound;
    public final Sound hurtSound;
    public final Sound emptyClick;
    public final Sound waveHorn;
    public final Sound uiBlip;
    public final Sound playerDeath;
    public final Sound spawnWarp;
    public final Sound footstep;

    public SoundBank() {
        // --- enemy signatures -------------------------------------------------
        // Drone: a bright sawtooth with a 7 Hz wobble. The wobble rate makes it
        // easy to tell apart from the stalker's clicks even at a distance.
        float[] d = Synth.tone(660, 0.80, 2, 0.5, 0.02);
        d = Synth.tremolo(d, 7, 0.45);
        d = Synth.lowpass(d, 3200);
        d = Synth.add(d, Synth.gain(Synth.lowpass(Synth.noise(0.80, 11), 2200), 0.10), 0);
        droneLoop = new Sound(Synth.scaleTo(Synth.defade(d, 0.03), 0.55), true, 0.85f);

        // Brute: a 60 Hz thump with a soft noise body, plus a gravel growl.
        float[] bs = Synth.thump(95, 42, 0.55, 0.9);
        bs = Synth.add(bs, Synth.gain(Synth.lowpass(Synth.noise(0.55, 21), 380), 0.45), 0);
        bruteStep = new Sound(Synth.scaleTo(Synth.defade(bs, 0.01), 0.9), false, 1.0f);

        float[] bg = Synth.ring(Synth.lowpass(Synth.noise(0.7, 22), 500), 38, 0.6);
        bruteBreath = new Sound(Synth.scaleTo(Synth.defade(bg, 0.05), 0.5), false, 0.8f);

        // Stalker: two dry clicks, thin and high. Quiet by design.
        float[] tick = Synth.silence(0.30);
        float[] c1 = Synth.gain(Synth.highpass(Synth.noise(0.02, 31), 2600), 0.9);
        Synth.add(tick, c1, 0);
        Synth.add(tick, c1, Synth.frames(0.10));
        stalkerTick = new Sound(Synth.scaleTo(Synth.defade(tick, 0.004), 0.65), false, 0.75f);

        // --- weapons ----------------------------------------------------------
        float[] p = Synth.silence(0.26);
        Synth.add(p, Synth.gain(Synth.highpass(Synth.noise(0.05, 41), 900), 0.85), 0);
        Synth.add(p, Synth.thump(190, 65, 0.18, 0.8), Synth.frames(0.005));
        pistolShot = new Sound(Synth.scaleTo(Synth.defade(p, 0.005), 0.9), false, 1.0f);

        float[] r = Synth.silence(0.20);
        Synth.add(r, Synth.gain(Synth.highpass(Synth.noise(0.035, 51), 1500), 0.9), 0);
        Synth.add(r, Synth.thump(150, 70, 0.10, 0.7), 0);
        rifleShot = new Sound(Synth.scaleTo(Synth.defade(r, 0.004), 0.85), false, 0.95f);

        float[] sh = Synth.silence(0.50);
        Synth.add(sh, Synth.gain(Synth.lowpass(Synth.noise(0.32, 61), 1900), 0.95), 0);
        Synth.add(sh, Synth.thump(130, 38, 0.40, 0.95), 0);
        shotgunShot = new Sound(Synth.scaleTo(Synth.defade(sh, 0.008), 1.0), false, 1.0f);

        // --- feedback ---------------------------------------------------------
        float[] h = Synth.silence(0.16);
        Synth.add(h, Synth.gain(Synth.highpass(Synth.lowpass(Synth.noise(0.10, 71), 2600), 500), 0.9), 0);
        Synth.add(h, Synth.thump(320, 140, 0.10, 0.6), 0);
        hitSound = new Sound(Synth.scaleTo(Synth.defade(h, 0.004), 0.8), false, 0.95f);

        float[] k = Synth.sweep(420, 70, 0.42, 2, 0.8);
        k = Synth.add(k, Synth.gain(Synth.lowpass(Synth.noise(0.42, 81), 900), 0.35), 0);
        killSound = new Sound(Synth.scaleTo(Synth.defade(k, 0.01), 0.85), false, 0.9f);

        float[] rl = Synth.silence(0.65);
        float[] click = Synth.gain(Synth.highpass(Synth.noise(0.025, 91), 1800), 0.8);
        Synth.add(rl, click, 0);
        Synth.add(rl, click, Synth.frames(0.14));
        Synth.add(rl, click, Synth.frames(0.30));
        Synth.add(rl, Synth.thump(240, 120, 0.08, 0.4), Synth.frames(0.50));
        reloadSound = new Sound(Synth.scaleTo(Synth.defade(rl, 0.004), 0.7), false, 0.9f);

        float[] hl = Synth.concat(
                Synth.tone(523, 0.20, 0, 0.5, 0.01),
                Synth.tone(784, 0.32, 0, 0.5, 0.01));
        healSound = new Sound(Synth.scaleTo(Synth.defade(hl, 0.01), 0.6), false, 0.85f);

        float[] hu = Synth.silence(0.38);
        Synth.add(hu, Synth.thump(120, 48, 0.30, 0.9), 0);
        Synth.add(hu, Synth.gain(Synth.lowpass(Synth.noise(0.30, 101), 800), 0.5), 0);
        Synth.add(hu, Synth.gain(Synth.tone(1800, 0.06, 0, 0.3, 0.002), 0.5), 0);
        hurtSound = new Sound(Synth.scaleTo(Synth.defade(hu, 0.006), 0.9), false, 1.0f);

        float[] ec = Synth.gain(Synth.highpass(Synth.noise(0.05, 111), 2200), 0.7);
        emptyClick = new Sound(Synth.scaleTo(ec, 0.5), false, 0.9f);

        float[] wh = Synth.concat(
                Synth.sweep(170, 300, 0.45, 1, 0.5),
                Synth.sweep(280, 480, 0.45, 1, 0.5));
        waveHorn = new Sound(Synth.scaleTo(Synth.defade(wh, 0.02), 0.55), false, 0.8f);

        float[] bl = Synth.tone(880, 0.09, 0, 0.4, 0.005);
        uiBlip = new Sound(Synth.scaleTo(bl, 0.4), false, 0.8f);

        float[] pd = Synth.lowpass(Synth.sweep(300, 55, 1.1, 2, 0.8), 1200);
        playerDeath = new Sound(Synth.scaleTo(Synth.defade(pd, 0.02), 0.8), false, 0.9f);

        float[] sw = Synth.sweep(200, 900, 0.5, 1, 0.4);
        spawnWarp = new Sound(Synth.scaleTo(Synth.defade(sw, 0.02), 0.4), false, 0.7f);

        float[] fs = Synth.gain(Synth.lowpass(Synth.noise(0.14, 121), 600), 0.7);
        footstep = new Sound(Synth.scaleTo(Synth.defade(fs, 0.01), 0.5), false, 0.6f);
    }
}
