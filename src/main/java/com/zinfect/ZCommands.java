package com.zinfect;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

public final class ZCommands {
    private ZCommands() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            LiteralArgumentBuilder<ServerCommandSource> start = CommandManager.literal("start")
                    .executes(ctx -> startMatch(ctx.getSource(), InfectionLevel.NORMAL));
            for (InfectionLevel l : InfectionLevel.values()) {
                start.then(CommandManager.literal(l.name().toLowerCase())
                        .executes(ctx -> startMatch(ctx.getSource(), l)));
            }

            LiteralArgumentBuilder<ServerCommandSource> root = CommandManager.literal("zinfect")
                    .then(start)
                    .then(CommandManager.literal("stop").executes(ctx -> {
                        Match.stop();
                        return 1;
                    }))
                    .then(CommandManager.literal("shop").executes(ctx -> {
                        ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                        ShopScreenHandler.open(p);
                        return 1;
                    }))
                    .then(CommandManager.literal("stars").executes(ctx -> {
                        ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                        PlayerData d = DataStore.get(p.getUuid());
                        ctx.getSource().sendFeedback(() -> Text.literal(
                                "Stars: " + d.stars + " | Guns unlocked: " + d.unlocked.size() + "/" + Guns.ALL.size()), false);
                        return 1;
                    }));

            if (ZInfect.DEBUG_COMMANDS) {
                root.then(CommandManager.literal("addstars")
                        .then(CommandManager.argument("amount", IntegerArgumentType.integer(1, 1000))
                                .executes(ctx -> {
                                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                                    int amount = IntegerArgumentType.getInteger(ctx, "amount");
                                    PlayerData d = DataStore.get(p.getUuid());
                                    d.stars += amount;
                                    DataStore.save();
                                    ctx.getSource().sendFeedback(() -> Text.literal("Stars: " + d.stars), false);
                                    return 1;
                                })));
                root.then(CommandManager.literal("unlockall").executes(ctx -> {
                    ServerPlayerEntity p = ctx.getSource().getPlayerOrThrow();
                    PlayerData d = DataStore.get(p.getUuid());
                    for (Gun g : Guns.ALL) d.unlocked.add(g.id());
                    DataStore.save();
                    ctx.getSource().sendFeedback(() -> Text.literal("All guns unlocked (debug)."), false);
                    return 1;
                }));
            }

            dispatcher.register(root);
        });
    }

    private static int startMatch(ServerCommandSource source, InfectionLevel level) {
        MinecraftServer server = source.getServer();
        String error = Match.start(server, level, server.getPlayerManager().getPlayerList());
        if (error != null) {
            source.sendFeedback(() -> Text.literal(error), false);
            return 0;
        }
        return 1;
    }
}
