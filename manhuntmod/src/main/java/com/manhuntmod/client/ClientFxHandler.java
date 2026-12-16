package com.manhuntmod.client;

import com.manhuntmod.ModParticles;
import com.manhuntmod.network.FxPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;

public class ClientFxHandler {
    public static void handle(FxPacket p) {
        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        if (level == null) return;

        switch (p.kind()) {
            case FxPacket.GUN_RECOIL -> {
                if (mc.player != null && p.entityId() == mc.player.getId()) {
                    ClientManhuntState.recoilAmount = Math.min(1.0F, ClientManhuntState.recoilAmount + 0.55F);
                    ClientManhuntState.muzzleFlashTicks = 2;
                    ClientManhuntState.screenShake = Math.min(1.5F, ClientManhuntState.screenShake + 0.35F);
                }
                for (int i = 0; i < 4; i++) {
                    level.addParticle(ModParticles.BULLET_SPARK.get(),
                            p.x(), p.y(), p.z(),
                            p.dx() * 0.3 + (level.random.nextDouble() - 0.5) * 0.15,
                            p.dy() * 0.3 + (level.random.nextDouble() - 0.5) * 0.15,
                            p.dz() * 0.3 + (level.random.nextDouble() - 0.5) * 0.15);
                }
            }
            case FxPacket.BULLET_BLAST -> {
                level.addParticle(ModParticles.SHOCKWAVE_RING.get(), p.x(), p.y(), p.z(), 0, 0, 0);
                level.addParticle(ParticleTypes.EXPLOSION, p.x(), p.y(), p.z(), 0, 0, 0);
                for (int i = 0; i < 12; i++) {
                    level.addParticle(ModParticles.BULLET_SPARK.get(),
                            p.x(), p.y(), p.z(),
                            (level.random.nextDouble() - 0.5) * 0.55,
                            level.random.nextDouble() * 0.45,
                            (level.random.nextDouble() - 0.5) * 0.55);
                }
            }
            case FxPacket.SHIELD_SHOCKWAVE -> {
                if (mc.player != null && p.entityId() == mc.player.getId()) {
                    ClientManhuntState.screenShake = 1.4F;
                }
                level.addParticle(ModParticles.SHOCKWAVE_RING.get(), p.x(), p.y(), p.z(), 0, 0.02, 0);
                for (int i = 0; i < 28; i++) {
                    double a = (i / 28.0) * Math.PI * 2.0;
                    level.addParticle(ModParticles.BULLET_SPARK.get(),
                            p.x() + Math.cos(a) * 0.8, p.y(), p.z() + Math.sin(a) * 0.8,
                            Math.cos(a) * 0.75, 0.08, Math.sin(a) * 0.75);
                }
            }
            case FxPacket.ROOF_COLLAPSE -> {
                ClientManhuntState.screenShake = 2.2F;
                for (int i = 0; i < 24; i++) {
                    level.addParticle(ModParticles.DEBRIS_CHIP.get(),
                            p.x() + (level.random.nextDouble() - 0.5) * 3.0,
                            p.y() + (level.random.nextDouble() - 0.5) * 1.2,
                            p.z() + (level.random.nextDouble() - 0.5) * 3.0,
                            (level.random.nextDouble() - 0.5) * 0.3,
                            -0.1,
                            (level.random.nextDouble() - 0.5) * 0.3);
                    level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE,
                            p.x() + (level.random.nextDouble() - 0.5) * 3.5,
                            p.y(),
                            p.z() + (level.random.nextDouble() - 0.5) * 3.5,
                            0, 0.04, 0);
                }
            }
            case FxPacket.BLOCK_CARVE -> {
                for (int i = 0; i < 8; i++) {
                    level.addParticle(ModParticles.DEBRIS_CHIP.get(),
                            p.x(), p.y(), p.z(),
                            -p.dx() * 0.2 + (level.random.nextDouble() - 0.5) * 0.25,
                            level.random.nextDouble() * 0.2,
                            -p.dz() * 0.2 + (level.random.nextDouble() - 0.5) * 0.25);
                }
            }
        }
    }
}
