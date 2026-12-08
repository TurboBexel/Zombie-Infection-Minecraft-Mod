package com.zinfect;

/** The 4 difficulties. Tweak the numbers here. breakMode: 0 = none, 1 = weak blocks, 2 = everything breakable. */
public enum InfectionLevel {
    //     label        dmg  hp    speed  max  spawnEvery breakMode
    EASY("Easy",        2.0, 16.0, 0.21, 15, 60, 0),
    NORMAL("Normal",    3.0, 20.0, 0.23, 25, 40, 0),
    HARD("Hard",        5.0, 24.0, 0.25, 35, 30, 1),
    IMPOSSIBLE("Impossible", 8.0, 30.0, 0.28, 50, 20, 2);

    public final String label;
    public final double damage;
    public final double health;
    public final double speed;
    public final int maxZombies;
    public final int spawnInterval;
    public final int breakMode;

    InfectionLevel(String label, double damage, double health, double speed,
                   int maxZombies, int spawnInterval, int breakMode) {
        this.label = label;
        this.damage = damage;
        this.health = health;
        this.speed = speed;
        this.maxZombies = maxZombies;
        this.spawnInterval = spawnInterval;
        this.breakMode = breakMode;
    }
}
