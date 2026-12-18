package com.hastemod.command;

import com.hastemod.items.ModItems;
import com.hastemod.network.HasteActionPacket;
import com.hastemod.network.HasteNetwork;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;

public class HasteCommands {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("haste")
                .executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    giveKitIfMissing(player);
                    HasteNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                            new HasteActionPacket("TOGGLE", "MEADOW", player.level().getGameTime()));
                    ctx.getSource().sendSuccess(() -> Component.literal("Toggled Haste: Broken Worlds mode!"), false);
                    return 1;
                })
                .then(Commands.literal("start").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    giveKitIfMissing(player);
                    HasteNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                            new HasteActionPacket("START_BIOME", "MEADOW", player.level().getGameTime()));
                    ctx.getSource().sendSuccess(() -> Component.literal("Started Haste Run (Sky Meadow)!"), false);
                    return 1;
                }))
                .then(Commands.literal("stop").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    HasteNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                            new HasteActionPacket("STOP", "MEADOW", 0L));
                    ctx.getSource().sendSuccess(() -> Component.literal("Stopped Haste Run."), false);
                    return 1;
                }))
                .then(Commands.literal("biome")
                        .then(Commands.argument("name", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    String biome = StringArgumentType.getString(ctx, "name").toUpperCase();
                                    giveKitIfMissing(player);
                                    HasteNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                                            new HasteActionPacket("START_BIOME", biome, player.level().getGameTime()));
                                    ctx.getSource().sendSuccess(() -> Component.literal("Warping to Haste Shard: " + biome), false);
                                    return 1;
                                })))
                .then(Commands.literal("items").executes(ctx -> {
                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                    giveKitIfMissing(player);
                    ctx.getSource().sendSuccess(() -> Component.literal("Granted Haste kit: Compass, Board [R], Javelin [G], Hourglass [Z], Overdrive [C]"), false);
                    return 1;
                }))
        );
    }

    private static void giveKitIfMissing(ServerPlayer player) {
        if (!player.getInventory().contains(new ItemStack(ModItems.HASTE_COMPASS.get()))) {
            player.getInventory().add(new ItemStack(ModItems.HASTE_COMPASS.get()));
        }
        if (!player.getInventory().contains(new ItemStack(ModItems.COURIERS_BOARD.get()))) {
            player.getInventory().add(new ItemStack(ModItems.COURIERS_BOARD.get()));
        }
        if (!player.getInventory().contains(new ItemStack(ModItems.HIERS_JAVELIN.get()))) {
            player.getInventory().add(new ItemStack(ModItems.HIERS_JAVELIN.get()));
        }
        if (!player.getInventory().contains(new ItemStack(ModItems.WRAITHS_HOURGLASS.get()))) {
            player.getInventory().add(new ItemStack(ModItems.WRAITHS_HOURGLASS.get()));
        }
        if (!player.getInventory().contains(new ItemStack(ModItems.SAGES_OVERDRIVE.get()))) {
            player.getInventory().add(new ItemStack(ModItems.SAGES_OVERDRIVE.get()));
        }
    }
}
