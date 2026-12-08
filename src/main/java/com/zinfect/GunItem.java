package com.zinfect;

import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.RaycastContext;
import net.minecraft.world.World;

import java.util.Optional;

/** A hitscan gun. Right-click (or hold right-click) to shoot. */
public class GunItem extends Item {
    private final Gun gun;

    public GunItem(Settings settings, Gun gun) {
        super(settings);
        this.gun = gun;
    }

    public Gun getGun() {
        return gun;
    }

    @Override
    public ActionResult use(World world, PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (user.getItemCooldownManager().isCoolingDown(stack)) {
            return ActionResult.FAIL;
        }
        if (world instanceof ServerWorld serverWorld) {
            for (int s = 0; s < gun.shotsPerUse(); s++) {
                fire(serverWorld, user);
            }
            float pitch = MathHelper.clamp(1.7f - (float) gun.damage() / 30f, 0.6f, 1.7f);
            world.playSound(null, user.getX(), user.getY(), user.getZ(),
                    SoundEvents.ENTITY_FIREWORK_ROCKET_BLAST, SoundCategory.PLAYERS, 1.2f, pitch);
        }
        user.getItemCooldownManager().set(stack, gun.effectiveCooldown());
        return ActionResult.SUCCESS;
    }

    private void fire(ServerWorld world, PlayerEntity player) {
        Vec3d eye = player.getEyePos();
        Vec3d look = player.getRotationVec(1.0f);

        for (int i = 0; i < gun.pellets(); i++) {
            Vec3d dir = look;
            if (gun.spread() > 0) {
                var r = world.getRandom();
                dir = look.add(
                        (r.nextDouble() - 0.5) * 2 * gun.spread(),
                        (r.nextDouble() - 0.5) * 2 * gun.spread(),
                        (r.nextDouble() - 0.5) * 2 * gun.spread()).normalize();
            }
            Vec3d end = eye.add(dir.multiply(gun.range()));

            // stop the bullet at walls
            HitResult blockHit = world.raycast(new RaycastContext(eye, end,
                    RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, player));
            if (blockHit.getType() != HitResult.Type.MISS) {
                end = blockHit.getPos();
            }

            // find the closest living thing along the bullet path (players are not hit)
            Box box = new Box(eye, end).expand(1.0);
            LivingEntity best = null;
            Vec3d bestPos = null;
            double bestDist = Double.MAX_VALUE;
            for (Entity ent : world.getOtherEntities(player, box,
                    e -> e instanceof LivingEntity && !(e instanceof PlayerEntity) && e.isAlive() && !e.isSpectator())) {
                Optional<Vec3d> hit = ent.getBoundingBox().expand(0.15).raycast(eye, end);
                if (hit.isPresent()) {
                    double d = eye.squaredDistanceTo(hit.get());
                    if (d < bestDist) {
                        bestDist = d;
                        best = (LivingEntity) ent;
                        bestPos = hit.get();
                    }
                }
            }

            if (best != null) {
                double dmg = gun.damage();
                if (bestPos.y >= best.getEyeY() - 0.2) {
                    dmg *= 2.0; // headshot
                }
                best.timeUntilRegen = 0; // let fast guns land every shot
                best.damage(world, world.getDamageSources().playerAttack(player), (float) dmg);
                end = bestPos;
            }

            // simple tracer
            double len = eye.distanceTo(end);
            for (double d = 1.5; d < len; d += 3.0) {
                Vec3d p = eye.add(dir.multiply(d));
                world.spawnParticles(ParticleTypes.CRIT, p.x, p.y - 0.1, p.z, 1, 0, 0, 0, 0);
            }
        }
    }
}
