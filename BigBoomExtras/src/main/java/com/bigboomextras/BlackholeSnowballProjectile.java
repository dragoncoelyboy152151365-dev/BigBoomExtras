package com.bigboomextras;

import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityType;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

/**
 * A regular snowball that, on impact, spawns a BlackholeEntity.
 * We extend SnowballEntity so vanilla handles all the physics for us.
 */
public class BlackholeSnowballProjectile extends SnowballEntity {

    private final boolean blockPickup;

    public BlackholeSnowballProjectile(ServerWorld world, LivingEntity owner, boolean blockPickup) {
        super(world, owner);
        this.blockPickup = blockPickup;
    }

    @Override
    protected void onCollision(HitResult hitResult) {
        // Don't call super – we replace the normal snowball impact
        if (getWorld() instanceof ServerWorld serverWorld) {
            Vec3d impactPos;
            if (hitResult.getType() == HitResult.Type.BLOCK) {
                BlockHitResult blockHit = (BlockHitResult) hitResult;
                impactPos = Vec3d.ofCenter(blockHit.getBlockPos());
            } else {
                impactPos = hitResult.getPos();
            }

            BlackholeManager.spawnBlackhole(serverWorld, impactPos, blockPickup);
        }
        // Remove the projectile entity
        this.discard();
    }

    @Override
    protected void onEntityHit(EntityHitResult entityHitResult) {
        // Also trigger on entity hit
        if (getWorld() instanceof ServerWorld serverWorld) {
            Vec3d impactPos = entityHitResult.getPos();
            BlackholeManager.spawnBlackhole(serverWorld, impactPos, blockPickup);
        }
        this.discard();
    }
}
