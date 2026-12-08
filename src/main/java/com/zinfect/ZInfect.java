package com.zinfect;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.ItemGroups;

public class ZInfect implements ModInitializer {
    public static final String MOD_ID = "zinfect";

    /** Testing helper commands (/zinfect addstars, /zinfect unlockall). Set to false before you release! */
    public static final boolean DEBUG_COMMANDS = true;

    @Override
    public void onInitialize() {
        DataStore.load();
        Guns.register();

        ItemGroupEvents.modifyEntriesEvent(ItemGroups.COMBAT).register(entries -> {
            for (GunItem item : Guns.ITEMS.values()) {
                entries.add(item);
            }
        });

        ZCommands.register();
        ServerTickEvents.END_SERVER_TICK.register(Match::tick);
        ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> Match.onDeath(entity));
        ServerLifecycleEvents.SERVER_STOPPING.register(server -> Match.reset());
    }
}
