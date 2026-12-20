package com.jujutsukaisen.domain;

import com.jujutsukaisen.capability.AbilitySlot;
import com.jujutsukaisen.capability.CapabilityEvents;
import com.jujutsukaisen.capability.CursedTechnique;
import com.jujutsukaisen.capability.PlayerJujutsuData;
import com.jujutsukaisen.capability.PlayerJujutsuDataProvider;
import com.jujutsukaisen.entity.vfx.JujutsuVfxSpawner;
import com.jujutsukaisen.network.ModNetwork;
import com.jujutsukaisen.network.packet.CameraEffectS2CPacket;
import com.jujutsukaisen.network.packet.DomainSyncS2CPacket;
import com.jujutsukaisen.network.packet.PlayAnimationS2CPacket;
import com.jujutsukaisen.network.packet.VfxBurstS2CPacket;
import com.jujutsukaisen.registry.ModSounds;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Authoritative server manager for Domain Expansions:
 * - Cutscene hand signs, expanding GeckoLib barriers, rising Malevolent Shrine
 * - Domain Clash detection, tug-of-war balance, tremor & lightning wall feedback
 * - Sure-hit effects (Infinite Void paralysis/overload & Malevolent Shrine slash barrage)
 * - Clean barrier shatter exit restoring world and camera
 */
public final class DomainManager {
    private static final class ActiveDomain {
        final UUID ownerUuid;
        final int ownerEntityId;
        final ServerLevel level;
        final DomainMath.DomainType type;
        final Vec3 center;
        final double radius;
        final int maxTicks;
        int elapsedTicks = 0;
        boolean clashing = false;
        UUID clashPartnerUuid = null;
        int clashPartnerEntityId = -1;
        float clashBalance = 0.0F;

        ActiveDomain(ServerPlayer owner, DomainMath.DomainType type, Vec3 center) {
            this.ownerUuid = owner.getUUID();
            this.ownerEntityId = owner.getId();
            this.level = owner.serverLevel();
            this.type = type;
            this.center = center;
            this.radius = type.getRadius();
            this.maxTicks = type.getDurationTicks();
        }

        DomainSyncS2CPacket toPacket() {
            return new DomainSyncS2CPacket(
                    ownerEntityId, type.getId(),
                    center.x, center.y, center.z,
                    (float) radius, elapsedTicks, maxTicks,
                    clashing, clashPartnerEntityId, clashBalance, false
            );
        }
    }

    private static final Map<UUID, ActiveDomain> ACTIVE = new ConcurrentHashMap<>();

    public static void activateOrToggle(ServerPlayer player, PlayerJujutsuData data) {
        if (ACTIVE.containsKey(player.getUUID())) {
            endDomain(player.getUUID(), player.server, true);
            return;
        }
        if (data.isOnCooldown(AbilitySlot.DOMAIN_C) || data.isCutsceneActive()) {
            return;
        }
        CursedTechnique tech = data.getCursedTechnique();
        DomainMath.DomainType type = DomainMath.DomainType.forTechnique(tech);
        if (type == DomainMath.DomainType.NONE) {
            player.displayClientMessage(Component.literal("Awaken Limitless or Shrine first (/jjk technique limitless|shrine)"), true);
            return;
        }
        if (!data.consumeCursedEnergy(DomainMath.DOMAIN_ACTIVATION_CE_COST)) {
            player.displayClientMessage(Component.literal("Insufficient Cursed Energy for Domain Expansion").withStyle(ChatFormatting.RED), true);
            return;
        }

        ServerLevel level = player.serverLevel();
        Vec3 center = player.position();
        Vec3 look = player.getLookAngle().normalize();

        data.startCutscene(type.getId(), DomainMath.DEFAULT_CUTSCENE_TICKS);
        data.startDomain(type.getId(), type.getDurationTicks(), center.x, center.y, center.z);
        data.setCooldown(AbilitySlot.DOMAIN_C, 160);

        ActiveDomain domain = new ActiveDomain(player, type, center);
        ACTIVE.put(player.getUUID(), domain);

        // Broadcast hand sign animation
        String handSignAnim = (type == DomainMath.DomainType.MALEVOLENT_SHRINE) ? "handsign_shrine" : "handsign_limitless";
        PlayAnimationS2CPacket signPkt = new PlayAnimationS2CPacket(player.getId(), handSignAnim, 4, false);
        ModNetwork.sendToPlayer(player, signPkt);
        ModNetwork.sendToTracking(player, signPkt);

        // Spawn expanding GeckoLib 3D barrier & rising Malevolent Shrine
        JujutsuVfxSpawner.spawnDomainBarrier(level, center.add(0.0, 1.0, 0.0), type.getPrimaryColor(), 6.8F, type.getDurationTicks());
        if (type == DomainMath.DomainType.MALEVOLENT_SHRINE) {
            Vec3 flatLook = new Vec3(look.x, 0.0, look.z);
            if (flatLook.lengthSqr() < 1.0E-4) flatLook = Vec3.directionFromRotation(0.0F, player.getYRot());
            else flatLook = flatLook.normalize();
            Vec3 behind = center.subtract(flatLook.scale(7.5));
            JujutsuVfxSpawner.spawnMalevolentShrine(level, behind, player.getYRot(), 2.15F, type.getDurationTicks());
        } else {
            JujutsuVfxSpawner.spawnVortex(level, center, type.getPrimaryColor(), 2.6F, 70);
        }

        // Dramatic camera cutscene + screen effects to caster & nearby players
        ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.startCutscene(type.getId(), DomainMath.DEFAULT_CUTSCENE_TICKS, type.getPrimaryColor()));
        ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.fovKick(-11.0F, 26));
        ModNetwork.sendToPlayer(player, CameraEffectS2CPacket.shake(1.15F, 22));
        ModNetwork.sendToNearby(level, center.x, center.y + 1.0, center.z, 96.0, domain.toPacket());
        ModNetwork.sendToNearby(level, center.x, center.y + 0.5, center.z, 96.0,
                new VfxBurstS2CPacket(VfxBurstS2CPacket.BurstType.SHOCKWAVE_RING,
                        center.x, center.y + 0.25, center.z, 0.0, 1.0, 0.0,
                        8.5F, 34, type.getPrimaryColor(), 0xFFFFFFFF));
        level.playSound(null, player.blockPosition(), ModSounds.DOMAIN_CHIME.get(), SoundSource.PLAYERS, 1.6F,
                type == DomainMath.DomainType.MALEVOLENT_SHRINE ? 0.72F : 1.05F);
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || ACTIVE.isEmpty()) {
            return;
        }
        MinecraftServer server = event.getServer();
        List<UUID> toEnd = new ArrayList<>();

        // 1. Update Domain Clash pairing & tug-of-war
        List<ActiveDomain> list = new ArrayList<>(ACTIVE.values());
        for (ActiveDomain d : list) {
            d.clashing = false;
            d.clashPartnerUuid = null;
            d.clashPartnerEntityId = -1;
        }
        for (int i = 0; i < list.size(); i++) {
            ActiveDomain a = list.get(i);
            for (int j = i + 1; j < list.size(); j++) {
                ActiveDomain b = list.get(j);
                if (a.level != b.level) continue;
                if (DomainMath.doDomainsOverlap(a.center.x, a.center.y, a.center.z, a.radius,
                        b.center.x, b.center.y, b.center.z, b.radius)) {
                    a.clashing = true;
                    b.clashing = true;
                    a.clashPartnerUuid = b.ownerUuid;
                    b.clashPartnerUuid = a.ownerUuid;
                    a.clashPartnerEntityId = b.ownerEntityId;
                    b.clashPartnerEntityId = a.ownerEntityId;

                    ServerPlayer pa = server.getPlayerList().getPlayer(a.ownerUuid);
                    ServerPlayer pb = server.getPlayerList().getPlayer(b.ownerUuid);
                    float ratioA = getCeRatio(pa);
                    float ratioB = getCeRatio(pb);
                    a.clashBalance = DomainMath.stepClashBalance(a.clashBalance, ratioA, ratioB, 0.035F);
                    b.clashBalance = -a.clashBalance;

                    if (a.elapsedTicks % 10 == 0) {
                        Vec3 mid = a.center.lerp(b.center, 0.5 + a.clashBalance * 0.25);
                        ModNetwork.sendToNearby(a.level, mid.x, mid.y + 2.0, mid.z, 96.0,
                                new VfxBurstS2CPacket(VfxBurstS2CPacket.BurstType.BLACK_FLASH_CRACK,
                                        mid.x, mid.y + 2.0, mid.z, 0, 1, 0,
                                        3.8F, 12, 0xFFFF1A2F, 0xFF3CE0FF));
                        if (pa != null) ModNetwork.sendToPlayer(pa, CameraEffectS2CPacket.shake(0.55F, 6));
                        if (pb != null) ModNetwork.sendToPlayer(pb, CameraEffectS2CPacket.shake(0.55F, 6));
                    }
                    if (a.clashBalance >= 0.99F) toEnd.add(b.ownerUuid);
                    else if (a.clashBalance <= -0.99F) toEnd.add(a.ownerUuid);
                }
            }
        }

        // 2. Tick active Domains, sync state, and apply sure-hit effects
        for (ActiveDomain d : list) {
            d.elapsedTicks++;
            ServerPlayer owner = server.getPlayerList().getPlayer(d.ownerUuid);
            if (owner == null || !owner.isAlive() || owner.serverLevel() != d.level || d.elapsedTicks >= d.maxTicks) {
                toEnd.add(d.ownerUuid);
                continue;
            }
            // Also exit if player capability turned off domain (e.g., CE exhausted)
            boolean capActive = owner.getCapability(PlayerJujutsuDataProvider.CAPABILITY)
                    .map(data -> {
                        data.setDomainClashActive(d.clashing);
                        return data.isDomainActive();
                    }).orElse(false);
            if (!capActive) {
                toEnd.add(d.ownerUuid);
                continue;
            }

            if (d.elapsedTicks % 10 == 0 || d.elapsedTicks == 1) {
                ModNetwork.sendToNearby(d.level, d.center.x, d.center.y, d.center.z, 112.0, d.toPacket());
            }

            // Apply sure-hit effects only after initial expansion cutscene finishes
            if (d.elapsedTicks > DomainMath.DEFAULT_EXPAND_TICKS && !d.clashing) {
                if (d.type == DomainMath.DomainType.INFINITE_VOID && d.elapsedTicks % 12 == 0) {
                    applyInfiniteVoidSureHit(owner, d);
                } else if (d.type == DomainMath.DomainType.MALEVOLENT_SHRINE && d.elapsedTicks % 6 == 0) {
                    applyMalevolentShrineSureHit(owner, d);
                }
            }
        }

        for (UUID id : toEnd) {
            endDomain(id, server, true);
        }
    }

    private static void applyInfiniteVoidSureHit(ServerPlayer owner, ActiveDomain d) {
        AABB box = new AABB(d.center, d.center).inflate(d.radius);
        List<LivingEntity> foes = d.level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != owner && e.isAlive() && !e.isSpectator() && !owner.isAlliedTo(e));
        for (LivingEntity foe : foes) {
            Vec3 tc = foe.getBoundingBox().getCenter();
            if (!DomainMath.isInsideDomain(tc.x, tc.y, tc.z, d.center.x, d.center.y, d.center.z, d.radius)) {
                continue;
            }
            if (!DomainMath.isSureHitActive(d.clashing, hasSimpleDomain(foe))) {
                continue;
            }
            // Complete sensory/information overload paralysis + void damage
            foe.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 30, 5, true, false, false));
            foe.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 30, 4, true, false, false));
            foe.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 26, 0, true, false, false));
            foe.setDeltaMovement(0.0, Math.min(0.0, foe.getDeltaMovement().y), 0.0);
            foe.hurtMarked = true;
            foe.hurt(owner.damageSources().indirectMagic(owner, owner), 2.5F);
            ModNetwork.sendToNearby(d.level, tc.x, tc.y, tc.z, 64.0,
                    new VfxBurstS2CPacket(VfxBurstS2CPacket.BurstType.LIGHTNING_ARC,
                            tc.x, tc.y + 1.8, tc.z, tc.x, tc.y - 0.6, tc.z,
                            1.1F, 8, 0xFF8CEBFF, 0xFFFFFFFF));
        }
    }

    private static void applyMalevolentShrineSureHit(ServerPlayer owner, ActiveDomain d) {
        AABB box = new AABB(d.center, d.center).inflate(d.radius);
        List<LivingEntity> foes = d.level.getEntitiesOfClass(LivingEntity.class, box,
                e -> e != owner && e.isAlive() && !e.isSpectator() && !owner.isAlliedTo(e));
        for (LivingEntity foe : foes) {
            Vec3 tc = foe.getBoundingBox().getCenter();
            if (!DomainMath.isInsideDomain(tc.x, tc.y, tc.z, d.center.x, d.center.y, d.center.z, d.radius)) {
                continue;
            }
            if (!DomainMath.isSureHitActive(d.clashing, hasSimpleDomain(foe))) {
                continue;
            }
            float yaw = d.level.random.nextFloat() * 360.0F;
            float pitch = (d.level.random.nextFloat() - 0.5F) * 90.0F;
            JujutsuVfxSpawner.spawnSlashArc(d.level, tc, yaw, pitch, 0xFFFF1A2F, 1.85F);
            ModNetwork.sendToNearby(d.level, tc.x, tc.y, tc.z, 72.0,
                    new VfxBurstS2CPacket(VfxBurstS2CPacket.BurstType.SLASH_RIBBON,
                            tc.x, tc.y, tc.z,
                            d.level.random.nextDouble() - 0.5, d.level.random.nextDouble() - 0.5, d.level.random.nextDouble() - 0.5,
                            2.2F, 7, 0xFFFF1A2F, 0xFF0A0206));
            foe.hurtTime = 0;
            foe.hurt(owner.damageSources().indirectMagic(owner, owner), 3.4F);
        }
        d.level.playSound(null, owner.blockPosition(), ModSounds.CURSED_PULSE.get(), SoundSource.PLAYERS, 0.55F, 1.45F);
    }

    public static void endDomain(UUID ownerUuid, MinecraftServer server, boolean shatterEffect) {
        ActiveDomain removed = ACTIVE.remove(ownerUuid);
        if (removed == null) {
            return;
        }
        ServerPlayer owner = server != null ? server.getPlayerList().getPlayer(ownerUuid) : null;
        if (owner != null) {
            owner.getCapability(PlayerJujutsuDataProvider.CAPABILITY).ifPresent(data -> {
                data.endDomain();
                data.endCutscene();
                CapabilityEvents.syncToSelfAndTrackers(owner, data);
                data.clearDirty();
            });
            ModNetwork.sendToPlayer(owner, CameraEffectS2CPacket.endCutscene());
            if (shatterEffect) {
                ModNetwork.sendToPlayer(owner, CameraEffectS2CPacket.impactFrame(3, removed.type.getPrimaryColor()));
                ModNetwork.sendToPlayer(owner, CameraEffectS2CPacket.shake(1.1F, 12));
                ModNetwork.sendToPlayer(owner, CameraEffectS2CPacket.fovKick(10.0F, 10));
            }
        }
        ModNetwork.sendToNearby(removed.level, removed.center.x, removed.center.y, removed.center.z, 128.0,
                DomainSyncS2CPacket.removed(removed.ownerEntityId));

        if (shatterEffect) {
            // Dramatic glass/spatial fracture shatter on Domain exit
            for (int i = 0; i < 4; i++) {
                double ang = (Math.PI * 0.5) * i;
                Vec3 shardPos = removed.center.add(Math.cos(ang) * 5.0, 2.2, Math.sin(ang) * 5.0);
                JujutsuVfxSpawner.spawnSpatialCrack(removed.level, shardPos, (float) Math.toDegrees(ang), 0.0F,
                        removed.type.getPrimaryColor(), 3.2F);
            }
            JujutsuVfxSpawner.spawnShockwaveRing(removed.level, removed.center.add(0, 1.0, 0), removed.type.getPrimaryColor(), 4.8F);
            removed.level.playSound(null, (int) removed.center.x, (int) removed.center.y, (int) removed.center.z,
                    ModSounds.BLACK_FLASH.get(), SoundSource.PLAYERS, 1.25F, 1.4F);
        }
    }

    private static float getCeRatio(ServerPlayer player) {
        if (player == null) return 0.0F;
        return player.getCapability(PlayerJujutsuDataProvider.CAPABILITY)
                .map(PlayerJujutsuData::getCursedEnergyRatio)
                .orElse(0.0F);
    }

    private static boolean hasSimpleDomain(LivingEntity entity) {
        if (!(entity instanceof ServerPlayer player)) return false;
        return player.getCapability(PlayerJujutsuDataProvider.CAPABILITY)
                .map(PlayerJujutsuData::isSimpleDomainActive)
                .orElse(false);
    }

    @SubscribeEvent
    public static void onPlayerLoggedOut(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            endDomain(player.getUUID(), player.server, false);
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent event) {
        ACTIVE.clear();
    }

    private DomainManager() {}
}
