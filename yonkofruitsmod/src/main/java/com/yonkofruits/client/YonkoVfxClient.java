package com.yonkofruits.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import org.joml.Vector3f;

public final class YonkoVfxClient {
    private YonkoVfxClient() {}

    public static void spawnBurst(double x, double y, double z, int primaryColor, int secondaryColor, float radius, String effectId) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        RandomSource rand = level.random;
        DustParticleOptions p1 = dust(primaryColor, Math.min(2.4f, 0.9f + radius * 0.14f));
        DustParticleOptions p2 = dust(secondaryColor, Math.min(2.1f, 0.8f + radius * 0.12f));

        // 1. Expanding horizontal One Piece shockwave ring
        int ringCount = Math.min(48, Math.max(18, (int) (radius * 5)));
        for (int i = 0; i < ringCount; i++) {
            double angle = (Math.PI * 2.0 * i) / ringCount;
            double speed = 0.25 + radius * 0.055;
            double vx = Math.cos(angle) * speed;
            double vz = Math.sin(angle) * speed;
            level.addParticle(i % 2 == 0 ? p1 : p2, x + Math.cos(angle) * 0.6, y + 0.15, z + Math.sin(angle) * 0.6, vx, 0.06, vz);
        }

        // 2. Signature fruit/ability choreography
        String lower = effectId == null ? "" : effectId.toLowerCase();
        if (lower.contains("nika") || lower.contains("drum") || lower.contains("bajrang")) {
            // Gear 5 white cloud swirls + Conqueror's red/black lightning sparks
            for (int i = 0; i < 24; i++) {
                level.addParticle(ParticleTypes.CLOUD,
                        x + (rand.nextDouble() - 0.5) * radius, y + rand.nextDouble() * 2.2, z + (rand.nextDouble() - 0.5) * radius,
                        (rand.nextDouble() - 0.5) * 0.28, 0.18 + rand.nextDouble() * 0.2, (rand.nextDouble() - 0.5) * 0.28);
            }
            for (int i = 0; i < 16; i++) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK,
                        x + (rand.nextDouble() - 0.5) * radius * 1.2, y + rand.nextDouble() * 2.5, z + (rand.nextDouble() - 0.5) * radius * 1.2,
                        (rand.nextDouble() - 0.5) * 0.5, (rand.nextDouble() - 0.5) * 0.4, (rand.nextDouble() - 0.5) * 0.5);
            }
            level.addParticle(ParticleTypes.EXPLOSION_EMITTER, x, y + 0.4, z, 0, 0, 0);
        } else if (lower.contains("dragon") || lower.contains("boro") || lower.contains("kaen") || lower.contains("tatsumaki")) {
            for (int i = 0; i < 32; i++) {
                double a = (i * 0.65);
                double h = i * 0.12;
                level.addParticle(lower.contains("tatsumaki") ? ParticleTypes.SWEEP_ATTACK : ParticleTypes.FLAME,
                        x + Math.cos(a) * radius * 0.45, y + h, z + Math.sin(a) * radius * 0.45,
                        -Math.sin(a) * 0.22, 0.22, Math.cos(a) * 0.22);
            }
            for (int i = 0; i < 14; i++) {
                level.addParticle(ParticleTypes.CAMPFIRE_COSY_SMOKE, x, y + 0.5, z,
                        (rand.nextDouble() - 0.5) * 0.25, 0.16, (rand.nextDouble() - 0.5) * 0.25);
            }
        } else if (lower.contains("magnet") || lower.contains("punk") || lower.contains("assign") || lower.contains("damned")) {
            for (int i = 0; i < 28; i++) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK,
                        x + (rand.nextDouble() - 0.5) * radius, y + rand.nextDouble() * 2.0, z + (rand.nextDouble() - 0.5) * radius,
                        (rand.nextDouble() - 0.5) * 0.55, (rand.nextDouble() - 0.5) * 0.35, (rand.nextDouble() - 0.5) * 0.55);
                level.addParticle(ParticleTypes.ENCHANTED_HIT,
                        x + (rand.nextDouble() - 0.5) * radius * 0.8, y + rand.nextDouble() * 1.8, z + (rand.nextDouble() - 0.5) * radius * 0.8,
                        0, 0.1, 0);
            }
        } else if (lower.contains("phoenix") || lower.contains("hooin") || lower.contains("regen") || lower.contains("resurrection")) {
            for (int i = 0; i < 34; i++) {
                double a = (Math.PI * 2.0 * i) / 34.0;
                level.addParticle(ParticleTypes.SOUL_FIRE_FLAME,
                        x + Math.cos(a) * radius * 0.55, y + (rand.nextDouble() * 2.4), z + Math.sin(a) * radius * 0.55,
                        Math.cos(a) * 0.18, 0.14 + rand.nextDouble() * 0.16, Math.sin(a) * 0.18);
                if (i % 2 == 0) {
                    level.addParticle(ParticleTypes.END_ROD, x, y + 0.8, z,
                            Math.cos(a) * 0.32, 0.12, Math.sin(a) * 0.32);
                }
            }
        } else {
            for (int i = 0; i < 20; i++) {
                level.addParticle(p1, x + (rand.nextDouble() - 0.5) * radius, y + rand.nextDouble() * 1.5, z + (rand.nextDouble() - 0.5) * radius,
                        0, 0.12, 0);
            }
        }

        // Trigger camera shake near big bursts
        Minecraft mc = Minecraft.getInstance();
        if (mc.player != null && mc.player.distanceToSqr(x, y, z) < 36.0 * 36.0) {
            YonkoClientEvents.addCameraShake(Math.min(1.8f, radius * 0.16f));
        }
    }

    public static void spawnAuraTick(double x, double y, double z, int color, boolean dragon, boolean phoenix, boolean magnet, boolean gear5) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level == null) return;
        RandomSource rand = level.random;
        double ox = (rand.nextDouble() - 0.5) * 1.3;
        double oy = rand.nextDouble() * 1.8;
        double oz = (rand.nextDouble() - 0.5) * 1.3;
        if (phoenix) {
            level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x + ox, y + oy, z + oz, 0, 0.06, 0);
        } else if (dragon) {
            level.addParticle(ParticleTypes.FLAME, x + ox, y + 0.15, z + oz, (rand.nextDouble() - 0.5) * 0.04, 0.04, (rand.nextDouble() - 0.5) * 0.04);
        } else if (magnet) {
            level.addParticle(ParticleTypes.ELECTRIC_SPARK, x + ox, y + oy, z + oz, 0, 0.04, 0);
        } else if (gear5) {
            level.addParticle(ParticleTypes.CLOUD, x + ox, y + 1.2 + oy * 0.3, z + oz, 0, 0.03, 0);
        } else {
            level.addParticle(dust(color, 1.0f), x + ox, y + oy, z + oz, 0, 0.04, 0);
        }
    }

    private static DustParticleOptions dust(int argb, float scale) {
        float r = ((argb >> 16) & 0xFF) / 255.0f;
        float g = ((argb >> 8) & 0xFF) / 255.0f;
        float b = (argb & 0xFF) / 255.0f;
        return new DustParticleOptions(new Vector3f(r, g, b), scale);
    }
}
