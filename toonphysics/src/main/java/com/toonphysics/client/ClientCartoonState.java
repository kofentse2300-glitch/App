package com.toonphysics.client;

import com.toonphysics.core.AnimationProfile;
import com.toonphysics.core.DoodleKind;
import com.toonphysics.core.EntityCartoonState;
import com.toonphysics.core.MobRigConfig;
import com.toonphysics.core.PartTransform;
import com.toonphysics.core.PocketPhysicsMode;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class ClientCartoonState {
    private static final Map<Integer, EntityCartoonState> STATES = new ConcurrentHashMap<>();
    private static final Map<String, List<String>> DISCOVERED_PARTS = new ConcurrentHashMap<>();

    public static AnimationProfile globalProfile = AnimationProfile.preset("classic");
    public static final Map<String, MobRigConfig> entityRigs = new ConcurrentHashMap<>();
    public static final Map<String, MobRigConfig> speciesRigs = new ConcurrentHashMap<>();

    public static String previewTargetKey = null;
    public static MobRigConfig previewRig = null;
    public static AnimationProfile previewProfile = null;

    // Camera juice state (shake, FOV elastic punch, impact flash, Dutch roll, speedlines)
    public static float cameraKickIntensity = 0.0F;
    public static int cameraKickTicks = 0;
    public static float fovOffset = 0.0F;
    public static float fovTarget = 0.0F;
    public static int flashTicks = 0;
    public static float speedlineAlpha = 0.0F;
    public static float dutchRoll = 0.0F;

    // Last selected sketchpad defaults for instant Shift+Right-Click quick-stamping!
    public static byte[] lastSketchPixels = null;
    public static DoodleKind lastSketchKind = DoodleKind.SPRING;
    public static PocketPhysicsMode lastSketchPhysics = PocketPhysicsMode.BOUNCY_LOW_G;

    private ClientCartoonState() {}

    public static EntityCartoonState getOrCreate(int entityId) {
        return STATES.computeIfAbsent(entityId, k -> new EntityCartoonState());
    }

    public static EntityCartoonState peek(int entityId) {
        return STATES.get(entityId);
    }

    public static void clear() {
        STATES.clear();
        cameraKickTicks = 0;
        cameraKickIntensity = 0.0F;
        fovOffset = 0.0F;
        fovTarget = 0.0F;
        flashTicks = 0;
        speedlineAlpha = 0.0F;
        dutchRoll = 0.0F;
        ComicPopManager.clear();
        clearPreview();
    }

    public static void clearPreview() {
        previewTargetKey = null;
        previewRig = null;
        previewProfile = null;
    }

    public static String speciesKey(LivingEntity entity) {
        ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(entity.getType());
        return key == null ? "minecraft:unknown" : key.toString();
    }

    public static void recordDiscoveredParts(LivingEntity entity, List<String> names) {
        if (names == null || names.isEmpty()) return;
        String sk = speciesKey(entity);
        List<String> existing = DISCOVERED_PARTS.get(sk);
        if (existing == null || existing.size() < names.size()) {
            DISCOVERED_PARTS.put(sk, new ArrayList<>(names));
        }
    }

    public static List<String> getDiscoveredParts(LivingEntity entity) {
        List<String> found = DISCOVERED_PARTS.get(speciesKey(entity));
        if (found != null && !found.isEmpty()) return found;
        return List.of("head", "body", "right_arm", "left_arm", "right_leg", "left_leg");
    }

    public static AnimationProfile resolveProfile(LivingEntity entity) {
        if (previewProfile != null) {
            if (previewTargetKey == null || previewTargetKey.isEmpty()
                    || previewTargetKey.equals(entity.getUUID().toString())
                    || previewTargetKey.equals(speciesKey(entity))) {
                return previewProfile;
            }
        }
        MobRigConfig er = entityRigs.get(entity.getUUID().toString());
        if (er != null && er.animationProfile != null) return er.animationProfile;
        MobRigConfig sr = speciesRigs.get(speciesKey(entity));
        if (sr != null && sr.animationProfile != null) return sr.animationProfile;
        return globalProfile == null ? AnimationProfile.preset("classic") : globalProfile;
    }

    public static Map<String, PartTransform> resolveParts(LivingEntity entity) {
        String uuid = entity.getUUID().toString();
        String sp = speciesKey(entity);
        MobRigConfig sr = speciesRigs.get(sp);
        MobRigConfig er = entityRigs.get(uuid);
        boolean hasPrev = previewRig != null && previewTargetKey != null
                && (previewTargetKey.equals(uuid) || previewTargetKey.equals(sp));
        if (sr == null && er == null && !hasPrev) return Collections.emptyMap();

        Map<String, PartTransform> merged = new LinkedHashMap<>();
        if (sr != null) merged.putAll(sr.parts);
        if (er != null) merged.putAll(er.parts);
        if (hasPrev) {
            merged.clear();
            if (previewTargetKey.equals(uuid) && sr != null) merged.putAll(sr.parts);
            merged.putAll(previewRig.parts);
        }
        return merged;
    }

    public static void applyStudioSync(CompoundTag tag) {
        if (tag.contains("global")) {
            globalProfile = AnimationProfile.fromTag(tag.getCompound("global"));
        }
        entityRigs.clear();
        CompoundTag er = tag.getCompound("entities");
        for (String k : er.getAllKeys()) {
            entityRigs.put(k, MobRigConfig.fromTag(er.getCompound(k)));
        }
        speciesRigs.clear();
        CompoundTag sr = tag.getCompound("species");
        for (String k : sr.getAllKeys()) {
            speciesRigs.put(k, MobRigConfig.fromTag(sr.getCompound(k)));
        }
    }

    public static void tickAll() {
        if (cameraKickTicks > 0) {
            cameraKickTicks--;
            if (cameraKickTicks == 0) cameraKickIntensity = 0.0F;
        }
        if (flashTicks > 0) flashTicks--;
        fovOffset += (fovTarget - fovOffset) * 0.34F;
        fovTarget *= 0.80F;
        ComicPopManager.tick();

        AnimationProfile g = globalProfile;
        STATES.values().forEach(st -> {
            st.stepSpring(g.springStiffness, g.springDamping, 0.05F);
            float targetWheel = (st.wheelSpinTicks > 0 || st.coyoteTicksLeft > 0 || st.peelOutTicks > 0) ? 1.0F : 0.0F;
            st.wheelAlpha += (targetWheel - st.wheelAlpha) * 0.48F;
            if (st.wheelSpinTicks > 0) st.wheelSpinTicks--;
            if (st.peelOutTicks > 0) st.peelOutTicks--;
            if (st.skidTicks > 0) st.skidTicks--;
            if (st.malletPopTicks > 0) st.malletPopTicks--;
            if (st.malletSlamTicks > 0) st.malletSlamTicks--;
            if (st.malletWhackTicks > 0) st.malletWhackTicks--;
            if (st.rugPullTicks > 0) st.rugPullTicks--;
            if (st.boingCooldown > 0) st.boingCooldown--;
            if (st.rugPullCooldown > 0) st.rugPullCooldown--;
            if (st.slamCooldown > 0) st.slamCooldown--;
            if (st.pinwheelTicks > 0) {
                st.pinwheelTicks--;
                st.spinX += st.spinVelX;
                st.spinZ += st.spinVelZ;
            } else {
                st.spinX = 0.0F;
                st.spinZ = 0.0F;
            }
            if (st.wallSplatTicks > 0) st.wallSplatTicks--;
        });
    }
}
