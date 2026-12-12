package com.yousef.echostrike.core;

/** A mono PCM sound at SoundBank.RATE, generated at runtime by Synth. */
public final class Sound {
    public final float[] pcm;
    public final boolean loop;
    public final float gain;

    public Sound(float[] pcm, boolean loop, float gain) {
        this.pcm = pcm;
        this.loop = loop;
        this.gain = gain;
    }
}
