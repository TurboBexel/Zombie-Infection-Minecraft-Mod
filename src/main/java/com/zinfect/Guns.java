package com.zinfect;

import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.registry.RegistryKey;
import net.minecraft.registry.RegistryKeys;
import net.minecraft.util.Identifier;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** All 30 guns. (Generated - edit the numbers freely: damage, cooldown ticks, range, pellets, spread, auto, star cost.) */
public final class Guns {
    public static final List<Gun> ALL = List.of(
        new Gun("glock17", "Glock 17", "Pistol", 4, 4, 40, 1, 0.01, false, 0),
        new Gun("m1911", "M1911", "Pistol", 5, 6, 40, 1, 0.01, false, 0),
        new Gun("python", "Colt Python", "Pistol", 8, 12, 50, 1, 0.005, false, 1),
        new Gun("deagle", "Desert Eagle", "Pistol", 10, 10, 50, 1, 0.01, false, 2),
        new Gun("mp5", "MP5", "SMG", 3.5, 2, 45, 1, 0.02, true, 2),
        new Gun("uzi", "Uzi", "SMG", 2.5, 1, 40, 1, 0.03, true, 2),
        new Gun("p90", "P90", "SMG", 3.5, 2, 50, 1, 0.02, true, 3),
        new Gun("vector", "KRISS Vector", "SMG", 3, 1, 45, 1, 0.025, true, 4),
        new Gun("pump", "Pump Shotgun", "Shotgun", 2.5, 20, 20, 8, 0.08, false, 3),
        new Gun("spas12", "SPAS-12", "Shotgun", 2.5, 12, 20, 8, 0.08, false, 5),
        new Gun("dbarrel", "Double Barrel", "Shotgun", 3, 25, 18, 12, 0.1, false, 4),
        new Gun("ak47", "AK-47", "Assault Rifle", 5, 3, 70, 1, 0.015, true, 4),
        new Gun("m4a1", "M4A1", "Assault Rifle", 4.5, 2, 75, 1, 0.012, true, 4),
        new Gun("scarh", "SCAR-H", "Assault Rifle", 6, 3, 80, 1, 0.01, true, 6),
        new Gun("aug", "AUG", "Assault Rifle", 4.5, 2, 80, 1, 0.01, true, 5),
        new Gun("famas", "FAMAS", "Assault Rifle", 4, 2, 75, 1, 0.012, true, 5),
        new Gun("g36", "G36C", "Assault Rifle", 4.5, 2, 75, 1, 0.012, true, 5),
        new Gun("m249", "M249 SAW", "LMG", 4.5, 1, 70, 1, 0.03, true, 7),
        new Gun("pkm", "PKM", "LMG", 6, 2, 75, 1, 0.025, true, 8),
        new Gun("sks", "SKS", "Marksman Rifle", 8, 6, 90, 1, 0.004, false, 5),
        new Gun("dragunov", "Dragunov SVD", "Marksman Rifle", 12, 8, 110, 1, 0.002, false, 7),
        new Gun("kar98k", "Kar98k", "Sniper Rifle", 16, 30, 120, 1, 0.0, false, 6),
        new Gun("m24", "M24", "Sniper Rifle", 18, 28, 130, 1, 0.0, false, 8),
        new Gun("awp", "AWP", "Sniper Rifle", 30, 38, 150, 1, 0.0, false, 10),
        new Gun("m82", "Barrett M82", "Sniper Rifle", 26, 20, 150, 1, 0.0, false, 12),
        new Gun("gm6lynx", "GM6 Lynx", "Sniper Rifle", 34, 30, 160, 1, 0.0, false, 14),
        new Gun("minigun", "Minigun", "Heavy", 3, 1, 70, 1, 0.05, true, 15),
        new Gun("gauss", "Gauss Rifle", "Heavy", 20, 25, 150, 1, 0.0, false, 12),
        new Gun("railgun", "Railgun", "Heavy", 40, 50, 200, 1, 0.0, false, 18),
        new Gun("plasma", "Plasma Rifle", "Heavy", 7, 2, 80, 1, 0.01, true, 20)
    );

    public static final Map<String, GunItem> ITEMS = new LinkedHashMap<>();

    private Guns() {}

    public static void register() {
        for (Gun g : ALL) {
            Identifier id = Identifier.of(ZInfect.MOD_ID, g.id());
            RegistryKey<Item> key = RegistryKey.of(RegistryKeys.ITEM, id);
            GunItem item = new GunItem(new Item.Settings().registryKey(key).maxCount(1), g);
            Registry.register(Registries.ITEM, key, item);
            ITEMS.put(g.id(), item);
        }
    }
}
