package com.bigboomextras;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.command.CommandRegistryAccess;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.nbt.NbtCompound;
import net.minecraft.nbt.NbtList;
import net.minecraft.nbt.NbtString;
import net.minecraft.server.command.CommandManager;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;

public class BigBoomCommand {

    public static void register(CommandDispatcher<ServerCommandSource> dispatcher) {
        dispatcher.register(
            CommandManager.literal("bigboomextras")
                .requires(source -> source.hasPermissionLevel(2))
                .then(CommandManager.argument("target", StringArgumentType.word())
                    .then(CommandManager.literal("blackhole")
                        .then(CommandManager.argument("amount", IntegerArgumentType.integer(1, 64))
                            .then(CommandManager.argument("blockPickup", BoolArgumentType.bool())
                                .executes(context -> {
                                    String targetName = StringArgumentType.getString(context, "target");
                                    int amount = IntegerArgumentType.getInteger(context, "amount");
                                    boolean blockPickup = BoolArgumentType.getBool(context, "blockPickup");

                                    ServerPlayerEntity target = context.getSource().getServer()
                                            .getPlayerManager().getPlayer(targetName);

                                    if (target == null) {
                                        context.getSource().sendError(
                                            Text.literal("Player '" + targetName + "' not found or not online."));
                                        return 0;
                                    }

                                    ItemStack blackholeSnowball = createBlackholeSnowball(blockPickup);

                                    int given = 0;
                                    for (int i = 0; i < amount; i++) {
                                        ItemStack copy = blackholeSnowball.copy();
                                        if (!target.getInventory().insertStack(copy)) {
                                            target.dropItem(copy, false);
                                        }
                                        given++;
                                    }

                                    String onOff = blockPickup ? "ON" : "OFF";
                                    context.getSource().sendFeedback(
                                        () -> Text.literal("Gave " + given + " BLACKHOLE snowball(s) [Block Pickup: " + onOff + "] to " + target.getName().getString()),
                                        true
                                    );
                                    target.sendMessage(
                                        Text.literal("You received " + given + " BLACKHOLE snowball(s)! [Block Pickup: " + onOff + "]")
                                            .formatted(Formatting.GOLD, Formatting.BOLD)
                                    );

                                    return given;
                                })
                            )
                        )
                    )
                )
        );
    }

    /**
     * Creates a snowball ItemStack with:
     * - Custom name: "BLACKHOLE" in bold black (#000000)
     * - NBT tag so BlackholeThrowHandler knows if block pickup is enabled
     */
    private static ItemStack createBlackholeSnowball(boolean blockPickup) {
        ItemStack stack = new ItemStack(Items.SNOWBALL);

        NbtCompound nbt = stack.getOrCreateNbt();

        // Custom display name: BLACKHOLE in bold black
        NbtCompound display = new NbtCompound();
        // JSON text component for the name
        String nameJson = "{\"text\":\"BLACKHOLE\",\"bold\":true,\"color\":\"black\"}";
        display.putString("Name", nameJson);

        NbtList loreList = new NbtList();
        String loreOnOff = blockPickup
                ? "{\"text\":\"[Block Pickup: ON]\",\"color\":\"gold\",\"italic\":false}"
                : "{\"text\":\"[Block Pickup: OFF]\",\"color\":\"gray\",\"italic\":false}";
        loreList.add(NbtString.of(loreOnOff));
        display.put("Lore", loreList);

        nbt.put("display", display);

        // BigBoomExtras custom tag
        NbtCompound bigBoomTag = new NbtCompound();
        bigBoomTag.putBoolean("isBlackhole", true);
        bigBoomTag.putBoolean("blockPickup", blockPickup);
        nbt.put("BigBoomExtras", bigBoomTag);

        stack.setNbt(nbt);
        return stack;
    }
}
