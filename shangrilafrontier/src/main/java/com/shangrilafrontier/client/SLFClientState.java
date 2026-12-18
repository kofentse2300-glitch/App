package com.shangrilafrontier.client;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;
import java.util.HashSet;
import java.util.Set;

public final class SLFClientState {
    public static int level = 1;
    public static int xp = 0;
    public static int skillPoints = 2;
    public static int storyStage = 0;
    public static int combo = 0;
    public static int kills = 0;
    public static float fusionGauge = 0f;
    public static float vorpalSoul = 25f;
    public static boolean lycagonSlain = false;
    public static boolean wezaemonSlain = false;
    public static boolean ctarniddSlain = false;
    public static final Set<String> unlockedSkills = new HashSet<>();

    // Camera, UI & NPC interact prompts
    public static boolean rpgCameraEnabled = true;
    public static boolean musicEnabled = true;
    public static LivingEntity lockTarget = null;
    public static float cameraShake = 0f;
    public static float smoothFov = 0f;
    public static boolean clayTerrainEnabled = true;

    public static int nearbyNpcId = -1;
    public static String nearbyNpcPrompt = "";

    // Smooth blended player animation channels
    public static float animWalkBlend = 0f;
    public static float animSprintBlend = 0f;
    public static float animCrouchBlend = 0f;
    public static float animAirBlend = 0f;
    public static float animSwingProgress = 0f;
    public static float animPhase = 0f;
    public static int animComboHand = 0;
    public static int animAbilityKind = 0;
    public static float animAbilityTimer = 0f;

    public static void applyServerSync(CompoundTag tag) {
        level = tag.getInt("level");
        xp = tag.getInt("xp");
        skillPoints = tag.getInt("sp");
        storyStage = tag.getInt("storyStage");
        combo = tag.getInt("combo");
        kills = tag.getInt("kills");
        fusionGauge = tag.getFloat("fusion");
        vorpalSoul = tag.getFloat("vorpalSoul");
        lycagonSlain = tag.getBoolean("lycagonSlain");
        wezaemonSlain = tag.getBoolean("wezaemonSlain");
        ctarniddSlain = tag.getBoolean("ctarniddSlain");
        unlockedSkills.clear();
        String s = tag.getString("skills");
        if (!s.isEmpty()) {
            for (String p : s.split(",")) {
                if (!p.isEmpty()) unlockedSkills.add(p);
            }
        }
    }

    public static boolean hasSkill(String id) {
        return unlockedSkills.contains(id);
    }

    public static void triggerAbilityAnim(int kind, float duration) {
        animAbilityKind = kind;
        animAbilityTimer = 1.0f;
        animSwingProgress = 1.0f;
        animComboHand = 1 - animComboHand;
        cameraShake = Math.min(1.0f, cameraShake + (kind == 2 ? 0.65f : 0.35f));
    }

    public static void spawnSlashRibbon(double x, double y, double z, int color, float scale) {
        animSwingProgress = 1.0f;
        animComboHand = 1 - animComboHand;
        cameraShake = Math.min(1.0f, cameraShake + 0.32f * scale);
        float yaw = (float) (Math.random() * Math.PI * 2.0);
        if (net.minecraft.client.Minecraft.getInstance().player != null) {
            yaw = (float) Math.toRadians(net.minecraft.client.Minecraft.getInstance().player.getYRot() + 90f);
        }
        SLFAnimeVfxEngine.spawnSlashBurst(x, y, z, yaw, color, scale);
    }

    public static void spawnVfxPacket(int vfxKind, double x, double y, double z, int color, float scale) {
        float yaw = 0f;
        if (net.minecraft.client.Minecraft.getInstance().player != null) {
            yaw = (float) Math.toRadians(net.minecraft.client.Minecraft.getInstance().player.getYRot() + 90f);
        }
        switch (vfxKind) {
            case 1 -> SLFAnimeVfxEngine.spawnDashTrail(x, y, z, yaw, color);
            case 2 -> SLFAnimeVfxEngine.spawnLightningStrike(x, y, z, color);
            case 3 -> SLFAnimeVfxEngine.spawnMagicCircle(x, y, z, color, scale, 48);
            case 4 -> SLFAnimeVfxEngine.spawn(SLFAnimeVfxEngine.VfxType.SHOCKWAVE_RING, x, y, z, 0f, 0f, color, scale, 22);
            default -> SLFAnimeVfxEngine.spawnSlashBurst(x, y, z, yaw, color, scale);
        }
    }

    public static void tickVisuals() {
        cameraShake *= 0.80f;
        animSwingProgress *= 0.78f;
        if (animAbilityTimer > 0f) {
            animAbilityTimer = Math.max(0f, animAbilityTimer - 0.055f);
            if (animAbilityTimer == 0f) animAbilityKind = 0;
        }
        SLFAnimeVfxEngine.tick();
    }

    public static void clear() {
        SLFAnimeVfxEngine.clear();
        lockTarget = null;
        cameraShake = 0f;
        nearbyNpcId = -1;
        nearbyNpcPrompt = "";
    }

    private SLFClientState() {}
}
