package com.mythicfruits.client;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.level.Level;

public final class VfxClientHandler {
    private VfxClientHandler() {}

    public static void handlePulse(double x, double y, double z, String kind, int color, float radius, float shake, String banner) {
        Minecraft mc = Minecraft.getInstance();
        Level level = mc.level;
        if (level == null) return;

        ClientState.addShake(shake);
        if (banner != null && !banner.isEmpty()) {
            ClientState.triggerBanner(banner, color, 42);
        }

        int rings = 28;
        for (int i = 0; i < rings; i++) {
            double ang = (Math.PI * 2.0 * i) / rings;
            double rx = Math.cos(ang) * radius;
            double rz = Math.sin(ang) * radius;
            if (kind.contains("fire") || kind.contains("dragon") || kind.contains("magma")) {
                level.addParticle(ParticleTypes.FLAME, x + rx * 0.4, y, z + rz * 0.4, rx * 0.08, 0.12, rz * 0.08);
            } else if (kind.contains("phoenix") || kind.contains("heal") || kind.contains("blue")) {
                level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, x + rx * 0.4, y, z + rz * 0.4, rx * 0.06, 0.14, rz * 0.06);
                level.addParticle(ParticleTypes.END_ROD, x + rx * 0.6, y + 0.3, z + rz * 0.6, rx * 0.04, 0.08, rz * 0.04);
            } else if (kind.contains("mag") || kind.contains("railgun") || kind.contains("thunder")) {
                level.addParticle(ParticleTypes.ELECTRIC_SPARK, x + rx * 0.35, y + 0.2, z + rz * 0.35, rx * 0.12, 0.08, rz * 0.12);
                level.addParticle(ParticleTypes.REVERSE_PORTAL, x + rx * 0.5, y + 0.1, z + rz * 0.5, rx * 0.05, 0.05, rz * 0.05);
            } else {
                level.addParticle(ParticleTypes.CLOUD, x + rx * 0.4, y, z + rz * 0.4, rx * 0.1, 0.08, rz * 0.1);
                level.addParticle(ParticleTypes.END_ROD, x + rx * 0.55, y + 0.25, z + rz * 0.55, rx * 0.06, 0.1, rz * 0.06);
            }
        }
    }
}
