package com.bigboomextras;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * Singleton manager – registers server tick callback and ticks all active black holes.
 */
public class BlackholeManager {

    private static final List<BlackholeEntity> activeBlackholes = new ArrayList<>();

    public static void register() {
        ServerTickEvents.END_SERVER_TICK.register(BlackholeManager::onServerTick);
    }

    public static void spawnBlackhole(ServerWorld world, Vec3d position, boolean blockPickup) {
        BlackholeEntity bh = new BlackholeEntity(world, position, blockPickup);
        activeBlackholes.add(bh);
    }

    private static void onServerTick(MinecraftServer server) {
        Iterator<BlackholeEntity> iter = activeBlackholes.iterator();
        while (iter.hasNext()) {
            BlackholeEntity bh = iter.next();
            boolean done = bh.tick();
            if (done) {
                iter.remove();
            }
        }
    }
}
