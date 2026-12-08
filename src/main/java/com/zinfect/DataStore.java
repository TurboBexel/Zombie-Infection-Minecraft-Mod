package com.zinfect;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import net.fabricmc.loader.api.FabricLoader;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Saves stars + unlocked guns per player to config/zinfect-data.json */
public final class DataStore {
    private static final Logger LOG = LoggerFactory.getLogger("zinfect");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static Map<String, PlayerData> map = new HashMap<>();

    private DataStore() {}

    private static Path file() {
        return FabricLoader.getInstance().getConfigDir().resolve("zinfect-data.json");
    }

    public static void load() {
        try {
            Path f = file();
            if (Files.exists(f)) {
                try (Reader r = Files.newBufferedReader(f)) {
                    Map<String, PlayerData> m = GSON.fromJson(r, new TypeToken<Map<String, PlayerData>>() {}.getType());
                    if (m != null) map = m;
                }
            }
        } catch (Exception e) {
            LOG.error("Could not load zinfect data", e);
        }
    }

    public static void save() {
        try {
            Files.writeString(file(), GSON.toJson(map));
        } catch (Exception e) {
            LOG.error("Could not save zinfect data", e);
        }
    }

    public static PlayerData get(UUID id) {
        return map.computeIfAbsent(id.toString(), k -> {
            PlayerData d = new PlayerData();
            for (Gun g : Guns.ALL) {
                if (g.cost() == 0) d.unlocked.add(g.id());
            }
            return d;
        });
    }
}
