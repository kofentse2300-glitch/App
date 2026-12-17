package com.devilfruitsmod.client;

import com.devilfruitsmod.core.CameraStyle;
import com.devilfruitsmod.core.GearForm;
import com.devilfruitsmod.network.S2CSyncStatePacket;
import net.minecraft.client.CameraType;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientState {
    public record PlayerView(boolean hasFruit, GearForm form, int gigantTicks) {}

    private static final Map<Integer, PlayerView> PLAYERS = new ConcurrentHashMap<>();
    private static final Set<Integer> HAT_HOLDING = ConcurrentHashMap.newKeySet();

    public static boolean localHasFruit = false;
    public static GearForm localForm = GearForm.BASE;
    public static int localGigantTicks = 0;
    public static int localComboStep = 0;
    public static int localComboDisplayTicks = 0;
    public static int localComboCooldownTicks = 0;
    public static final Map<String, Integer> localCooldowns = new ConcurrentHashMap<>();

    // Idle hat-hold timer (in ticks)
    public static int localIdleTicks = 0;
    public static boolean prevJumpDown = false;
    public static float smoothSpeedFov = 0f;

    // Smooth visual scale interpolation per entity
    private static final Map<Integer, Float> SMOOTH_SCALE = new ConcurrentHashMap<>();

    // Transformation cutscene state
    public static int cutsceneTicks = 0;
    public static int cutsceneTotal = 1;
    public static GearForm cutsceneForm = GearForm.BASE;
    public static float cutsceneBaseYaw = 0f;
    public static CameraType savedCameraType = null;

    // Signature attack camera state
    public static int attackCamTicks = 0;
    public static int attackCamTotal = 1;
    public static CameraStyle attackCamStyle = CameraStyle.NONE;
    public static float attackCamYaw = 0f;
    public static float attackCamPitch = 0f;

    // Screen shake & clean anime impact frame flash
    public static int shakeTicks = 0;
    public static int shakeMaxTicks = 1;
    public static float shakeIntensity = 0f;
    public static int flashTicks = 0;
    public static int flashMaxTicks = 1;
    public static int flashColor = 0xFFFFFFFF;

    public static void updatePlayer(S2CSyncStatePacket pkt, boolean isLocal) {
        GearForm f = GearForm.byIndex(pkt.formIndex());
        PLAYERS.put(pkt.entityId(), new PlayerView(pkt.hasFruit(), f, pkt.gigantTicks()));
        if (isLocal) {
            localHasFruit = pkt.hasFruit();
            localForm = f;
            localGigantTicks = pkt.gigantTicks();
            if (pkt.comboStep() > 0 && pkt.comboStep() != localComboStep) {
                localComboStep = pkt.comboStep();
                localComboDisplayTicks = 32;
            } else if (pkt.comboStep() == 0) {
                localComboStep = 0;
                localComboDisplayTicks = 0;
            }
            localComboCooldownTicks = pkt.comboCooldownTicks();
            localCooldowns.clear();
            localCooldowns.putAll(pkt.cooldowns());
        }
    }

    public static boolean hasFruit(int entityId) {
        PlayerView v = PLAYERS.get(entityId);
        return v != null && v.hasFruit();
    }

    public static GearForm getForm(int entityId) {
        PlayerView v = PLAYERS.get(entityId);
        return (v != null && v.hasFruit()) ? v.form() : GearForm.BASE;
    }

    public static boolean isGigant(int entityId) {
        PlayerView v = PLAYERS.get(entityId);
        return v != null && v.hasFruit() && v.form() == GearForm.GEAR_5 && v.gigantTicks() > 0;
    }

    public static float getVisualScale(int entityId) {
        float target = 1.0f;
        PlayerView v = PLAYERS.get(entityId);
        if (v != null && v.hasFruit()) {
            if (v.form() == GearForm.GEAR_5 && v.gigantTicks() > 0) target = 2.55f;
            else if (v.form() == GearForm.GEAR_4_BOUNCE) target = 1.24f;
            else if (v.form() == GearForm.GEAR_4_SNAKE) target = 1.08f;
        }
        float cur = SMOOTH_SCALE.getOrDefault(entityId, 1.0f);
        float next = cur + (target - cur) * 0.14f;
        SMOOTH_SCALE.put(entityId, next);
        return next;
    }

    public static void setHatHolding(int entityId, boolean holding) {
        if (holding) HAT_HOLDING.add(entityId);
        else HAT_HOLDING.remove(entityId);
    }

    public static boolean isHatHolding(int entityId) {
        return HAT_HOLDING.contains(entityId);
    }

    public static boolean isInCutscene() {
        return cutsceneTicks > 0;
    }

    public static boolean isInAttackCamera() {
        return attackCamTicks > 0 && attackCamStyle != CameraStyle.NONE;
    }

    public static void tickTimers() {
        if (localGigantTicks > 0) localGigantTicks--;
        if (localComboDisplayTicks > 0) {
            localComboDisplayTicks--;
            if (localComboDisplayTicks == 0) localComboStep = 0;
        }
        if (localComboCooldownTicks > 0) localComboCooldownTicks--;
        if (!localCooldowns.isEmpty()) {
            localCooldowns.entrySet().removeIf(e -> {
                int n = e.getValue() - 1;
                if (n <= 0) return true;
                e.setValue(n);
                return false;
            });
        }
        if (cutsceneTicks > 0) cutsceneTicks--;
        if (attackCamTicks > 0) attackCamTicks--;
        if (shakeTicks > 0) shakeTicks--;
        if (flashTicks > 0) flashTicks--;
    }

    public static Map<String, Integer> getCooldownsCopy() {
        return Collections.unmodifiableMap(new HashMap<>(localCooldowns));
    }

    public static void clear() {
        PLAYERS.clear();
        HAT_HOLDING.clear();
        SMOOTH_SCALE.clear();
        localHasFruit = false;
        localForm = GearForm.BASE;
        localGigantTicks = 0;
        localComboStep = 0;
        localComboDisplayTicks = 0;
        localComboCooldownTicks = 0;
        localCooldowns.clear();
        localIdleTicks = 0;
        prevJumpDown = false;
        smoothSpeedFov = 0f;
        cutsceneTicks = 0;
        attackCamTicks = 0;
        attackCamStyle = CameraStyle.NONE;
        savedCameraType = null;
        shakeTicks = 0;
        flashTicks = 0;
    }

    private ClientState() {}
}
