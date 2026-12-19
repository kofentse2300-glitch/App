package com.realballistics.command;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.realballistics.client.shader.RBShaderLoader;
import com.realballistics.physics.SettledDebrisEntity;
import com.realballistics.trauma.MobTraumaManager;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;

import java.util.List;

public final class RealBallisticsCommand {
    private RealBallisticsCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(Commands.literal("rb")
                .then(Commands.literal("clear")
                        .then(Commands.literal("debris").executes(ctx -> {
                            ServerLevel level = ctx.getSource().getLevel();
                            List<? extends SettledDebrisEntity> list = level.getEntities(
                                    com.realballistics.registry.ModEntities.SETTLED_DEBRIS.get(), e -> true);
                            int count = list.size();
                            for (SettledDebrisEntity e : list) e.discard();
                            ctx.getSource().sendSuccess(() -> Component.literal("Cleared " + count + " fallen debris assemblies."), true);
                            return count;
                        })))
                .then(Commands.literal("healall").executes(ctx -> {
                    MobTraumaManager.clearAll(ctx.getSource().getLevel());
                    ctx.getSource().sendSuccess(() -> Component.literal("Cleared all mob trauma states."), true);
                    return 1;
                }))
                .then(Commands.literal("shader")
                        .then(Commands.argument("preset", StringArgumentType.word()).executes(ctx -> {
                            String preset = StringArgumentType.getString(ctx, "preset");
                            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> RBShaderLoader.selectPresetById(preset));
                            ctx.getSource().sendSuccess(() -> Component.literal("Shader preset set to: " + preset), false);
                            return 1;
                        })))
        );
    }
}
