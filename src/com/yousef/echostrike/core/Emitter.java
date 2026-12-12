package com.yousef.echostrike.core;

/** A looping positional sound source in the world, one per living enemy. */
public final class Emitter {
    public Sound sound;
    public volatile float x;
    public volatile float z;
    public volatile boolean active;
    public volatile float volume = 1f;
    /** Footstep / attack sounds the enemy triggers are one-shots, not part of this. */
    public Emitter(Sound sound) { this.sound = sound; }
}
