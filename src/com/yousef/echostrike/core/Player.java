package com.yousef.echostrike.core;

public final class Player {
    public static final float MAX_HEALTH = 100f;
    public static final float WALK_SPEED = 3.1f;
    public static final float TURN_SPEED = 2.2f; // radians per second at full stick

    public float x, z, yaw;
    public float health = MAX_HEALTH;
    public int medkits = 2;
    public final Weapon[] weapons;
    public int weaponIndex;
    public float fireCooldown;
    public float reloadLeft;
    public float reloadTotal;
    public boolean walking;
    public boolean ammoWarned;

    public Player() {
        weapons = new Weapon[]{
                new Weapon("Pistol", 22f, 1, 0.20f, 12, 0.38f, 1.2f, 32f, false),
                new Weapon("Rifle", 12f, 1, 0.17f, 30, 0.11f, 1.8f, 36f, true),
                new Weapon("Shotgun", 15f, 3, 0.45f, 6, 0.85f, 2.2f, 18f, false)
        };
    }

    public Weapon weapon() { return weapons[weaponIndex]; }
    public boolean reloading() { return reloadLeft > 0f; }

    public void reset() {
        x = 0; z = 0; yaw = 0;
        health = MAX_HEALTH;
        medkits = 2;
        weaponIndex = 0;
        fireCooldown = 0;
        reloadLeft = 0;
        reloadTotal = 0;
        walking = false;
        ammoWarned = false;
        for (Weapon w : weapons) w.ammo = w.magSize;
    }
}
