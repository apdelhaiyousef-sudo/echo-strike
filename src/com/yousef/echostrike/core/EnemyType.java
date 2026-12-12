package com.yousef.echostrike.core;

/** The three enemy kinds. Each one sounds different and moves differently. */
public enum EnemyType {
    /** Fast, fragile, whines continuously so it can be tracked by ear. */
    DRONE("Drone", 30f, 3.2f, 6f, 0.85f, 0.0f, 0.55f),
    /** Slow, heavy, thumping footsteps and a big hit. */
    BRUTE("Brute", 95f, 1.55f, 18f, 1.7f, 0.95f, 1.0f),
    /** Circles sideways, quiet dry clicks, easy to lose track of. */
    STALKER("Stalker", 45f, 2.5f, 9f, 1.1f, 1.35f, 0.62f);

    public final String label;
    public final float maxHealth;
    public final float speed;
    public final float damage;
    public final float attackInterval;
    /** Seconds between tracking sounds. 0 means the enemy loops a continuous sound. */
    public final float markerInterval;
    public final float volume;

    EnemyType(String label, float maxHealth, float speed, float damage,
              float attackInterval, float markerInterval, float volume) {
        this.label = label;
        this.maxHealth = maxHealth;
        this.speed = speed;
        this.damage = damage;
        this.attackInterval = attackInterval;
        this.markerInterval = markerInterval;
        this.volume = volume;
    }
}
