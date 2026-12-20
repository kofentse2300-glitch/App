package com.jujutsukaisen.command;

import com.jujutsukaisen.capability.CapabilityEvents;
import com.jujutsukaisen.capability.CursedTechnique;
import com.jujutsukaisen.capability.PlayerJujutsuDataProvider;
import com.jujutsukaisen.entity.vfx.CursedVfxEntity;
import com.jujutsukaisen.network.ModNetwork;
import com.jujutsukaisen.network.packet.CameraEffectS2CPacket;
import com.jujutsukaisen.network.packet.VfxBurstS2CPacket;
import com.jujutsukaisen.registry.ModEntities;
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
                                    CursedVfxEntity entity = ModEntities.CURSED_VFX.get().create(player.serverLevel());
                                    if (entity != null) {
                                        entity.moveTo(pos.x, pos.y, pos.z, player.getYRot(), 0.0F);
                                        entity.configure(0xFF3CE0FF, 2.0F, 80);
                                        player.serverLevel().addFreshEntity(entity);
                                    }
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
