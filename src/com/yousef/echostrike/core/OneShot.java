package com.yousef.echostrike.core;

/** A non-looping positional sound: a gunshot, a hit, a footfall, a wave horn. */
public final class OneShot {
    public Sound sound;
    public float x, z;
    public float gain = 1f;
    public int cursor;
    public boolean active;
    float gl, gr, coef, lp;
}
