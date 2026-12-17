package com.toonphysics.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

/**
 * Full customizable rubber-hose & locomotive animation profile, shared between
 * global defaults, per-species profiles, and per-entity overrides.
 */
public class AnimationProfile {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    public float squashIntensity = 1.25F;
    public float springStiffness = 210.0F;
    public float springDamping = 10.5F;
    public float noodleFactor = 1.15F;       // curved rubber-hose limb bow
    public float locomotiveLean = 1.25F;     // forward piston sprint lean & stride arc
    public float wheelSpinSpeed = 1.40F;     // spinning wheel-of-feet speed
    public float idleBounceAmp = 1.10F;      // classic 1930s double-bounce idle
    public float idleBounceFreq = 2.0F;      // beats per second (120 BPM = 2.0)
    public float overshoot = 1.20F;          // follow-through exaggeration
    public float headBobble = 1.05F;         // secondary head tilt lag
    public boolean curvedHoseLimbs = true;   // 5-segment curved rubber-hose arms
    public boolean wheelLegsEnabled = true;
    public boolean showHudHints = true;
    public CartoonMath.StepMode stepMode = CartoonMath.StepMode.SMOOTH;
    public List<AnimationClip> clips = new ArrayList<>();

    public AnimationProfile() {}

    public AnimationProfile copy() {
        AnimationProfile p = new AnimationProfile();
        p.squashIntensity = squashIntensity;
        p.springStiffness = springStiffness;
        p.springDamping = springDamping;
        p.noodleFactor = noodleFactor;
        p.locomotiveLean = locomotiveLean;
        p.wheelSpinSpeed = wheelSpinSpeed;
        p.idleBounceAmp = idleBounceAmp;
        p.idleBounceFreq = idleBounceFreq;
        p.overshoot = overshoot;
        p.headBobble = headBobble;
        p.curvedHoseLimbs = curvedHoseLimbs;
        p.wheelLegsEnabled = wheelLegsEnabled;
        p.showHudHints = showHudHints;
        p.stepMode = stepMode;
        for (AnimationClip c : clips) {
            p.clips.add(c.copy());
        }
        return p;
    }

    public void clampAll() {
        squashIntensity = CartoonMath.clamp(squashIntensity, 0.0F, 3.0F);
        springStiffness = CartoonMath.clamp(springStiffness, 30.0F, 600.0F);
        springDamping = CartoonMath.clamp(springDamping, 1.5F, 35.0F);
        noodleFactor = CartoonMath.clamp(noodleFactor, 0.0F, 2.5F);
        locomotiveLean = CartoonMath.clamp(locomotiveLean, 0.0F, 2.5F);
        wheelSpinSpeed = CartoonMath.clamp(wheelSpinSpeed, 0.2F, 3.5F);
        idleBounceAmp = CartoonMath.clamp(idleBounceAmp, 0.0F, 2.5F);
        idleBounceFreq = CartoonMath.clamp(idleBounceFreq, 0.4F, 5.0F);
        overshoot = CartoonMath.clamp(overshoot, 0.0F, 2.5F);
        headBobble = CartoonMath.clamp(headBobble, 0.0F, 2.5F);
        if (stepMode == null) stepMode = CartoonMath.StepMode.SMOOTH;
        if (clips == null) clips = new ArrayList<>();
    }

    public static AnimationProfile preset(String id) {
        AnimationProfile p = new AnimationProfile();
        if (id == null) return p;
        switch (id.toLowerCase()) {
            case "classic" -> {
                p.squashIntensity = 1.85F; p.noodleFactor = 1.75F; p.locomotiveLean = 1.85F;
                p.idleBounceAmp = 1.70F; p.idleBounceFreq = 2.3F; p.overshoot = 1.85F;
                p.headBobble = 1.65F; p.wheelSpinSpeed = 2.1F;
                p.springStiffness = 250.0F; p.springDamping = 7.2F; p.curvedHoseLimbs = true;
                p.stepMode = CartoonMath.StepMode.SMOOTH;
            }
            case "slapstick" -> {
                p.squashIntensity = 2.45F; p.noodleFactor = 2.1F; p.locomotiveLean = 2.1F;
                p.idleBounceAmp = 1.9F; p.idleBounceFreq = 2.8F; p.overshoot = 2.2F;
                p.headBobble = 2.0F; p.wheelSpinSpeed = 2.6F;
                p.springStiffness = 280.0F; p.springDamping = 4.8F; p.curvedHoseLimbs = true;
                p.stepMode = CartoonMath.StepMode.JELLY;
            }
            case "stepped" -> {
                p.squashIntensity = 1.65F; p.noodleFactor = 1.4F; p.locomotiveLean = 1.55F;
                p.idleBounceAmp = 1.25F; p.overshoot = 1.6F;
                p.springStiffness = 260.0F; p.springDamping = 10.0F; p.curvedHoseLimbs = true;
                p.stepMode = CartoonMath.StepMode.ON_TWOS;
            }
            case "subtle" -> {
                p.squashIntensity = 0.65F; p.noodleFactor = 0.45F; p.locomotiveLean = 0.6F;
                p.idleBounceAmp = 0.4F; p.overshoot = 0.55F; p.headBobble = 0.45F;
                p.curvedHoseLimbs = false; p.stepMode = CartoonMath.StepMode.SMOOTH;
            }
            case "vanilla" -> {
                p.squashIntensity = 0.0F; p.noodleFactor = 0.0F; p.locomotiveLean = 0.0F;
                p.idleBounceAmp = 0.0F; p.overshoot = 0.0F; p.headBobble = 0.0F;
                p.curvedHoseLimbs = false; p.wheelLegsEnabled = false;
                p.stepMode = CartoonMath.StepMode.SMOOTH;
            }
            default -> {}
        }
        return p;
    }

    public static AnimationClip createSampleWaveClip() {
        AnimationClip c = new AnimationClip("Rubber Wave", "idle", "right_arm", 24.0F);
        c.keyframes.add(new Keyframe(0.0F, -145, 0, -28, 0, 1.0F, CartoonMath.Easing.OVERSHOOT));
        c.keyframes.add(new Keyframe(0.5F, -155, 0, 26, -1.0F, 1.12F, CartoonMath.Easing.OVERSHOOT));
        c.keyframes.add(new Keyframe(1.0F, -145, 0, -28, 0, 1.0F, CartoonMath.Easing.OVERSHOOT));
        return c;
    }

    public CompoundTag toTag() {
        clampAll();
        CompoundTag t = new CompoundTag();
        t.putFloat("sq", squashIntensity);
        t.putFloat("st", springStiffness);
        t.putFloat("dm", springDamping);
        t.putFloat("nd", noodleFactor);
        t.putFloat("ln", locomotiveLean);
        t.putFloat("ws", wheelSpinSpeed);
        t.putFloat("ia", idleBounceAmp);
        t.putFloat("if", idleBounceFreq);
        t.putFloat("ov", overshoot);
        t.putFloat("hb", headBobble);
        t.putBoolean("ch", curvedHoseLimbs);
        t.putBoolean("wl", wheelLegsEnabled);
        t.putBoolean("hh", showHudHints);
        t.putInt("sm", stepMode.ordinal());
        ListTag list = new ListTag();
        for (int i = 0; i < Math.min(clips.size(), 24); i++) {
            list.add(clips.get(i).toTag());
        }
        t.put("cl", list);
        return t;
    }

    public static AnimationProfile fromTag(CompoundTag t) {
        AnimationProfile p = new AnimationProfile();
        if (t.contains("sq")) p.squashIntensity = t.getFloat("sq");
        if (t.contains("st")) p.springStiffness = t.getFloat("st");
        if (t.contains("dm")) p.springDamping = t.getFloat("dm");
        if (t.contains("nd")) p.noodleFactor = t.getFloat("nd");
        if (t.contains("ln")) p.locomotiveLean = t.getFloat("ln");
        if (t.contains("ws")) p.wheelSpinSpeed = t.getFloat("ws");
        if (t.contains("ia")) p.idleBounceAmp = t.getFloat("ia");
        if (t.contains("if")) p.idleBounceFreq = t.getFloat("if");
        if (t.contains("ov")) p.overshoot = t.getFloat("ov");
        if (t.contains("hb")) p.headBobble = t.getFloat("hb");
        if (t.contains("ch")) p.curvedHoseLimbs = t.getBoolean("ch");
        if (t.contains("wl")) p.wheelLegsEnabled = t.getBoolean("wl");
        if (t.contains("hh")) p.showHudHints = t.getBoolean("hh");
        p.stepMode = CartoonMath.StepMode.byOrdinal(t.getInt("sm"));
        ListTag list = t.getList("cl", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(list.size(), 24); i++) {
            p.clips.add(AnimationClip.fromTag(list.getCompound(i)));
        }
        p.clampAll();
        return p;
    }

    public String toJson() {
        return GSON.toJson(this);
    }

    public static AnimationProfile fromJson(String json) {
        if (json == null || json.isBlank()) return null;
        try {
            AnimationProfile p = GSON.fromJson(json, AnimationProfile.class);
            if (p != null) p.clampAll();
            return p;
        } catch (Exception ignored) {
            return null;
        }
    }
}
