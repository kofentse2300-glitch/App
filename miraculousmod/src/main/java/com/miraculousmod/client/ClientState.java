package com.miraculousmod.client;

import com.miraculousmod.core.ComboEngine;
import com.miraculousmod.core.DragonStance;
import com.miraculousmod.core.MiraculousType;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pure data holder synced from server to client.
 * Intentionally free of net.minecraft.client.* imports so classloading is always safe.
 */
public final class ClientState {
    private static final Map<Integer, MiraculousType> REMOTE_ACTIVE = new ConcurrentHashMap<>();

    public static volatile MiraculousType activeType;
    public static volatile DragonStance dragonStance = DragonStance.WIND;
    public static volatile int cdR, maxR = 40, cdZ, maxZ = 120, cdG, maxG = 360;
    public static volatile int chainCount, nextStep = 1;
    public static volatile int decayTicks, decayMax = 48;
    public static volatile int comboCd, comboCdMax = 44;
    public static volatile int staminaUsed, staminaMax = 12;
    public static volatile int armedFlags;
    public static volatile int hoverTicks = 50;
    public static volatile int comboPopTicks;

    // Cutscene & screen feedback
    public static volatile MiraculousType cutsceneType;
    public static volatile int cutsceneTicks;
    public static volatile int cutsceneTotal = 64;
    public static volatile boolean cutsceneDetransform;
    public static volatile String cutsceneBanner = "";
    public static volatile float shakeIntensity;
    public static volatile int shakeTicks;
    public static volatile int shakeMaxTicks = 1;
    public static volatile int flashColor;

    public static void updateLocal(MiraculousType type, DragonStance stance,
                                   int r, int mr, int z, int mz, int g, int mg,
                                   int chain, int step, int dec, int decM,
                                   int ccd, int ccdM, int stam, int stamM,
                                   int flags, int hover) {
        if (chain > chainCount) comboPopTicks = 6;
        activeType = type;
        dragonStance = stance;
        cdR = r; maxR = Math.max(1, mr);
        cdZ = z; maxZ = Math.max(1, mz);
        cdG = g; maxG = Math.max(1, mg);
        chainCount = chain;
        nextStep = step;
        decayTicks = dec; decayMax = Math.max(1, decM);
        comboCd = ccd; comboCdMax = Math.max(1, ccdM);
        staminaUsed = stam; staminaMax = Math.max(1, stamM);
        armedFlags = flags;
        hoverTicks = hover;
    }

    public static void setRemoteActive(int playerId, MiraculousType type) {
        if (type == null) REMOTE_ACTIVE.remove(playerId);
        else REMOTE_ACTIVE.put(playerId, type);
    }

    public static MiraculousType getRemoteActive(int playerId) {
        return REMOTE_ACTIVE.get(playerId);
    }

    public static boolean isWeaponActiveFor(MiraculousType type) {
        return activeType == type && (armedFlags & 32) != 0;
    }

    public static void startCutscene(MiraculousType type, int ticks, boolean detransform, String banner) {
        cutsceneType = type;
        cutsceneTicks = ticks;
        cutsceneTotal = Math.max(1, ticks);
        cutsceneDetransform = detransform;
        cutsceneBanner = banner == null ? "" : banner;
    }

    public static boolean isFullTransformCutscene() {
        return cutsceneTicks > 0 && !cutsceneDetransform && cutsceneTotal >= 40;
    }

    public static void triggerShake(float intensity, int ticks, int flash) {
        if (intensity >= shakeIntensity || shakeTicks <= 0) {
            shakeIntensity = intensity;
            shakeTicks = ticks;
            shakeMaxTicks = Math.max(1, ticks);
        }
        if (flash != 0) flashColor = flash;
    }

    public static void tickClient() {
        if (comboPopTicks > 0) comboPopTicks--;
        if (cutsceneTicks > 0) {
            cutsceneTicks--;
            if (cutsceneTicks == 0) {
                cutsceneBanner = "";
            }
        }
        if (shakeTicks > 0) {
            shakeTicks--;
            if (shakeTicks == 0) {
                shakeIntensity = 0f;
                flashColor = 0;
            }
        }
        // Smooth local countdown between server sync packets
        if (cdR > 0) cdR--;
        if (cdZ > 0) cdZ--;
        if (cdG > 0) cdG--;
        if (comboCd > 0) comboCd--;
        if (decayTicks > 0) {
            decayTicks--;
            if (decayTicks == 0) chainCount = 0;
        }
    }


    public static void reset() {
        REMOTE_ACTIVE.clear();
        activeType = null;
        dragonStance = DragonStance.WIND;
        cdR = 0; cdZ = 0; cdG = 0;
        chainCount = 0; nextStep = 1;
        decayTicks = 0; comboCd = 0;
        staminaUsed = 0; armedFlags = 0;
        hoverTicks = 50; comboPopTicks = 0;
        cutsceneType = null; cutsceneTicks = 0;
        cutsceneTotal = 64; cutsceneDetransform = false;
        cutsceneBanner = "";
        shakeIntensity = 0f; shakeTicks = 0;
        shakeMaxTicks = 1; flashColor = 0;
    }

    public static String getRank() {
        return ComboEngine.computeRank(chainCount);
    }
}
