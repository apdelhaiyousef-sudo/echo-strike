package com.yousef.echostrike.core;

public final class Enemy {
    public final EnemyType type;
    public float x, z;
    public float health;
    public boolean alive = true;
    public float attackTimer;
    public float markerTimer;
    public float strafeSign = 1f;
    public int slot;

    public Enemy(EnemyType type, float x, float z) {
        this.type = type;
        this.x = x;
        this.z = z;
        this.health = type.maxHealth;
        this.attackTimer = type.attackInterval * 0.6f;
        this.markerTimer = 0.15f;
    }

    public void reset(EnemyType type, float x, float z, float healthScale) {
        this.health = type.maxHealth * healthScale;
        this.x = x;
        this.z = z;
        this.alive = true;
        this.attackTimer = type.attackInterval * 0.6f;
        this.markerTimer = 0.2f;
    }
}
