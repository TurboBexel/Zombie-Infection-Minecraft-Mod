package com.zinfect;

/** Stats for one gun. Every gun in the mod is just one of these entries (see Guns.java). */
public record Gun(String id, String name, String category, double damage, int cooldown,
                  double range, int pellets, double spread, boolean auto, int cost) {

    /** Minecraft repeats right-click about every 4 ticks, so fast guns fire several shots per click. */
    public int shotsPerUse() {
        return (auto && cooldown < 4) ? 4 / cooldown : 1;
    }

    public int effectiveCooldown() {
        return Math.max(cooldown, 4);
    }

    public double shotsPerSecond() {
        return shotsPerUse() * 20.0 / effectiveCooldown();
    }
}
