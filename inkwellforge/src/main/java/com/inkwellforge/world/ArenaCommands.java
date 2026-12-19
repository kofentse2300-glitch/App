package com.inkwellforge.world;

import com.inkwellforge.core.BossType;
import com.inkwellforge.registry.InkwellItems;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.ItemStack;

public final class ArenaCommands {
    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("inkwell")
                .then(Commands.literal("arena")
                        .then(Commands.argument("boss", StringArgumentType.word())
                                .executes(ctx -> {
                                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                                    BossType type = BossType.byId(StringArgumentType.getString(ctx, "boss"));
                                    boolean ok = ArenaManager.enterBossArena(sp, type, sp.blockPosition());
                                    ctx.getSource().sendSuccess(() -> Component.literal(
                                            ok ? "Teleported to " + type.getStageTitle() : "Arena failed to open"), false);
                                    return ok ? 1 : 0;
                                })))
                .then(Commands.literal("leave")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            ArenaManager.leaveArena(sp, false);
                            return 1;
                        }))
                .then(Commands.literal("kit")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            sp.getInventory().add(new ItemStack(InkwellItems.CONTRACT_KIT.get()));
                            return 1;
                        }))
                .then(Commands.literal("super")
                        .executes(ctx -> {
                            ServerPlayer sp = ctx.getSource().getPlayerOrException();
                            ArenaManager.getOrCreate(sp.getUUID()).meter.setCharge(500);
                            ArenaManager.sendPopup(sp, "CARDS FULL!", 0xFFD452, 24);
                            return 1;
                        }))
        );
    }

    private ArenaCommands() {}
}
