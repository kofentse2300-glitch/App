package com.abyssalvoyage.command;

import com.abyssalvoyage.AbyssalVoyageMod;
import com.abyssalvoyage.core.IslandGeneratorMath;
import com.abyssalvoyage.entity.AbyssalMantaEntity;
import com.abyssalvoyage.entity.GiantPiranhaEntity;
import com.abyssalvoyage.entity.KrakenTentacleEntity;
import com.abyssalvoyage.entity.MegalodonEntity;
import com.abyssalvoyage.registry.ModEntities;
import com.abyssalvoyage.worldgen.OceanWorldEvents;
import com.mojang.brigadier.arguments.DoubleArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = AbyssalVoyageMod.MODID, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AbyssalVoyageCommands {
    private AbyssalVoyageCommands() {}

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("abyssalvoyage")
                .requires(src -> src.hasPermission(0))
                .then(Commands.literal("tsunami").executes(ctx -> {
                    ServerLevel level = ctx.getSource().getLevel();
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    double rad = Math.toRadians(p.getYRot());
                    double dx = -Math.sin(rad);
                    double dz = Math.cos(rad);
                    OceanWorldEvents.triggerTsunami(level, p.getX() - dx * 95.0, p.getZ() - dz * 95.0, dx, dz, 14.0);
                    ctx.getSource().sendSuccess(() -> Component.literal("§bSpawned a towering tsunami behind your heading!"), true);
                    return 1;
                }))
                .then(Commands.literal("wind")
                        .then(Commands.argument("strength", DoubleArgumentType.doubleArg(0.1, 2.0))
                                .then(Commands.argument("angleDeg", DoubleArgumentType.doubleArg(0, 360))
                                        .executes(ctx -> {
                                            double s = DoubleArgumentType.getDouble(ctx, "strength");
                                            double a = DoubleArgumentType.getDouble(ctx, "angleDeg");
                                            OceanWorldEvents.setCustomWind(s, a, ctx.getSource().getLevel().getGameTime());
                                            ctx.getSource().sendSuccess(() -> Component.literal("§bWind set to " + String.format("%.2f", s) + " at " + (int) a + "°"), true);
                                            return 1;
                                        }))))
                .then(Commands.literal("shader")
                        .then(Commands.argument("mode", StringArgumentType.word()).executes(ctx -> {
                            String m = StringArgumentType.getString(ctx, "mode").toLowerCase();
                            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT, () -> () -> {
                                switch (m) {
                                    case "compat", "mobile" -> com.abyssalvoyage.client.shader.AbyssalVoyageShaderLoader.setMode(com.abyssalvoyage.client.shader.AbyssalVoyageShaderLoader.ShaderMode.COMPAT);
                                    case "custom", "desktop" -> com.abyssalvoyage.client.shader.AbyssalVoyageShaderLoader.setMode(com.abyssalvoyage.client.shader.AbyssalVoyageShaderLoader.ShaderMode.CUSTOM);
                                    case "reload" -> com.abyssalvoyage.client.shader.AbyssalVoyageShaderLoader.scanExternalPacks();
                                    default -> com.abyssalvoyage.client.shader.AbyssalVoyageShaderLoader.setMode(com.abyssalvoyage.client.shader.AbyssalVoyageShaderLoader.ShaderMode.AUTO);
                                }
                            });
                            ctx.getSource().sendSuccess(() -> Component.literal("§bAbyssal Voyage shader mode set to: §f" + m), false);
                            return 1;
                        })))
                .then(Commands.literal("island").executes(ctx -> {
                    ServerPlayer p = ctx.getSource().getPlayerOrException();
                    p.teleportTo(0.5, IslandGeneratorMath.spawnSurfaceY(), 0.5);
                    ctx.getSource().sendSuccess(() -> Component.literal("§bReturned to the starter island."), false);
                    return 1;
                }))
                .then(Commands.literal("spawn")
                        .then(Commands.argument("mob", StringArgumentType.word()).executes(ctx -> {
                            ServerLevel level = ctx.getSource().getLevel();
                            ServerPlayer p = ctx.getSource().getPlayerOrException();
                            String mob = StringArgumentType.getString(ctx, "mob").toLowerCase();
                            double sx = p.getX() + p.getLookAngle().x * 10.0;
                            double sz = p.getZ() + p.getLookAngle().z * 10.0;
                            double sy = 61.0;
                            switch (mob) {
                                case "kraken" -> {
                                    com.abyssalvoyage.entity.KrakenEntity e = ModEntities.KRAKEN.get().create(level);
                                    if (e != null) { e.moveTo(sx, sy - 24, sz, p.getYRot(), 0); e.setPersistenceRequired(); level.addFreshEntity(e); }
                                }
                                case "megalodon" -> {
                                    MegalodonEntity e = ModEntities.MEGALODON.get().create(level);
                                    if (e != null) { e.moveTo(sx, sy - 10, sz, p.getYRot(), 0); e.setPersistenceRequired(); level.addFreshEntity(e); }
                                }
                                case "piranha" -> {
                                    GiantPiranhaEntity e = ModEntities.GIANT_PIRANHA.get().create(level);
                                    if (e != null) { e.moveTo(sx, sy - 1, sz, p.getYRot(), 0); level.addFreshEntity(e); }
                                }
                                case "manta" -> {
                                    AbyssalMantaEntity e = ModEntities.ABYSSAL_MANTA.get().create(level);
                                    if (e != null) { e.moveTo(sx, sy - 2, sz, p.getYRot(), 0); level.addFreshEntity(e); }
                                }
                                default -> {
                                    ctx.getSource().sendFailure(Component.literal("Unknown mob. Use: kraken | megalodon | piranha | manta"));
                                    return 0;
                                }
                            }
                            ctx.getSource().sendSuccess(() -> Component.literal("§bSpawned " + mob + "!"), true);
                            return 1;
                        })))
        );
    }
}
