package com.valentinemod.client;

import com.valentinemod.core.ValentineConstants;
import com.valentinemod.registry.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.world.entity.Entity;

public final class ClientPacketBridge {
    public static void playAnim(int entityId, String animName, int fadeTicks) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity entity = mc.level.getEntity(entityId);
        if (entity instanceof AbstractClientPlayer player) {
            ValentinePlayerAnimator.playAction(player, animName, fadeTicks);
        }
    }

    public static void spawnVfx(double x, double y, double z, int vfxType, int variant) {
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;
        switch (vfxType) {
            case ValentineConstants.VFX_PETAL_SWEEP -> {
                int count = 10 + variant * 4;
                for (int i = 0; i < count; i++) {
                    double angle = (Math.PI * 2.0 * i) / count;
                    level.addParticle(ModParticles.ROSE_PETAL.get(),
                            x + Math.cos(angle) * 0.9, y + 0.1, z + Math.sin(angle) * 0.9,
                            Math.cos(angle) * 0.12, 0.04, Math.sin(angle) * 0.12);
                }
            }
            case ValentineConstants.VFX_HEART_RING -> level.addParticle(ModParticles.HEART_RING.get(), x, y, z, 0, 0, 0);
            default -> level.addParticle(ModParticles.FLOATING_HEART.get(), x, y, z, 0, 0.05, 0);
        }
    }

    private ClientPacketBridge() {}
}
