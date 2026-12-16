package com.manhuntmod.command;

import com.manhuntmod.manhunt.ManhuntManager;
import com.mojang.brigadier.CommandDispatcher;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

public class ManhuntCommand {
    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("manhunt")
                .then(Commands.literal("start").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    ManhuntManager.start(sp);
                    return 1;
                }))
                .then(Commands.literal("pause").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    ManhuntManager.pause(sp);
                    return 1;
                }))
                .then(Commands.literal("resume").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    ManhuntManager.resume(sp);
                    return 1;
                }))
                .then(Commands.literal("end").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    ManhuntManager.end(sp);
                    return 1;
                }))
                .then(Commands.literal("kit").executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    ManhuntManager.giveKit(sp);
                    return 1;
                }))
        );
    }
}
