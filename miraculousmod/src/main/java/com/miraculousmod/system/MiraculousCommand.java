package com.miraculousmod.system;

import com.miraculousmod.core.MiraculousType;
import com.miraculousmod.core.PlayerMiraculousState;
import com.miraculousmod.network.ModNetwork;
import com.miraculousmod.registry.ModItems;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class MiraculousCommand {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("miraculous")
            .requires(src -> src.hasPermission(2))
            .then(Commands.literal("give")
                .then(Commands.literal("all").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    for (MiraculousType t : MiraculousType.values()) {
                        ItemStack s = new ItemStack(ModItems.JEWELS.get(t).get());
                        if (!sp.getInventory().add(s)) sp.drop(s, false);
                    }
                    ctx.getSource().sendSuccess(() -> Component.literal("Granted all 8 Miraculous jewels.").withStyle(ChatFormatting.GOLD), false);
                    return 1;
                }))
                .then(Commands.argument("id", StringArgumentType.word()).executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    String id = StringArgumentType.getString(ctx, "id");
                    MiraculousType t = MiraculousType.byId(id);
                    if (t == null) {
                        ctx.getSource().sendFailure(Component.literal("Unknown Miraculous: " + id));
                        return 0;
                    }
                    ItemStack s = new ItemStack(ModItems.JEWELS.get(t).get());
                    if (!sp.getInventory().add(s)) sp.drop(s, false);
                    ctx.getSource().sendSuccess(() -> Component.literal("Granted " + t.getJewelName()).withStyle(ChatFormatting.GOLD), false);
                    return 1;
                }))
            )
            .then(Commands.literal("clearcooldowns").executes(ctx -> {
                ServerPlayer sp = ctx.getSource().getPlayerOrException();
                PlayerMiraculousState st = MiraculousManager.get(sp);
                st.getCooldowns().clearAll();
                st.getCombo().reset();
                ModNetwork.syncState(sp, st);
                ctx.getSource().sendSuccess(() -> Component.literal("Cleared all Miraculous cooldowns.").withStyle(ChatFormatting.GREEN), false);
                return 1;
            }))
        );
    }
}
