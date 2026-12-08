package com.zinfect;

import net.minecraft.block.BlockState;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.attribute.EntityAttribute;
import net.minecraft.entity.attribute.EntityAttributeInstance;
import net.minecraft.entity.attribute.EntityAttributes;
import net.minecraft.entity.boss.BossBar;
import net.minecraft.entity.boss.ServerBossBar;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.ZombieEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.entry.RegistryEntry;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

import java.util.*;

/** The zombie survival match: timer, zombie spawning, difficulty, win/lose, stars. */
public final class Match {
    public static final int DURATION_TICKS = 20 * 60 * 10; // 10 minutes

    private static boolean running = false;
    private static InfectionLevel level = InfectionLevel.NORMAL;
    private static int ticks = 0;
    private static int kills = 0;
    private static MinecraftServer server;
    private static ServerBossBar bar;

    private static final Set<UUID> players = new HashSet<>();
    private static final Set<UUID> eliminated = new HashSet<>();
    private static final Set<UUID> zombies = new HashSet<>();
    private static final Map<UUID, Vec3d> lastPos = new HashMap<>();

    private Match() {}

    public static boolean isRunning() {
        return running;
    }

    /** Returns an error message, or null if the match started. */
    public static String start(MinecraftServer srv, InfectionLevel lvl, List<ServerPlayerEntity> participants) {
        if (running) return "A match is already running. Use /zinfect stop first.";
        if (participants.isEmpty()) return "No players to start a match with.";
        ServerWorld world = srv.getOverworld();
        if (world.getDifficulty() == net.minecraft.world.Difficulty.PEACEFUL) {
            return "World difficulty is Peaceful - zombies would vanish. Set it to Easy or higher.";
        }

        server = srv;
        level = lvl;
        ticks = 0;
        kills = 0;
        players.clear();
        eliminated.clear();
        zombies.clear();
        lastPos.clear();
        bar = new ServerBossBar(Text.literal("Zombie Infection"), BossBar.Color.RED, BossBar.Style.PROGRESS);

        for (ServerPlayerEntity p : participants) {
            players.add(p.getUuid());
            bar.addPlayer(p);
            p.setHealth(p.getMaxHealth());
            if (!hasGun(p)) {
                p.getInventory().insertStack(new ItemStack(Guns.ITEMS.get("glock17")));
            }
            p.sendMessage(Text.literal("INFECTION STARTED (" + lvl.label + ") - survive 10 minutes! Use /zinfect shop for guns.")
                    .formatted(Formatting.RED, Formatting.BOLD), false);
        }
        running = true;
        return null;
    }

    private static boolean hasGun(ServerPlayerEntity p) {
        for (int i = 0; i < p.getInventory().size(); i++) {
            if (p.getInventory().getStack(i).getItem() instanceof GunItem) return true;
        }
        return false;
    }

    public static void stop() {
        if (running) end(false, List.of(), "Match cancelled.");
    }

    public static void reset() {
        running = false;
        zombies.clear();
        players.clear();
        eliminated.clear();
        lastPos.clear();
        if (bar != null) bar.clearPlayers();
    }

    public static void onDeath(LivingEntity entity) {
        if (running && zombies.remove(entity.getUuid())) {
            kills++;
            lastPos.remove(entity.getUuid());
        }
    }

    public static void tick(MinecraftServer srv) {
        if (!running) return;
        ServerWorld world = srv.getOverworld();
        ticks++;

        List<ServerPlayerEntity> alive = new ArrayList<>();
        for (UUID id : players) {
            if (eliminated.contains(id)) continue;
            ServerPlayerEntity p = srv.getPlayerManager().getPlayer(id);
            if (p == null || !p.isAlive() || p.isSpectator()) {
                eliminated.add(id);
                if (p != null) bar.removePlayer(p);
            } else {
                alive.add(p);
            }
        }

        if (alive.isEmpty()) {
            end(false, alive, "Everyone was infected. You lost!");
            return;
        }
        if (ticks >= DURATION_TICKS) {
            end(true, alive, "You survived the infection!");
            return;
        }

        if (ticks % 10 == 0) {
            int left = (DURATION_TICKS - ticks) / 20;
            bar.setName(Text.literal(String.format("Infection (%s)  |  %02d:%02d left  |  Kills: %d",
                    level.label, left / 60, left % 60, kills)));
            bar.setPercent(1.0f - (float) ticks / DURATION_TICKS);
        }

        int interval = Math.max(8, level.spawnInterval - ticks / 600);
        if (ticks % interval == 0 && zombies.size() < level.maxZombies) {
            spawnZombie(world, alive);
        }
        if (ticks % 10 == 0) {
            aiTick(world, alive);
        }
    }

    private static void end(boolean won, List<ServerPlayerEntity> alive, String message) {
        running = false;
        ServerWorld world = server.getOverworld();
        for (UUID id : new ArrayList<>(zombies)) {
            Entity e = world.getEntity(id);
            if (e != null) e.discard();
        }
        zombies.clear();
        lastPos.clear();
        bar.clearPlayers();

        server.getPlayerManager().broadcast(
                Text.literal(message).formatted(won ? Formatting.GREEN : Formatting.RED, Formatting.BOLD), false);
        if (won) {
            for (ServerPlayerEntity p : alive) {
                PlayerData d = DataStore.get(p.getUuid());
                d.stars += 1;
                p.sendMessage(Text.literal("+1 star! You now have " + d.stars + " stars. Use /zinfect shop")
                        .formatted(Formatting.GOLD), false);
            }
            DataStore.save();
        }
    }

    // ---------------------------------------------------------------- zombies

    private static void spawnZombie(ServerWorld world, List<ServerPlayerEntity> alive) {
        var rand = world.getRandom();
        ServerPlayerEntity target = alive.get(rand.nextInt(alive.size()));

        for (int attempt = 0; attempt < 12; attempt++) {
            double angle = rand.nextDouble() * Math.PI * 2;
            double dist = 18 + rand.nextDouble() * 12;
            int x = (int) Math.floor(target.getX() + Math.cos(angle) * dist);
            int z = (int) Math.floor(target.getZ() + Math.sin(angle) * dist);
            if (!world.getChunkManager().isChunkLoaded(x >> 4, z >> 4)) continue;

            for (int dy = 4; dy >= -4; dy--) {
                BlockPos p = new BlockPos(x, target.getBlockY() + dy, z);
                if (isEmpty(world, p) && isEmpty(world, p.up()) && !isEmpty(world, p.down())) {
                    createZombie(world, p, target);
                    return;
                }
            }
        }
    }

    private static boolean isEmpty(ServerWorld world, BlockPos p) {
        return world.getBlockState(p).getCollisionShape(world, p).isEmpty();
    }

    private static void createZombie(ServerWorld world, BlockPos p, ServerPlayerEntity target) {
        ZombieEntity z = new ZombieEntity(world);
        z.setPosition(p.getX() + 0.5, p.getY(), p.getZ() + 0.5);
        z.setYaw(world.getRandom().nextFloat() * 360f);

        double progress = (double) ticks / DURATION_TICKS; // zombies get tougher over the match
        setAttr(z, EntityAttributes.ATTACK_DAMAGE, level.damage);
        setAttr(z, EntityAttributes.MAX_HEALTH, level.health * (1.0 + 0.5 * progress));
        setAttr(z, EntityAttributes.MOVEMENT_SPEED, level.speed);
        setAttr(z, EntityAttributes.FOLLOW_RANGE, 90.0);
        z.setHealth(z.getMaxHealth());
        z.addStatusEffect(new StatusEffectInstance(StatusEffects.FIRE_RESISTANCE, 20 * 60 * 30, 0, false, false));
        z.setTarget(target);
        world.spawnEntity(z);
        zombies.add(z.getUuid());
    }

    private static void setAttr(ZombieEntity z, RegistryEntry<EntityAttribute> attr, double value) {
        EntityAttributeInstance inst = z.getAttributeInstance(attr);
        if (inst != null) inst.setBaseValue(value);
    }

    private static void aiTick(ServerWorld world, List<ServerPlayerEntity> alive) {
        Iterator<UUID> it = zombies.iterator();
        while (it.hasNext()) {
            UUID id = it.next();
            Entity e = world.getEntity(id);
            if (!(e instanceof ZombieEntity z) || !z.isAlive()) {
                it.remove();
                lastPos.remove(id);
                continue;
            }

            LivingEntity tgt = z.getTarget();
            if (tgt == null || !tgt.isAlive()) {
                ServerPlayerEntity nearest = null;
                double best = Double.MAX_VALUE;
                for (ServerPlayerEntity p : alive) {
                    double d = z.squaredDistanceTo(p);
                    if (d < best) {
                        best = d;
                        nearest = p;
                    }
                }
                z.setTarget(nearest);
                tgt = nearest;
            }

            if (level.breakMode > 0 && tgt != null) {
                tryBreak(world, z, tgt, id);
            }
        }
    }

    /** Hard / Impossible: zombies that are stuck smash the blocks between them and their target. */
    private static void tryBreak(ServerWorld world, ZombieEntity z, LivingEntity tgt, UUID id) {
        Vec3d now = new Vec3d(z.getX(), z.getY(), z.getZ());
        Vec3d prev = lastPos.put(id, now);
        if (prev == null) return;
        if (Math.hypot(now.x - prev.x, now.z - prev.z) > 0.35) return; // still moving

        double dx = tgt.getX() - z.getX();
        double dz = tgt.getZ() - z.getZ();
        double dy = tgt.getY() - z.getY();
        if (Math.hypot(dx, dz) < 1.2 && Math.abs(dy) < 2) return;

        int sx = 0, sz = 0;
        if (Math.abs(dx) > Math.abs(dz)) sx = dx > 0 ? 1 : -1;
        else sz = dz > 0 ? 1 : -1;

        BlockPos feet = z.getBlockPos();
        BlockPos front = feet.add(sx, 0, sz);
        List<BlockPos> candidates = new ArrayList<>(List.of(front, front.up()));
        if (dy > 1.5) {
            candidates.add(feet.up(2));
            candidates.add(front.up(2));
        }
        if (dy < -1.5) candidates.add(feet.down());

        for (BlockPos p : candidates) {
            if (canBreak(world, p)) {
                world.breakBlock(p, false, z);
            }
        }
    }

    private static boolean canBreak(ServerWorld world, BlockPos p) {
        BlockState state = world.getBlockState(p);
        if (state.isAir() || state.getCollisionShape(world, p).isEmpty()) return false;
        float hardness = state.getHardness(world, p);
        if (hardness < 0) return false; // bedrock etc.
        if (level.breakMode == 1) return hardness <= 2.0f; // Hard: dirt, wood, glass, cobble...
        return true; // Impossible: everything breakable (obsidian included)
    }
}
