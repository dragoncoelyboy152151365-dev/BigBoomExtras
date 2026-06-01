package com.bigboomextras;

import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.projectile.thrown.SnowballEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;

/**
 * Listens for snowball throws and, when the item is a Blackhole snowball,
 * intercepts the landing to spawn a BlackholeEntity instead of the normal
 * snowball impact behaviour.
 *
 * We use a custom thrown snowball subclass approach:
 * – On right-click with a Blackhole snowball we spawn a BlackholeSnowballProjectile.
 */
public class BlackholeThrowHandler {

    public static void register() {
        UseItemCallback.EVENT.register(BlackholeThrowHandler::onUseItem);
    }

    private static TypedActionResult<ItemStack> onUseItem(PlayerEntity player, World world, Hand hand) {
        ItemStack stack = player.getStackInHand(hand);

        if (!isBlackholeSnowball(stack)) {
            return TypedActionResult.pass(stack);
        }

        if (world.isClient) {
            return TypedActionResult.success(stack);
        }

        ServerWorld serverWorld = (ServerWorld) world;
        boolean blockPickup = getBlockPickup(stack);

        // Spawn our custom projectile
        BlackholeSnowballProjectile projectile = new BlackholeSnowballProjectile(
                serverWorld, player, blockPickup);
        projectile.setItem(stack);
        projectile.setVelocity(player, player.getPitch(), player.getYaw(), 0.0f, 1.5f, 1.0f);
        serverWorld.spawnEntity(projectile);

        // Consume one from stack
        if (!player.getAbilities().creativeMode) {
            stack.decrement(1);
        }

        return TypedActionResult.success(stack, world.isClient());
    }

    public static boolean isBlackholeSnowball(ItemStack stack) {
        if (stack.isEmpty() || stack.getItem() != Items.SNOWBALL) return false;
        NbtCompound nbt = stack.getNbt();
        if (nbt == null) return false;
        NbtCompound tag = nbt.getCompound("BigBoomExtras");
        return tag.getBoolean("isBlackhole");
    }

    public static boolean getBlockPickup(ItemStack stack) {
        NbtCompound nbt = stack.getNbt();
        if (nbt == null) return false;
        return nbt.getCompound("BigBoomExtras").getBoolean("blockPickup");
    }
}
