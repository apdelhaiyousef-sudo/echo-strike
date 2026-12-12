package com.yousef.echostrike.core;

/** A weapon: damage, spread, magazine, cadence and its own synthesised report. */
public final class Weapon {
    public final String name;
    public final float damage;
    public final int pellets;
    public final float spreadRad;
    public final int magSize;
    public final float fireInterval;
    public final float reloadTime;
    public final float range;
    public final boolean auto;
    public int ammo;

    public Weapon(String name, float damage, int pellets, float spreadRad, int magSize,
                  float fireInterval, float reloadTime, float range, boolean auto) {
        this.name = name;
        this.damage = damage;
        this.pellets = pellets;
        this.spreadRad = spreadRad;
        this.magSize = magSize;
        this.fireInterval = fireInterval;
        this.reloadTime = reloadTime;
        this.range = range;
        this.auto = auto;
        this.ammo = magSize;
    }

    public String ammoWord() { return pellets > 1 ? "shells" : "rounds"; }
}
