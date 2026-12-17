package com.toonphysics.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.toonphysics.core.AnimationProfile;
import com.toonphysics.core.CartoonPhysicsManager;
import com.toonphysics.core.RugPullManager;
import com.toonphysics.core.ToonStudioSavedData;
import com.toonphysics.network.SyncStudioConfigS2CPacket;
import com.toonphysics.network.ToonNetwork;
import com.toonphysics.registry.ModItems;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.PacketDistributor;

public final class ToonPhysicsCommand {
    private ToonPhysicsCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("toonphysics")
                .then(Commands.literal("kit").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    sp.getInventory().add(new ItemStack(ModItems.GIANT_MALLET.get()));
                    sp.getInventory().add(new ItemStack(ModItems.INK_BRUSH.get()));
                    sp.getInventory().add(new ItemStack(ModItems.STUDIO_WRENCH.get()));
                    ctx.getSource().sendSuccess(() -> Component.literal("Granted Toon Physics kit (Mallet, Ink Brush, Studio Wrench)."), false);
                    return 1;
                }))
                .then(Commands.literal("restore").executes(ctx -> {
                    int n = RugPullManager.restoreLatest(ctx.getSource().getLevel());
                    ctx.getSource().sendSuccess(() -> Component.literal(
                            n > 0 ? "Restored " + n + " rug-pulled blocks." : "No recent rug pull to restore."), false);
                    return n;
                }))
                .then(Commands.literal("preset")
                        .then(Commands.argument("name", StringArgumentType.word()).executes(ctx -> {
                            String name = StringArgumentType.getString(ctx, "name");
                            ToonStudioSavedData data = ToonStudioSavedData.get(ctx.getSource().getServer());
                            data.globalProfile = AnimationProfile.preset(name);
                            data.setDirty();
                            ToonNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(),
                                    new SyncStudioConfigS2CPacket(data.writeStudioSyncTag()));
                            ctx.getSource().sendSuccess(() -> Component.literal("Applied global animation preset: " + name), true);
                            return 1;
                        })))
                .then(Commands.literal("resetrigs").executes(ctx -> {
                    ToonStudioSavedData data = ToonStudioSavedData.get(ctx.getSource().getServer());
                    data.entityRigs.clear();
                    data.speciesRigs.clear();
                    data.setDirty();
                    ToonNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(),
                            new SyncStudioConfigS2CPacket(data.writeStudioSyncTag()));
                    ctx.getSource().sendSuccess(() -> Component.literal("Cleared all custom mob body-part rearrangements."), true);
                    return 1;
                }))
                .then(Commands.literal("squash").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    CartoonPhysicsManager.squashEntity(sp.serverLevel(), sp, 80, true);
                    return 1;
                }))
        );
    }
}
