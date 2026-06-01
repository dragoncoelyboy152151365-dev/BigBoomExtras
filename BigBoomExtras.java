package com.bigboomextras;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class BigBoomExtras implements ModInitializer {
    public static final String MOD_ID = "bigboomextras";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        LOGGER.info("BigBoomExtras loaded! Prepare for chaos.");

        // Register the command
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            BigBoomCommand.register(dispatcher);
        });

        // Register blackhole tick manager
        BlackholeManager.register();

        // Register throw handler (intercepts blackhole snowball right-clicks)
        BlackholeThrowHandler.register();
    }
}
