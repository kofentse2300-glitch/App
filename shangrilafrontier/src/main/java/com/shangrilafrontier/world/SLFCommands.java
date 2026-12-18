package com.shangrilafrontier.world;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.shangrilafrontier.core.SLFEntities;
import com.shangrilafrontier.entity.CtarniddBossEntity;
import com.shangrilafrontier.entity.LycagonBossEntity;
import com.shangrilafrontier.entity.WezaemonBossEntity;
import com.shangrilafrontier.network.SLFNetwork;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;

public final class SLFCommands {
    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("slf")
            .then(Commands.literal("boss")
                .then(Commands.argument("name", StringArgumentType.word()).executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    ServerLevel sl = sp.serverLevel();
                    String name = StringArgumentType.getString(ctx, "name").toLowerCase();
                    double bx = sp.getX() + sp.getLookAngle().x * 12;
                    double bz = sp.getZ() + sp.getLookAngle().z * 12;
                    double by = sp.getY() + 0.5;
                    switch (name) {
                        case "lycagon" -> {
                            LycagonBossEntity b = SLFEntities.LYCAGON_BOSS.get().create(sl);
                            if (b != null) { b.moveTo(bx, by, bz, 0f, 0f); sl.addFreshEntity(b); }
                            SLFNetwork.sendCutscene(sp, "boss_lycagon");
                        }
                        case "wezaemon" -> {
                            WezaemonBossEntity b = SLFEntities.WEZAEMON_BOSS.get().create(sl);
                            if (b != null) { b.moveTo(bx, by, bz, 0f, 0f); sl.addFreshEntity(b); }
                            SLFNetwork.sendCutscene(sp, "boss_wezaemon");
                        }
                        case "ctarnidd" -> {
                            CtarniddBossEntity b = SLFEntities.CTARNIDD_BOSS.get().create(sl);
                            if (b != null) { b.moveTo(bx, by, bz, 0f, 0f); sl.addFreshEntity(b); }
                            SLFNetwork.sendCutscene(sp, "boss_ctarnidd");
                        }
                        default -> sp.sendSystemMessage(Component.literal("\u00a7cUsage: /slf boss <lycagon|wezaemon|ctarnidd>"));
                    }
                    return 1;
                })))
            .then(Commands.literal("cutscene")
                .then(Commands.argument("id", StringArgumentType.word()).executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    SLFNetwork.sendCutscene(sp, StringArgumentType.getString(ctx, "id"));
                    return 1;
                })))
            .then(Commands.literal("skillpoints")
                .then(Commands.argument("amount", IntegerArgumentType.integer(1, 50)).executes(ctx -> {
                    ServerPlayer sp = ctx.getSource().getPlayerOrException();
                    SLFPlayerData.addSkillPoints(sp, IntegerArgumentType.getInteger(ctx, "amount"));
                    SLFNetwork.syncPlayer(sp);
                    sp.sendSystemMessage(Component.literal("\u00a7aGranted skill points!"));
                    return 1;
                })))
            .then(Commands.literal("plaza").executes(ctx -> {
                ServerPlayer sp = ctx.getSource().getPlayerOrException();
                SLFLandmarkBuilder.ensureFirstiaPlaza(sp.serverLevel(), sp.blockPosition());
                sp.sendSystemMessage(Component.literal("\u00a7bConstructed Firstia Plaza & Regional Landmarks!"));
                return 1;
            }))
        );
    }

    private SLFCommands() {}
}
