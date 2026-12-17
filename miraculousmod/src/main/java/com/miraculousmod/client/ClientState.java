package com.miraculousmod.client;

import com.miraculousmod.core.ComboEngine;
import com.miraculousmod.core.DragonStance;
import com.miraculousmod.core.MiraculousType;
import com.miraculousmod.core.PlayerMiraculousState;
import net.minecraft.world.phys.Vec3;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Pure data holder synced from server to client + client-side swing/FOV state.
 * Intentionally free of net.minecraft.client.* imports so classloading is always safe.
 */
public final class ClientState {
    private static final Map<Integer, MiraculousType> REMOTE_ACTIVE = new ConcurrentHashMap<>();
    private static final Map<Integer, Integer> REMOTE_FLAGS = new ConcurrentHashMap<>();

    public static volatile MiraculousType activeType;
    public static volatile DragonStance dragonStance = DragonStance.WIND;
    public static volatile int cdR, maxR = 10, cdZ, maxZ = 36, cdG, maxG = 100;
    public static volatile int chainCount, nextStep = 1;
    public static volatile int decayTicks, decayMax = 64;
    public static volatile int comboCd, comboCdMax = 10;
    public static volatile int staminaUsed, staminaMax = 24;
    public static volatile int armedFlags;
    public static volatile int hoverTicks = 120;
    public static volatile int comboPopTicks;

    // Client-authoritative active swing (Ladybug Yo-Yo / Queen Bee Top)
    public static volatile boolean swingActive;
    public static volatile boolean swingIsBee;
    public static volatile Vec3 swingAnchor = Vec3.ZERO;
    public static volatile double swingRopeLen = 14.0;
    public static volatile int swingCooldownLocal;
    public static volatile int localAirJumps;
    public static volatile float smoothSpeedFov;

    // Cutscene & screen feedback
    public static volatile MiraculousType cutsceneType;
    public static volatile int cutsceneTicks;
    public static volatile int cutsceneTotal = MiraculousType.CUTSCENE_TICKS;
    public static volatile boolean cutsceneDetransform;
    public static volatile boolean cutsceneSkipSent;
    public static volatile String cutsceneBanner = "";
    public static volatile float cutsceneBaseYaw;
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
        if (type != activeType) {
            swingActive = false;
            localAirJumps = 0;
        }
        activeType = type;
        dragonStance = stance;
        cdR = Math.max(r, swingCooldownLocal);
        maxR = Math.max(1, mr);
        cdZ = z; maxZ = Math.max(1, mz);
        cdG = g; maxG = Math.max(1, mg);
        chainCount = chain;
        nextStep = step;
        decayTicks = dec; decayMax = Math.max(1, decM);
        comboCd = ccd; comboCdMax = Math.max(1, ccdM);
        staminaUsed = stam; staminaMax = Math.max(1, stamM);
        armedFlags = flags;
        if (!swingActive) hoverTicks = Math.max(hoverTicks, hover);
    }

    public static void setRemoteActive(int playerId, MiraculousType type, int flags) {
        if (type == null) {
            REMOTE_ACTIVE.remove(playerId);
            REMOTE_FLAGS.remove(playerId);
        } else {
            REMOTE_ACTIVE.put(playerId, type);
            REMOTE_FLAGS.put(playerId, flags);
        }
    }

    public static MiraculousType getRemoteActive(int playerId) {
        return REMOTE_ACTIVE.get(playerId);
    }

    public static boolean isElementalBody(int playerId, boolean isLocal) {
        int flags = isLocal ? armedFlags : REMOTE_FLAGS.getOrDefault(playerId, 0);
        return (flags & (PlayerMiraculousState.FLAG_WIND_FORM | PlayerMiraculousState.FLAG_WATER_FORM)) != 0;
    }

    public static boolean hasFlag(int bit) {
        return (armedFlags & bit) != 0;
    }

    public static boolean isWeaponActiveFor(MiraculousType type) {
        return activeType == type && (hasFlag(PlayerMiraculousState.FLAG_WEAPON_ACTIVE) || swingActive);
    }

    public static void startCutscene(MiraculousType type, int ticks, boolean detransform, String banner) {
        cutsceneType = type;
        cutsceneTicks = ticks;
        cutsceneTotal = Math.max(1, ticks);
        cutsceneDetransform = detransform;
        cutsceneSkipSent = false;
        cutsceneBanner = banner == null ? "" : banner;
        if (ticks >= 30 && !detransform) {
            swingActive = false;
        }
    }

    public static boolean isFullTransformCutscene() {
        return cutsceneTicks > 0 && !cutsceneDetransform && cutsceneTotal >= 30;
    }

    public static int getCutsceneElapsed() {
        return Math.max(0, cutsceneTotal - cutsceneTicks);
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
        if (swingCooldownLocal > 0) swingCooldownLocal--;
        if (cutsceneTicks > 0) {
            cutsceneTicks--;
            if (cutsceneTicks == 0) {
                cutsceneBanner = "";
                cutsceneSkipSent = false;
            }
        }
        if (shakeTicks > 0) {
            shakeTicks--;
            if (shakeTicks == 0) {
                shakeIntensity = 0f;
                flashColor = 0;
            }
        }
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
        REMOTE_FLAGS.clear();
        activeType = null;
        dragonStance = DragonStance.WIND;
        cdR = 0; cdZ = 0; cdG = 0;
        chainCount = 0; nextStep = 1;
        decayTicks = 0; comboCd = 0;
        staminaUsed = 0; armedFlags = 0;
        hoverTicks = 120; comboPopTicks = 0;
        swingActive = false; swingIsBee = false;
        swingAnchor = Vec3.ZERO; swingCooldownLocal = 0;
        localAirJumps = 0; smoothSpeedFov = 0f;
        cutsceneType = null; cutsceneTicks = 0;
        cutsceneTotal = MiraculousType.CUTSCENE_TICKS;
        cutsceneDetransform = false; cutsceneSkipSent = false;
        cutsceneBanner = "";
        shakeIntensity = 0f; shakeTicks = 0;
        shakeMaxTicks = 1; flashColor = 0;
    }

    public static String getRank() {
        return ComboEngine.computeRank(chainCount);
    }
}
