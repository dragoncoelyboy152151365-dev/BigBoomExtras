package com.bigboomextras;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.decoration.ArmorStandEntity;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraft.world.explosion.Explosion;

import java.util.ArrayList;
import java.util.List;

/**
 * Manages the visual black hole structure and its behaviour.
 * Called every tick from BlackholeManager.
 */
public class BlackholeEntity {

    public final Vec3d center;
    public final boolean blockPickup;
    public final ServerWorld world;

    private int ticksAlive = 0;
    private static final int LIFETIME_TICKS = 7 * 20; // 7 seconds

    /** Blocks we have picked up */
    private final List<BlockPos> stolenBlocks = new ArrayList<>();
    /** Armour stands used to render the spinning ring visually */
    private final List<ArmorStandEntity> ringStands = new ArrayList<>();

    private double ringAngle = 0.0;

    public BlackholeEntity(ServerWorld world, Vec3d center, boolean blockPickup) {
        this.world = world;
        this.center = center;
        this.blockPickup = blockPickup;
        spawnVisuals();
        doSpawnExplosion();
    }

    // -----------------------------------------------------------------------
    // Tick
    // -----------------------------------------------------------------------

    public boolean tick() {
        ticksAlive++;

        if (ticksAlive >= LIFETIME_TICKS) {
            collapse();
            return true; // done
        }

        updateRingVisuals();
        pullEntities();
        if (blockPickup) pickUpBlocks();
        spawnParticles();

        return false;
    }

    // -----------------------------------------------------------------------
    // Spawn helpers
    // -----------------------------------------------------------------------

    private void doSpawnExplosion() {
        // Big spawn explosion – power 10, 10-block radius feel
        world.createExplosion(null, center.x, center.y, center.z,
                10f, true, World.ExplosionSourceType.TNT);
    }

    private void spawnVisuals() {
        // Place black concrete sphere (radius 3) as the visual core
        int coreRadius = 3;
        BlockPos centerPos = BlockPos.ofFloored(center);
        for (int dx = -coreRadius; dx <= coreRadius; dx++) {
            for (int dy = -coreRadius; dy <= coreRadius; dy++) {
                for (int dz = -coreRadius; dz <= coreRadius; dz++) {
                    if (dx * dx + dy * dy + dz * dz <= coreRadius * coreRadius) {
                        BlockPos bp = centerPos.add(dx, dy, dz);
                        world.setBlockState(bp, Blocks.BLACK_CONCRETE.getDefaultState());
                    }
                }
            }
        }

        // Horizontal orange ring of blocks at equator (radius 5)
        int ringRadius = 5;
        for (int deg = 0; deg < 360; deg += 15) {
            double rad = Math.toRadians(deg);
            int rx = (int) Math.round(Math.cos(rad) * ringRadius);
            int rz = (int) Math.round(Math.sin(rad) * ringRadius);
            BlockPos ringPos = centerPos.add(rx, 0, rz);
            world.setBlockState(ringPos, Blocks.ORANGE_CONCRETE.getDefaultState());

            // Orange stained glass panes just outside the ring
            BlockPos panePos = centerPos.add(
                    (int) Math.round(Math.cos(rad) * (ringRadius + 1)),
                    0,
                    (int) Math.round(Math.sin(rad) * (ringRadius + 1)));
            world.setBlockState(panePos, Blocks.ORANGE_STAINED_GLASS_PANE.getDefaultState());
        }
    }

    // -----------------------------------------------------------------------
    // Per-tick visuals
    // -----------------------------------------------------------------------

    private void updateRingVisuals() {
        // Spawn rotating orange particle ring to simulate spinning
        ringAngle += 15; // degrees per tick
        if (ringAngle >= 360) ringAngle -= 360;

        int ringRadius = 6;
        BlockPos centerPos = BlockPos.ofFloored(center);
        for (int i = 0; i < 12; i++) {
            double angle = Math.toRadians(ringAngle + i * 30);
            double px = center.x + Math.cos(angle) * ringRadius;
            double py = center.y + 0.5;
            double pz = center.z + Math.sin(angle) * ringRadius;
            world.spawnParticles(ParticleTypes.FLAME, px, py, pz, 1, 0, 0, 0, 0.05);
        }
    }

    private void spawnParticles() {
        // Swirling dark/smoke particles around the core
        for (int i = 0; i < 8; i++) {
            double angle = world.getRandom().nextDouble() * Math.PI * 2;
            double dist = world.getRandom().nextDouble() * 4;
            world.spawnParticles(ParticleTypes.SMOKE,
                    center.x + Math.cos(angle) * dist,
                    center.y + world.getRandom().nextDouble() * 2 - 1,
                    center.z + Math.sin(angle) * dist,
                    1, 0, 0, 0, 0.01);
        }
        // Portal-like particles inside
        for (int i = 0; i < 4; i++) {
            world.spawnParticles(ParticleTypes.PORTAL,
                    center.x + (world.getRandom().nextDouble() - 0.5) * 3,
                    center.y + (world.getRandom().nextDouble() - 0.5) * 3,
                    center.z + (world.getRandom().nextDouble() - 0.5) * 3,
                    1, 0, 0.5, 0, 0.2);
        }
    }

    // -----------------------------------------------------------------------
    // Gravity / pull
    // -----------------------------------------------------------------------

    private void pullEntities() {
        double pullRadius = 30.0;
        Box searchBox = Box.of(center, pullRadius * 2, pullRadius * 2, pullRadius * 2);
        List<Entity> nearby = world.getEntitiesByClass(Entity.class, searchBox, e -> true);

        for (Entity entity : nearby) {
            double dist = entity.getPos().distanceTo(center);
            if (dist > pullRadius || dist < 0.5) continue;

            // Pull vector towards center
            Vec3d toCenter = center.subtract(entity.getPos()).normalize();
            double strength = 0.6 * (1.0 - dist / pullRadius) + 0.2;
            entity.setVelocity(entity.getVelocity().add(toCenter.multiply(strength)));
            entity.velocityModified = true;

            // Damage living entities that are close
            if (entity instanceof LivingEntity le && dist < 5) {
                le.damage(world.getDamageSources().generic(), 2.0f);
            }
        }
    }

    // -----------------------------------------------------------------------
    // Block pickup
    // -----------------------------------------------------------------------

    private void pickUpBlocks() {
        if (ticksAlive % 10 != 0) return; // only every 10 ticks
        int pickRadius = 8;
        BlockPos centerPos = BlockPos.ofFloored(center);

        for (int dx = -pickRadius; dx <= pickRadius; dx++) {
            for (int dy = -pickRadius; dy <= pickRadius; dy++) {
                for (int dz = -pickRadius; dz <= pickRadius; dz++) {
                    if (stolenBlocks.size() >= 200) return;
                    BlockPos bp = centerPos.add(dx, dy, dz);
                    BlockState state = world.getBlockState(bp);
                    if (!state.isAir() && state.getBlock() != Blocks.BEDROCK
                            && state.getBlock() != Blocks.BLACK_CONCRETE
                            && state.getBlock() != Blocks.ORANGE_CONCRETE
                            && state.getBlock() != Blocks.ORANGE_STAINED_GLASS_PANE) {
                        stolenBlocks.add(bp);
                        world.setBlockState(bp, Blocks.AIR.getDefaultState());
                    }
                }
            }
        }
    }

    // -----------------------------------------------------------------------
    // Collapse
    // -----------------------------------------------------------------------

    private void collapse() {
        // Remove core blocks
        int coreRadius = 4;
        BlockPos centerPos = BlockPos.ofFloored(center);
        for (int dx = -coreRadius; dx <= coreRadius; dx++) {
            for (int dy = -coreRadius; dy <= coreRadius; dy++) {
                for (int dz = -coreRadius; dz <= coreRadius; dz++) {
                    if (dx * dx + dy * dy + dz * dz <= coreRadius * coreRadius) {
                        world.setBlockState(centerPos.add(dx, dy, dz), Blocks.AIR.getDefaultState());
                    }
                }
            }
        }
        // Remove ring blocks
        int ringRadius = 7;
        for (int deg = 0; deg < 360; deg += 15) {
            double rad = Math.toRadians(deg);
            world.setBlockState(centerPos.add(
                    (int) Math.round(Math.cos(rad) * ringRadius), 0,
                    (int) Math.round(Math.sin(rad) * ringRadius)), Blocks.AIR.getDefaultState());
            world.setBlockState(centerPos.add(
                    (int) Math.round(Math.cos(rad) * (ringRadius + 1)), 0,
                    (int) Math.round(Math.sin(rad) * (ringRadius + 1))), Blocks.AIR.getDefaultState());
        }

        // Fling everything outward
        double flingRadius = 35.0;
        Box searchBox = Box.of(center, flingRadius * 2, flingRadius * 2, flingRadius * 2);
        List<Entity> nearby = world.getEntitiesByClass(Entity.class, searchBox, e -> true);
        for (Entity entity : nearby) {
            Vec3d away = entity.getPos().subtract(center).normalize();
            double force = 3.5 + world.getRandom().nextDouble() * 2.5;
            entity.setVelocity(away.multiply(force).add(0, 1.5, 0));
            entity.velocityModified = true;
            if (entity instanceof LivingEntity le) {
                le.damage(world.getDamageSources().explosion(null, null), 40.0f);
            }
        }

        // Massive collapse explosion
        world.createExplosion(null, center.x, center.y, center.z,
                15f, true, World.ExplosionSourceType.TNT);

        // Fling stolen blocks outward
        if (blockPickup) {
            for (BlockPos bp : stolenBlocks) {
                double angle = world.getRandom().nextDouble() * Math.PI * 2;
                double angle2 = (world.getRandom().nextDouble() - 0.3) * Math.PI;
                double force = 1.5 + world.getRandom().nextDouble() * 3.0;
                BlockPos target = centerPos.add(
                        (int) (Math.cos(angle) * Math.cos(angle2) * 15),
                        (int) (Math.sin(angle2) * 10 + 5),
                        (int) (Math.sin(angle) * Math.cos(angle2) * 15));
                world.setBlockState(target, world.getBlockState(bp).isAir()
                        ? Blocks.COBBLESTONE.getDefaultState()
                        : world.getBlockState(bp));
            }
        }

        // Big flash of particles at collapse
        world.spawnParticles(ParticleTypes.EXPLOSION_EMITTER,
                center.x, center.y, center.z, 10, 5, 5, 5, 1.0);

        world.playSound(null, centerPos,
                SoundEvents.ENTITY_GENERIC_EXPLODE.value(),
                SoundCategory.BLOCKS, 10.0f, 0.5f);
    }
}
