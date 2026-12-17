package com.rigstudio.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.rigstudio.data.AnimationClip;
import com.rigstudio.data.BlendMode;
import com.rigstudio.data.BoneMirror;
import com.rigstudio.data.BoneTransform;
import com.rigstudio.data.RigState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Coordinates runtime rig playback, Studio Mode live preview override,
 * discovered bone caching, and safe ModelPart save/restore around rendering.
 */
public final class ClientRigManager {
    private static final float DEG_TO_RAD = (float) (Math.PI / 180.0);

    private static final class SavedPart {
        final ModelPart part;
        final float x, y, z, xRot, yRot, zRot, xScale, yScale, zScale;
        final boolean visible;

        SavedPart(ModelPart p) {
            this.part = p;
            this.x = p.x;
            this.y = p.y;
            this.z = p.z;
            this.xRot = p.xRot;
            this.yRot = p.yRot;
            this.zRot = p.zRot;
            this.xScale = p.xScale;
            this.yScale = p.yScale;
            this.zScale = p.zScale;
            this.visible = p.visible;
        }

        void restore() {
            part.x = x;
            part.y = y;
            part.z = z;
            part.xRot = xRot;
            part.yRot = yRot;
            part.zRot = zRot;
            part.xScale = xScale;
            part.yScale = yScale;
            part.zScale = zScale;
            part.visible = visible;
        }
    }

    private static final class PlaybackTracker {
        String clipName = "";
        float prevTick = 0.0F;
        float currentTick = 0.0F;
        boolean finished = false;
    }

    private record ActiveEvaluation(Map<String, BoneTransform> pose, BlendMode blendMode) {
    }

    private static final Map<Integer, RigState> STATES = new HashMap<>();
    private static final Map<Integer, PlaybackTracker> PLAYBACK = new HashMap<>();
    private static final Map<Integer, List<ModelRigInspector.BoneEntry>> LAST_BONES = new HashMap<>();
    private static final Deque<List<SavedPart>> RESTORE_STACK = new ArrayDeque<>();

    // Live Studio Mode preview override
    private static int studioEntityId = -1;
    private static AnimationClip studioClip = null;
    private static float studioTick = 0.0F;
    private static Map<String, BoneTransform> studioPoseOverride = null;
    private static String studioSelectedBone = "root";

    private ClientRigManager() {
    }

    public static void clearAll() {
        STATES.clear();
        PLAYBACK.clear();
        LAST_BONES.clear();
        RESTORE_STACK.clear();
        clearStudioPreview();
        RigClipStorage.clearSynced();
    }

    public static void updateRemoteState(int entityId, RigState state) {
        if (state == null || !state.rigged) {
            STATES.remove(entityId);
            PLAYBACK.remove(entityId);
            return;
        }
        RigState prev = STATES.put(entityId, state.copy());
        if (prev == null || !safeEq(prev.activeClip, state.activeClip) || (!prev.playing && state.playing)) {
            PlaybackTracker tr = PLAYBACK.computeIfAbsent(entityId, k -> new PlaybackTracker());
            tr.clipName = state.activeClip;
            tr.prevTick = 0.0F;
            tr.currentTick = 0.0F;
            tr.finished = false;
        }
    }

    public static RigState getState(int entityId) {
        RigState s = STATES.get(entityId);
        return s != null ? s.copy() : new RigState();
    }

    public static void setStudioPreview(int entityId, AnimationClip clip, float tick, Map<String, BoneTransform> poseOverride, String selectedBone) {
        studioEntityId = entityId;
        studioClip = clip;
        studioTick = tick;
        studioPoseOverride = poseOverride;
        studioSelectedBone = selectedBone != null ? selectedBone : "root";
    }

    public static void clearStudioPreview() {
        studioEntityId = -1;
        studioClip = null;
        studioTick = 0.0F;
        studioPoseOverride = null;
        studioSelectedBone = "root";
    }

    public static int getStudioEntityId() {
        return studioEntityId;
    }

    public static String getStudioSelectedBone() {
        return studioSelectedBone;
    }

    public static List<ModelRigInspector.BoneEntry> getKnownBones(int entityId) {
        List<ModelRigInspector.BoneEntry> list = LAST_BONES.get(entityId);
        if (list != null && !list.isEmpty()) {
            return list;
        }
        return Collections.singletonList(new ModelRigInspector.BoneEntry("root", 0, null));
    }

    public static void clientTick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.isPaused()) {
            return;
        }
        List<Integer> toPrune = null;
        for (Map.Entry<Integer, RigState> entry : STATES.entrySet()) {
            int id = entry.getKey();
            if (mc.level.getEntity(id) == null) {
                if (toPrune == null) {
                    toPrune = new ArrayList<>();
                }
                toPrune.add(id);
                continue;
            }
            if (!(mc.level.getEntity(id) instanceof LivingEntity living)) {
                continue;
            }
            RigState state = entry.getValue();
            if (!state.rigged) {
                continue;
            }
            String chosenName = resolveActiveClipName(living, state);
            if (chosenName == null || chosenName.isBlank()) {
                PLAYBACK.remove(id);
                continue;
            }
            AnimationClip clip = RigClipStorage.getClip(chosenName);
            if (clip == null) {
                continue;
            }
            PlaybackTracker tr = PLAYBACK.computeIfAbsent(id, k -> new PlaybackTracker());
            if (!safeEq(tr.clipName, chosenName)) {
                tr.clipName = chosenName;
                tr.prevTick = 0.0F;
                tr.currentTick = 0.0F;
                tr.finished = false;
            }
            tr.prevTick = tr.currentTick;
            boolean shouldLoop = state.playing && safeEq(chosenName, state.activeClip) ? state.loop : clip.loop;
            float speed = AnimationClip.clampSpeed(state.speed * clip.speed);
            if (!tr.finished) {
                tr.currentTick += speed;
                if (tr.currentTick >= clip.durationTicks) {
                    if (shouldLoop) {
                        tr.currentTick = tr.currentTick % clip.durationTicks;
                        tr.prevTick = Math.max(0.0F, tr.currentTick - speed);
                    } else {
                        tr.currentTick = clip.durationTicks;
                        tr.finished = true;
                    }
                }
            }
        }
        if (toPrune != null) {
            for (Integer id : toPrune) {
                STATES.remove(id);
                PLAYBACK.remove(id);
                LAST_BONES.remove(id);
            }
        }
    }

    private static String resolveActiveClipName(LivingEntity entity, RigState state) {
        if (state.playing && state.activeClip != null && !state.activeClip.isBlank()) {
            return state.activeClip;
        }
        if (!state.stateClips.isEmpty()) {
            if (entity.swinging && state.stateClips.containsKey("attack")) {
                return state.stateClips.get("attack");
            }
            if (!entity.onGround() && state.stateClips.containsKey("jump")) {
                return state.stateClips.get("jump");
            }
            Vec3 vel = entity.getDeltaMovement();
            double horiz = vel.x * vel.x + vel.z * vel.z;
            if (horiz > 0.0025D && state.stateClips.containsKey("walk")) {
                return state.stateClips.get("walk");
            }
            if (horiz <= 0.0025D && state.stateClips.containsKey("idle")) {
                return state.stateClips.get("idle");
            }
            if (state.stateClips.containsKey("always")) {
                return state.stateClips.get("always");
            }
        }
        return null;
    }

    private static ActiveEvaluation evaluateForEntity(LivingEntity entity, float partialTicks) {
        if (entity == null) {
            return null;
        }
        int id = entity.getId();
        if (id == studioEntityId && studioClip != null) {
            if (studioPoseOverride != null) {
                return new ActiveEvaluation(studioPoseOverride, studioClip.blendMode);
            }
            return new ActiveEvaluation(studioClip.evaluate(studioTick), studioClip.blendMode);
        }
        RigState state = STATES.get(id);
        if (state == null || !state.rigged) {
            return null;
        }
        String clipName = resolveActiveClipName(entity, state);
        if (clipName == null || clipName.isBlank()) {
            return null;
        }
        AnimationClip clip = RigClipStorage.getClip(clipName);
        if (clip == null) {
            return null;
        }
        PlaybackTracker tr = PLAYBACK.get(id);
        if (tr != null && tr.finished && !clip.holdEnd) {
            boolean shouldLoop = state.playing && safeEq(clipName, state.activeClip) ? state.loop : clip.loop;
            if (!shouldLoop) {
                return null;
            }
        }
        float t = tr != null ? Mth.lerp(partialTicks, tr.prevTick, tr.currentTick) : 0.0F;
        BlendMode mode = state.blendMode != null ? state.blendMode : clip.blendMode;
        return new ActiveEvaluation(clip.evaluate(t), mode);
    }

    public static void applyRootTransform(LivingEntity entity, PoseStack poseStack, float partialTicks) {
        ActiveEvaluation eval = evaluateForEntity(entity, partialTicks);
        if (eval == null || eval.pose.isEmpty()) {
            return;
        }
        BoneTransform root = findTransform(eval.pose, "root");
        if (root == null || root.isNearIdentity()) {
            return;
        }
        if (Math.abs(root.px) > 1e-3F || Math.abs(root.py) > 1e-3F || Math.abs(root.pz) > 1e-3F) {
            poseStack.translate(root.px / 16.0F, root.py / 16.0F, root.pz / 16.0F);
        }
        if (Math.abs(root.rx) > 1e-3F || Math.abs(root.ry) > 1e-3F || Math.abs(root.rz) > 1e-3F) {
            float pivotY = Math.max(0.4F, entity.getBbHeight() * 0.5F);
            poseStack.translate(0.0F, pivotY, 0.0F);
            if (Math.abs(root.ry) > 1e-3F) {
                poseStack.mulPose(Axis.YP.rotationDegrees(root.ry));
            }
            if (Math.abs(root.rx) > 1e-3F) {
                poseStack.mulPose(Axis.XP.rotationDegrees(root.rx));
            }
            if (Math.abs(root.rz) > 1e-3F) {
                poseStack.mulPose(Axis.ZP.rotationDegrees(root.rz));
            }
            poseStack.translate(0.0F, -pivotY, 0.0F);
        }
        if (Math.abs(root.sx - 1.0F) > 1e-3F || Math.abs(root.sy - 1.0F) > 1e-3F || Math.abs(root.sz - 1.0F) > 1e-3F) {
            poseStack.scale(root.sx, root.sy, root.sz);
        }
    }

    public static boolean beforeModelRender(LivingEntity entity, EntityModel<?> model, float partialTicks) {
        if (entity == null || model == null) {
            return false;
        }
        int id = entity.getId();
        boolean isStudioTarget = (id == studioEntityId);
        ActiveEvaluation eval = evaluateForEntity(entity, partialTicks);
        if (!isStudioTarget && (eval == null || eval.pose.isEmpty())) {
            return false;
        }

        ModelRigInspector.InspectedRig rig = ModelRigInspector.inspect(model);
        if (isStudioTarget) {
            LAST_BONES.put(id, rig.entries);
        }
        if (eval == null || eval.pose.isEmpty()) {
            return false;
        }

        List<SavedPart> saved = new ArrayList<>(rig.byName.size() + rig.overlaysToParent.size());
        Map<ModelPart, Boolean> recorded = new LinkedHashMap<>();
        boolean additive = eval.blendMode == BlendMode.ADDITIVE;

        for (Map.Entry<String, BoneTransform> entry : eval.pose.entrySet()) {
            String boneName = entry.getKey();
            if ("root".equalsIgnoreCase(boneName)) {
                continue;
            }
            ModelPart part = rig.find(boneName);
            if (part == null) {
                continue;
            }
            if (recorded.putIfAbsent(part, Boolean.TRUE) == null) {
                saved.add(new SavedPart(part));
            }
            BoneTransform t = entry.getValue();
            if (additive) {
                part.xRot += t.rx * DEG_TO_RAD;
                part.yRot += t.ry * DEG_TO_RAD;
                part.zRot += t.rz * DEG_TO_RAD;
                part.x += t.px;
                part.y += t.py;
                part.z += t.pz;
                part.xScale *= t.sx;
                part.yScale *= t.sy;
                part.zScale *= t.sz;
            } else {
                part.xRot = t.rx * DEG_TO_RAD;
                part.yRot = t.ry * DEG_TO_RAD;
                part.zRot = t.rz * DEG_TO_RAD;
                part.x += t.px;
                part.y += t.py;
                part.z += t.pz;
                part.xScale = t.sx;
                part.yScale = t.sy;
                part.zScale = t.sz;
            }
        }

        if (saved.isEmpty()) {
            return false;
        }

        // Sync humanoid/player outer layer overlays (hat, jacket, sleeves, pants)
        for (Map.Entry<ModelPart, ModelPart> ov : rig.overlaysToParent.entrySet()) {
            ModelPart overlay = ov.getKey();
            ModelPart parent = ov.getValue();
            if (recorded.containsKey(parent)) {
                saved.add(new SavedPart(overlay));
                overlay.copyFrom(parent);
            }
        }

        RESTORE_STACK.push(saved);
        return true;
    }

    public static void afterModelRender() {
        List<SavedPart> saved = RESTORE_STACK.poll();
        if (saved == null) {
            return;
        }
        for (SavedPart sp : saved) {
            sp.restore();
        }
    }

    private static BoneTransform findTransform(Map<String, BoneTransform> pose, String name) {
        BoneTransform direct = pose.get(name);
        if (direct != null) {
            return direct;
        }
        String norm = BoneMirror.normalizeKey(name);
        for (Map.Entry<String, BoneTransform> e : pose.entrySet()) {
            if (BoneMirror.normalizeKey(e.getKey()).equals(norm)) {
                return e.getValue();
            }
        }
        return null;
    }

    private static boolean safeEq(String a, String b) {
        return a == null ? b == null : a.equals(b);
    }
}
