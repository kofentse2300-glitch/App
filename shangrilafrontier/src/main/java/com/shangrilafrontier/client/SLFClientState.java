package com.shangrilafrontier.client;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.LivingEntity;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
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

    // Camera & UI toggles
    public static boolean rpgCameraEnabled = true;
    public static boolean musicEnabled = true;
    public static LivingEntity lockTarget = null;
    public static float cameraShake = 0f;
    public static float smoothFov = 0f;
    public static boolean clayTerrainEnabled = true;

    // Smooth blended player animation channels
    public static float animWalkBlend = 0f;
    public static float animSprintBlend = 0f;
    public static float animCrouchBlend = 0f;
    public static float animAirBlend = 0f;
    public static float animSwingProgress = 0f;
    public static float animPhase = 0f;
    public static int animComboHand = 0;

    public static final class SlashRibbon {
        public final double x, y, z;
        public final int color;
        public final float scale;
        public int age = 0;
        public final int maxAge = 16;
        public final float angleOffset;

        public SlashRibbon(double x, double y, double z, int color, float scale, float angleOffset) {
            this.x = x; this.y = y; this.z = z;
            this.color = color; this.scale = scale; this.angleOffset = angleOffset;
        }
    }

    public static final List<SlashRibbon> RIBBONS = new ArrayList<>();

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

    public static void spawnSlashRibbon(double x, double y, double z, int color, float scale) {
        animSwingProgress = 1.0f;
        animComboHand = 1 - animComboHand;
        cameraShake = Math.min(1.0f, cameraShake + 0.35f * scale);
        if (RIBBONS.size() > 24) RIBBONS.remove(0);
        RIBBONS.add(new SlashRibbon(x, y, z, color, scale, (float) (Math.random() * Math.PI)));
    }

    public static void tickVisuals() {
        cameraShake *= 0.82f;
        animSwingProgress *= 0.78f;
        Iterator<SlashRibbon> it = RIBBONS.iterator();
        while (it.hasNext()) {
            SlashRibbon r = it.next();
            r.age++;
            if (r.age >= r.maxAge) it.remove();
        }
    }

    public static void clear() {
        RIBBONS.clear();
        lockTarget = null;
        cameraShake = 0f;
    }

    private SLFClientState() {}
}
