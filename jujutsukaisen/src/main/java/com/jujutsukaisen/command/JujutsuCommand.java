package com.jujutsukaisen.command;

import com.jujutsukaisen.capability.CapabilityEvents;
import com.jujutsukaisen.capability.CursedTechnique;
import com.jujutsukaisen.capability.PlayerJujutsuDataProvider;
import com.jujutsukaisen.entity.vfx.JujutsuVfxSpawner;
import com.jujutsukaisen.entity.vfx.VfxModelType;
import com.jujutsukaisen.network.ModNetwork;
import com.jujutsukaisen.network.packet.CameraEffectS2CPacket;
import com.jujutsukaisen.network.packet.VfxBurstS2CPacket;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public final class JujutsuCommand {
    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(
                Commands.literal("jjk")
                        .requires(src -> src.hasPermission(2))
                        .then(Commands.literal("technique")
                                .then(Commands.argument("name", StringArgumentType.word())
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            String name = StringArgumentType.getString(ctx, "name");
                                            CursedTechnique tech = CursedTechnique.byName(name);
                                            player.getCapability(PlayerJujutsuDataProvider.CAPABILITY).ifPresent(data -> {
                                                data.setCursedTechnique(tech);
                                                CapabilityEvents.syncToSelfAndTrackers(player, data);
                                                data.clearDirty();
                                            });
                                            ctx.getSource().sendSuccess(() ->
                                                    Component.literal("Set Cursed Technique to " + tech.getDisplayName()), false);
                                            return 1;
                                        })))
                        .then(Commands.literal("ce")
                                .then(Commands.argument("amount", FloatArgumentType.floatArg(0.0F))
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            float amount = FloatArgumentType.getFloat(ctx, "amount");
                                            player.getCapability(PlayerJujutsuDataProvider.CAPABILITY).ifPresent(data -> {
                                                data.setCursedEnergy(amount);
                                                CapabilityEvents.syncToSelfAndTrackers(player, data);
                                                data.clearDirty();
                                            });
                                            ctx.getSource().sendSuccess(() ->
                                                    Component.literal("Set Cursed Energy to " + amount), false);
                                            return 1;
                                        })))
                        .then(Commands.literal("spawnvfx")
                                .then(Commands.argument("type", StringArgumentType.word())
                                        .executes(ctx -> {
                                            ServerPlayer player = ctx.getSource().getPlayerOrException();
                                            String typeName = StringArgumentType.getString(ctx, "type").toLowerCase();
                                            Vec3 look = player.getLookAngle().normalize();
                                            Vec3 pos = player.getEyePosition().add(look.scale(4.5));

                                            if ("shrine".equals(typeName) || "malevolent_shrine".equals(typeName)) {
                                                Vec3 ground = player.position().add(new Vec3(look.x, 0, look.z).normalize().scale(8.0));
                                                JujutsuVfxSpawner.spawnMalevolentShrine(player.serverLevel(), ground, player.getYRot() + 180.0F, 1.5F, 240);
                                                ctx.getSource().sendSuccess(() -> Component.literal("Spawned Malevolent Shrine"), false);
                                                return 1;
                                            }
                                            VfxModelType type = VfxModelType.byName(typeName);
                                            int color = switch (type) {
                                                case SLASH_ARC -> 0xFFFF2436;
                                                case ENERGY_SPHERE -> 0xFFA23BFF;
                                                case SHOCKWAVE_RING -> 0xFF3CE0FF;
                                                case ENERGY_VORTEX -> 0xFF2B88FF;
                                                case SPATIAL_CRACK -> 0xFFFF1834;
                                                case DOMAIN_BARRIER -> 0xFF6B3CFF;
                                                default -> 0xFF3CE0FF;
                                            };
                                            Vec3 spawnPos = (type == VfxModelType.SHOCKWAVE_RING || type == VfxModelType.ENERGY_VORTEX)
                                                    ? player.position().add(new Vec3(look.x, 0, look.z).normalize().scale(4.0))
                                                    : pos;
                                            JujutsuVfxSpawner.spawn(player.serverLevel(), type, spawnPos,
                                                    player.getYRot(), player.getXRot(), color,
                                                    type.getDefaultScale(), type.getDefaultLifeTicks());
                                            ctx.getSource().sendSuccess(() ->
                                                    Component.literal("Spawned VFX: " + type.getSerializedName()), false);
                                            return 1;
                                        })))
                        .then(Commands.literal("test")
                                .then(Commands.literal("impact").executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.impactFrame(4, 0xFFFF1A2F));
                                    ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.hitStop(3));
                                    ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.shake(1.2F, 10));
                                    return 1;
                                }))
                                .then(Commands.literal("cutscene").executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.startCutscene(1, 50, 0xFF3CE0FF));
                                    return 1;
                                }))
                                .then(Commands.literal("vfx").executes(ctx -> {
                                    ServerPlayer player = ctx.getSource().getPlayerOrException();
                                    Vec3 pos = player.getEyePosition().add(player.getLookAngle().normalize().scale(3.0));
                                    JujutsuVfxSpawner.spawnEnergySphere(player.serverLevel(), pos, 0xFF3CE0FF, 2.0F, 80);
                                    ModNetwork.sendToNearby(player.serverLevel(), pos.x, pos.y, pos.z, 48.0,
                                            new VfxBurstS2CPacket(
                                                    VfxBurstS2CPacket.BurstType.BLACK_FLASH_CRACK,
                                                    pos.x, pos.y, pos.z,
                                                    player.getLookAngle().x, player.getLookAngle().y, player.getLookAngle().z,
                                                    2.5F, 18, 0xFFFF1A2F, 0xFF0A0206
                                            ));
                                    return 1;
                                })))
        );
    }

    private JujutsuCommand() {}
}
