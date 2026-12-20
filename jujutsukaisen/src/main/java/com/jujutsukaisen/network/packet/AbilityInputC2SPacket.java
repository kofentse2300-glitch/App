package com.jujutsukaisen.network.packet;

import com.jujutsukaisen.capability.AbilitySlot;
import com.jujutsukaisen.capability.CapabilityEvents;
import com.jujutsukaisen.capability.CursedTechnique;
import com.jujutsukaisen.capability.PlayerJujutsuData;
import com.jujutsukaisen.capability.PlayerJujutsuDataProvider;
import com.jujutsukaisen.entity.vfx.CursedVfxEntity;
import com.jujutsukaisen.network.ModNetwork;
import com.jujutsukaisen.registry.ModEntities;
import com.jujutsukaisen.registry.ModSounds;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class AbilityInputC2SPacket {
    public enum Action {
        COMBO_RIGHT_CLICK,
        ABILITY_R,
        ABILITY_Z,
        ABILITY_G,
        ABILITY_X,
        STATE_O,
        DOMAIN_C,
        DASH
    }

    private final Action action;
    private final byte moveForward;
    private final byte moveStrafe;

    public AbilityInputC2SPacket(Action action, byte moveForward, byte moveStrafe) {
        this.action = action;
        this.moveForward = (byte) Math.max(-1, Math.min(1, moveForward));
        this.moveStrafe = (byte) Math.max(-1, Math.min(1, moveStrafe));
    }

    public static void encode(AbilityInputC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.action);
        buf.writeByte(msg.moveForward);
        buf.writeByte(msg.moveStrafe);
    }

    public static AbilityInputC2SPacket decode(FriendlyByteBuf buf) {
        return new AbilityInputC2SPacket(
                buf.readEnum(Action.class),
                buf.readByte(),
                buf.readByte()
        );
    }

    public static void handle(AbilityInputC2SPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null || !player.isAlive()) {
                return;
            }
            player.getCapability(PlayerJujutsuDataProvider.CAPABILITY).ifPresent(data -> {
                handleAction(player, data, msg.action, msg.moveForward, msg.moveStrafe);
                CapabilityEvents.syncToSelfAndTrackers(player, data);
                data.clearDirty();
            });
        });
        ctx.setPacketHandled(true);
    }

    private static void handleAction(ServerPlayer player, PlayerJujutsuData data, Action action,
                                     byte moveForward, byte moveStrafe) {
        ServerLevel level = player.serverLevel();
        CursedTechnique tech = data.getCursedTechnique();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle().normalize();

        switch (action) {
            case COMBO_RIGHT_CLICK -> {
                if (data.isCutsceneActive()) {
                    return;
                }
                int step = data.advanceCombo(level.getGameTime(), PlayerJujutsuData.DEFAULT_COMBO_WINDOW_TICKS);
                Vec3 arcPos = eye.add(look.scale(1.6)).add(0.0, -0.25, 0.0);
                boolean isFinisher = (step == PlayerJujutsuData.MAX_COMBO_STEPS - 1);
                int primary = tech.getPrimaryColor();
                int core = isFinisher ? 0xFF0A0206 : 0xFFFFFFFF;

                ModNetwork.sendToNearby(level, arcPos.x, arcPos.y, arcPos.z, 48.0,
                        new VfxBurstS2CPacket(
                                VfxBurstS2CPacket.BurstType.SLASH_RIBBON,
                                arcPos.x, arcPos.y, arcPos.z,
                                look.x, look.y, look.z,
                                isFinisher ? 2.4F : 1.55F,
                                isFinisher ? 12 : 8,
                                isFinisher ? 0xFFFF1A2F : primary,
                                core
                        ));

                if (isFinisher) {
                    ModNetwork.sendToNearby(level, arcPos.x, arcPos.y, arcPos.z, 48.0,
                            new VfxBurstS2CPacket(
                                    VfxBurstS2CPacket.BurstType.BLACK_FLASH_CRACK,
                                    arcPos.x, arcPos.y, arcPos.z,
                                    look.x, look.y, look.z,
                                    2.1F, 14, 0xFFFF1428, 0xFF080205
                            ));
                    ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.hitStop(3));
                    ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.impactFrame(3, 0xFFFF1E34));
                    ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.shake(1.1F, 8));
                    level.playSound(null, player.blockPosition(), ModSounds.BLACK_FLASH.get(), SoundSource.PLAYERS, 0.9F, 1.0F);
                } else {
                    ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.shake(0.28F, 4));
                }
            }
            case STATE_O -> {
                if (data.isOnCooldown(AbilitySlot.STATE_O)) {
                    return;
                }
                data.cycleUtilityState();
                data.setCooldown(AbilitySlot.STATE_O, 10);
                Vec3 feet = player.position().add(0.0, 0.15, 0.0);
                int ringColor = data.isRctActive() ? 0xFFF2FFF8
                        : (data.isSimpleDomainActive() ? 0xFF33EAFF : tech.getPrimaryColor());
                ModNetwork.sendToNearby(level, feet.x, feet.y, feet.z, 48.0,
                        new VfxBurstS2CPacket(
                                VfxBurstS2CPacket.BurstType.SHOCKWAVE_RING,
                                feet.x, feet.y, feet.z,
                                0.0, 1.0, 0.0,
                                data.isSimpleDomainActive() ? 3.2F : 1.9F,
                                data.isSimpleDomainActive() ? 22 : 12,
                                ringColor, 0xFFFFFFFF
                        ));
                level.playSound(null, player.blockPosition(), ModSounds.CURSED_PULSE.get(), SoundSource.PLAYERS, 0.7F, 1.15F);
                String label = data.getActiveStateLabel();
                player.displayClientMessage(Component.literal(label.isEmpty() ? "State: Neutral" : label), true);
            }
            case DOMAIN_C -> {
                if (data.isOnCooldown(AbilitySlot.DOMAIN_C) || data.isCutsceneActive()) {
                    return;
                }
                if (data.isDomainActive()) {
                    data.endDomain();
                    ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.endCutscene());
                    return;
                }
                if (!data.consumeCursedEnergy(150.0F)) {
                    player.displayClientMessage(Component.literal("Insufficient Cursed Energy"), true);
                    return;
                }
                int cutsceneTicks = 44;
                data.startCutscene(tech.getId(), cutsceneTicks);
                data.startDomain(tech.getId(), 200, player.getX(), player.getY(), player.getZ());
                data.setCooldown(AbilitySlot.DOMAIN_C, 120);

                // Spawn Phase 1 GeckoLib 3D animated VFX sphere/ring prototype centered on caster
                CursedVfxEntity vfx = ModEntities.CURSED_VFX.get().create(level);
                if (vfx != null) {
                    vfx.moveTo(player.getX(), player.getY() + 1.0, player.getZ(), player.getYRot(), 0.0F);
                    vfx.configure(tech.getPrimaryColor(), 2.8F, 60);
                    level.addFreshEntity(vfx);
                }

                ModNetwork.sendToPlayer(player,
                        CameraEffectS2CPacket.startCutscene(tech.getId(), cutsceneTicks, tech.getPrimaryColor()));
                ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.fovKick(-9.0F, 24));
                ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.shake(0.95F, 18));
                ModNetwork.sendToNearby(level, player.getX(), player.getY() + 0.5, player.getZ(), 64.0,
                        new VfxBurstS2CPacket(
                                VfxBurstS2CPacket.BurstType.SHOCKWAVE_RING,
                                player.getX(), player.getY() + 0.25, player.getZ(),
                                0.0, 1.0, 0.0,
                                5.5F, 28, tech.getPrimaryColor(), 0xFFFFFFFF
                        ));
                level.playSound(null, player.blockPosition(), ModSounds.DOMAIN_CHIME.get(), SoundSource.PLAYERS, 1.2F, 0.92F);
            }
            case ABILITY_R -> triggerTechniquePulse(player, level, data, AbilitySlot.ABILITY_R, 45.0F, 20, 1.8F, tech.getPrimaryColor());
            case ABILITY_Z -> triggerTechniquePulse(player, level, data, AbilitySlot.ABILITY_Z, 90.0F, 45, 2.8F, tech.getSecondaryColor());
            case ABILITY_G -> {
                if (data.isOnCooldown(AbilitySlot.ABILITY_G) || !data.consumeCursedEnergy(35.0F)) {
                    return;
                }
                data.setCooldown(AbilitySlot.ABILITY_G, 24);
                Vec3 dir = computeMoveDirection(player, moveForward, moveStrafe, look);
                player.setDeltaMovement(dir.scale(1.45).add(0.0, 0.22, 0.0));
                player.hurtMarked = true;
                ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.fovKick(10.0F, 10));
                ModNetwork.sendToNearby(level, player.getX(), player.getY() + 1.0, player.getZ(), 48.0,
                        new VfxBurstS2CPacket(
                                VfxBurstS2CPacket.BurstType.LIGHTNING_ARC,
                                player.getX(), player.getY() + 1.0, player.getZ(),
                                player.getX() + dir.x * 4.0, player.getY() + 1.0, player.getZ() + dir.z * 4.0,
                                1.2F, 10, tech.getPrimaryColor(), 0xFFFFFFFF
                        ));
            }
            case ABILITY_X -> {
                if (data.isOnCooldown(AbilitySlot.ABILITY_X) || !data.consumeCursedEnergy(160.0F)) {
                    return;
                }
                data.setCooldown(AbilitySlot.ABILITY_X, 90);
                Vec3 center = eye.add(look.scale(3.0));
                CursedVfxEntity vfx = ModEntities.CURSED_VFX.get().create(level);
                if (vfx != null) {
                    vfx.moveTo(center.x, center.y, center.z, player.getYRot(), player.getXRot());
                    vfx.configure(tech == CursedTechnique.LIMITLESS ? 0xFFA23BFF : 0xFFFF3A18, 2.2F, 40);
                    level.addFreshEntity(vfx);
                }
                ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.impactFrame(3, tech.getPrimaryColor()));
                ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.shake(1.3F, 16));
                ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.fovKick(14.0F, 14));
                ModNetwork.sendToNearby(level, center.x, center.y, center.z, 64.0,
                        new VfxBurstS2CPacket(
                                VfxBurstS2CPacket.BurstType.BLACK_FLASH_CRACK,
                                center.x, center.y, center.z,
                                look.x, look.y, look.z,
                                3.0F, 16, tech.getPrimaryColor(), 0xFF0A0310
                        ));
                level.playSound(null, player.blockPosition(), ModSounds.CURSED_PULSE.get(), SoundSource.PLAYERS, 1.0F, 0.75F);
            }
            case DASH -> {
                if (data.isOnCooldown(AbilitySlot.DASH)) {
                    return;
                }
                data.setCooldown(AbilitySlot.DASH, 18);
                Vec3 dir = computeMoveDirection(player, moveForward, moveStrafe, look);
                player.setDeltaMovement(dir.scale(1.15).add(0.0, 0.14, 0.0));
                player.hurtMarked = true;
                ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.fovKick(7.0F, 8));
            }
        }
    }

    private static void triggerTechniquePulse(ServerPlayer player, ServerLevel level, PlayerJujutsuData data,
                                              AbilitySlot slot, float ceCost, int cooldownTicks, float scale, int color) {
        if (data.isOnCooldown(slot) || !data.consumeCursedEnergy(ceCost)) {
            return;
        }
        data.setCooldown(slot, cooldownTicks);
        Vec3 start = player.getEyePosition().add(player.getLookAngle().normalize().scale(1.4));
        Vec3 end = start.add(player.getLookAngle().normalize().scale(6.0));
        ModNetwork.sendToNearby(level, start.x, start.y, start.z, 56.0,
                new VfxBurstS2CPacket(
                        VfxBurstS2CPacket.BurstType.LIGHTNING_ARC,
                        start.x, start.y, start.z,
                        end.x, end.y, end.z,
                        scale, 12, color, 0xFFFFFFFF
                ));
        ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.shake(0.55F, 7));
        level.playSound(null, player.blockPosition(), ModSounds.CURSED_PULSE.get(), SoundSource.PLAYERS, 0.85F, 1.05F);
    }

    private static Vec3 computeMoveDirection(ServerPlayer player, byte moveForward, byte moveStrafe, Vec3 look) {
        Vec3 flatLook = new Vec3(look.x, 0.0, look.z);
        if (flatLook.lengthSqr() < 1.0E-4) {
            flatLook = Vec3.directionFromRotation(0.0F, player.getYRot());
        } else {
            flatLook = flatLook.normalize();
        }
        if (moveForward == 0 && moveStrafe == 0) {
            return flatLook;
        }
        Vec3 right = new Vec3(-flatLook.z, 0.0, flatLook.x);
        Vec3 combined = flatLook.scale(moveForward).add(right.scale(-moveStrafe));
        return combined.lengthSqr() < 1.0E-4 ? flatLook : combined.normalize();
    }
}
