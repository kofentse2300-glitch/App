package com.rigstudio.data;

import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 10 handcrafted starter animation clips covering humanoid & general mob rigs.
 */
public final class BuiltInPresets {
    private BuiltInPresets() {
    }

    public static Map<String, AnimationClip> createAll() {
        Map<String, AnimationClip> map = new LinkedHashMap<>();
        register(map, idleBreathe());
        register(map, waveHello());
        register(map, heroicPose());
        register(map, victoryJump());
        register(map, backflip());
        register(map, swordSlash());
        register(map, zombieLunge());
        register(map, sitDown());
        register(map, danceGroove());
        register(map, spinningDodge());
        return map;
    }

    private static void register(Map<String, AnimationClip> map, AnimationClip clip) {
        clip.sortAndClampTracks();
        map.put(clip.name, clip);
    }

    private static AnimationClip idleBreathe() {
        AnimationClip c = new AnimationClip("idle_breathe", 40, true, false, 1.0F, BlendMode.OVERRIDE, "humanoid");
        c.setKeyframe("root", 0, BoneTransform.pos(0, 0, 0), EasingType.SMOOTHSTEP);
        c.setKeyframe("root", 20, BoneTransform.pos(0, 0.5F, 0), EasingType.SMOOTHSTEP);
        c.setKeyframe("root", 40, BoneTransform.pos(0, 0, 0), EasingType.SMOOTHSTEP);
        c.setKeyframe("head", 0, BoneTransform.rot(2, 0, 0), EasingType.SMOOTHSTEP);
        c.setKeyframe("head", 20, BoneTransform.rot(-3, 2, 1), EasingType.SMOOTHSTEP);
        c.setKeyframe("head", 40, BoneTransform.rot(2, 0, 0), EasingType.SMOOTHSTEP);
        c.setKeyframe("body", 0, BoneTransform.rot(0, 0, 0), EasingType.SMOOTHSTEP);
        c.setKeyframe("body", 20, new BoneTransform(-2, 0, 0, 0, 0, 0, 1.02F, 1.02F, 1.02F), EasingType.SMOOTHSTEP);
        c.setKeyframe("body", 40, BoneTransform.rot(0, 0, 0), EasingType.SMOOTHSTEP);
        c.setKeyframe("leftArm", 0, BoneTransform.rot(3, 0, -5), EasingType.SMOOTHSTEP);
        c.setKeyframe("leftArm", 20, BoneTransform.rot(-2, 0, -9), EasingType.SMOOTHSTEP);
        c.setKeyframe("leftArm", 40, BoneTransform.rot(3, 0, -5), EasingType.SMOOTHSTEP);
        c.setKeyframe("rightArm", 0, BoneTransform.rot(3, 0, 5), EasingType.SMOOTHSTEP);
        c.setKeyframe("rightArm", 20, BoneTransform.rot(-2, 0, 9), EasingType.SMOOTHSTEP);
        c.setKeyframe("rightArm", 40, BoneTransform.rot(3, 0, 5), EasingType.SMOOTHSTEP);
        c.setKeyframe("leftLeg", 0, BoneTransform.rot(0, -4, -2), EasingType.SMOOTHSTEP);
        c.setKeyframe("rightLeg", 0, BoneTransform.rot(0, 4, 2), EasingType.SMOOTHSTEP);
        return c;
    }

    private static AnimationClip waveHello() {
        AnimationClip c = new AnimationClip("wave_hello", 32, true, false, 1.0F, BlendMode.OVERRIDE, "humanoid");
        c.setKeyframe("head", 0, BoneTransform.rot(-5, -6, 6), EasingType.EASE_IN_OUT);
        c.setKeyframe("head", 16, BoneTransform.rot(-7, 4, -5), EasingType.EASE_IN_OUT);
        c.setKeyframe("head", 32, BoneTransform.rot(-5, -6, 6), EasingType.EASE_IN_OUT);
        c.setKeyframe("body", 0, BoneTransform.rot(0, 8, -4), EasingType.EASE_IN_OUT);
        c.setKeyframe("body", 16, BoneTransform.rot(0, -4, 3), EasingType.EASE_IN_OUT);
        c.setKeyframe("body", 32, BoneTransform.rot(0, 8, -4), EasingType.EASE_IN_OUT);
        c.setKeyframe("rightArm", 0, BoneTransform.rot(-150, 0, 12), EasingType.EASE_IN_OUT);
        c.setKeyframe("rightArm", 8, BoneTransform.rot(-152, 0, 48), EasingType.EASE_IN_OUT);
        c.setKeyframe("rightArm", 16, BoneTransform.rot(-150, 0, 8), EasingType.EASE_IN_OUT);
        c.setKeyframe("rightArm", 24, BoneTransform.rot(-152, 0, 48), EasingType.EASE_IN_OUT);
        c.setKeyframe("rightArm", 32, BoneTransform.rot(-150, 0, 12), EasingType.EASE_IN_OUT);
        c.setKeyframe("leftArm", 0, BoneTransform.rot(8, 0, -14), EasingType.EASE_IN_OUT);
        c.setKeyframe("leftArm", 16, BoneTransform.rot(12, 0, -20), EasingType.EASE_IN_OUT);
        c.setKeyframe("leftArm", 32, BoneTransform.rot(8, 0, -14), EasingType.EASE_IN_OUT);
        return c;
    }

    private static AnimationClip heroicPose() {
        AnimationClip c = new AnimationClip("heroic_pose", 36, false, true, 1.0F, BlendMode.OVERRIDE, "humanoid");
        c.setKeyframe("root", 0, BoneTransform.pos(0, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("root", 14, BoneTransform.rotPos(0, -18, 0, 0, 0.5F, 0), EasingType.EASE_IN_OUT);
        c.setKeyframe("head", 0, BoneTransform.rot(0, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("head", 16, BoneTransform.rot(-14, 16, 4), EasingType.EASE_OUT);
        c.setKeyframe("body", 0, BoneTransform.rot(0, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("body", 14, BoneTransform.rot(-10, -12, 0), EasingType.EASE_OUT);
        c.setKeyframe("leftArm", 0, BoneTransform.rot(0, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("leftArm", 14, BoneTransform.rot(25, 20, -42), EasingType.EASE_OUT);
        c.setKeyframe("rightArm", 0, BoneTransform.rot(0, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("rightArm", 14, BoneTransform.rot(25, -20, 42), EasingType.EASE_OUT);
        c.setKeyframe("leftLeg", 0, BoneTransform.rot(0, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("leftLeg", 14, BoneTransform.rot(-16, -12, -14), EasingType.EASE_OUT);
        c.setKeyframe("rightLeg", 0, BoneTransform.rot(0, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("rightLeg", 14, BoneTransform.rot(18, 12, 14), EasingType.EASE_OUT);
        return c;
    }

    private static AnimationClip victoryJump() {
        AnimationClip c = new AnimationClip("victory_jump", 28, false, false, 1.0F, BlendMode.OVERRIDE, "humanoid");
        c.setKeyframe("root", 0, BoneTransform.pos(0, 0, 0), EasingType.EASE_IN);
        c.setKeyframe("root", 5, BoneTransform.rotPos(10, 0, 0, 0, -4, 0), EasingType.EASE_OUT);
        c.setKeyframe("root", 14, BoneTransform.rotPos(-8, 0, 0, 0, 14, 0), EasingType.EASE_IN);
        c.setKeyframe("root", 22, BoneTransform.rotPos(8, 0, 0, 0, -3, 0), EasingType.EASE_OUT);
        c.setKeyframe("root", 28, BoneTransform.pos(0, 0, 0), EasingType.LINEAR);
        c.setKeyframe("leftArm", 0, BoneTransform.rot(0, 0, -8), EasingType.EASE_OUT);
        c.setKeyframe("leftArm", 5, BoneTransform.rot(45, 0, -20), EasingType.EASE_OUT);
        c.setKeyframe("leftArm", 14, BoneTransform.rot(-162, 0, -24), EasingType.EASE_IN_OUT);
        c.setKeyframe("leftArm", 28, BoneTransform.rot(0, 0, -8), EasingType.EASE_OUT);
        c.setKeyframe("rightArm", 0, BoneTransform.rot(0, 0, 8), EasingType.EASE_OUT);
        c.setKeyframe("rightArm", 5, BoneTransform.rot(45, 0, 20), EasingType.EASE_OUT);
        c.setKeyframe("rightArm", 14, BoneTransform.rot(-162, 0, 24), EasingType.EASE_IN_OUT);
        c.setKeyframe("rightArm", 28, BoneTransform.rot(0, 0, 8), EasingType.EASE_OUT);
        c.setKeyframe("leftLeg", 5, BoneTransform.rot(-35, 0, -6), EasingType.EASE_OUT);
        c.setKeyframe("leftLeg", 14, BoneTransform.rot(38, 0, -14), EasingType.EASE_IN);
        c.setKeyframe("leftLeg", 28, BoneTransform.rot(0, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("rightLeg", 5, BoneTransform.rot(-35, 0, 6), EasingType.EASE_OUT);
        c.setKeyframe("rightLeg", 14, BoneTransform.rot(-22, 0, 14), EasingType.EASE_IN);
        c.setKeyframe("rightLeg", 28, BoneTransform.rot(0, 0, 0), EasingType.EASE_OUT);
        return c;
    }

    private static AnimationClip backflip() {
        AnimationClip c = new AnimationClip("backflip", 26, false, false, 1.0F, BlendMode.OVERRIDE, "humanoid");
        c.setKeyframe("root", 0, BoneTransform.rotPos(0, 0, 0, 0, 0, 0), EasingType.EASE_IN);
        c.setKeyframe("root", 5, BoneTransform.rotPos(22, 0, 0, 0, -5, 0), EasingType.EASE_OUT);
        c.setKeyframe("root", 13, BoneTransform.rotPos(-180, 0, 0, 0, 18, 0), EasingType.LINEAR);
        c.setKeyframe("root", 21, BoneTransform.rotPos(-360, 0, 0, 0, -3, 0), EasingType.EASE_OUT);
        c.setKeyframe("root", 26, BoneTransform.rotPos(-360, 0, 0, 0, 0, 0), EasingType.LINEAR);
        c.setKeyframe("leftArm", 5, BoneTransform.rot(55, 0, -12), EasingType.EASE_OUT);
        c.setKeyframe("leftArm", 10, BoneTransform.rot(-135, 0, -18), EasingType.EASE_IN_OUT);
        c.setKeyframe("leftArm", 18, BoneTransform.rot(-30, 0, -35), EasingType.EASE_OUT);
        c.setKeyframe("leftArm", 26, BoneTransform.rot(0, 0, -6), EasingType.EASE_OUT);
        c.setKeyframe("rightArm", 5, BoneTransform.rot(55, 0, 12), EasingType.EASE_OUT);
        c.setKeyframe("rightArm", 10, BoneTransform.rot(-135, 0, 18), EasingType.EASE_IN_OUT);
        c.setKeyframe("rightArm", 18, BoneTransform.rot(-30, 0, 35), EasingType.EASE_OUT);
        c.setKeyframe("rightArm", 26, BoneTransform.rot(0, 0, 6), EasingType.EASE_OUT);
        c.setKeyframe("leftLeg", 5, BoneTransform.rot(-45, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("leftLeg", 13, BoneTransform.rot(-88, 0, -8), EasingType.EASE_IN_OUT);
        c.setKeyframe("leftLeg", 22, BoneTransform.rot(-28, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("leftLeg", 26, BoneTransform.rot(0, 0, 0), EasingType.LINEAR);
        c.setKeyframe("rightLeg", 5, BoneTransform.rot(-45, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("rightLeg", 13, BoneTransform.rot(-88, 0, 8), EasingType.EASE_IN_OUT);
        c.setKeyframe("rightLeg", 22, BoneTransform.rot(-28, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("rightLeg", 26, BoneTransform.rot(0, 0, 0), EasingType.LINEAR);
        return c;
    }

    private static AnimationClip swordSlash() {
        AnimationClip c = new AnimationClip("sword_slash", 22, false, false, 1.0F, BlendMode.OVERRIDE, "humanoid");
        c.setKeyframe("body", 0, BoneTransform.rot(0, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("body", 7, BoneTransform.rot(-8, -38, -6), EasingType.EASE_IN);
        c.setKeyframe("body", 10, BoneTransform.rot(16, 44, 10), EasingType.EASE_OUT);
        c.setKeyframe("body", 14, BoneTransform.rot(18, 52, 12), EasingType.EASE_IN_OUT);
        c.setKeyframe("body", 22, BoneTransform.rot(0, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("rightArm", 0, BoneTransform.rot(-20, 0, 10), EasingType.EASE_OUT);
        c.setKeyframe("rightArm", 7, BoneTransform.rot(-148, -28, 42), EasingType.EASE_IN);
        c.setKeyframe("rightArm", 10, BoneTransform.rot(-12, 48, -62), EasingType.EASE_OUT);
        c.setKeyframe("rightArm", 14, BoneTransform.rot(18, 55, -72), EasingType.EASE_IN_OUT);
        c.setKeyframe("rightArm", 22, BoneTransform.rot(0, 0, 6), EasingType.EASE_OUT);
        c.setKeyframe("leftArm", 7, BoneTransform.rot(-50, 25, -24), EasingType.EASE_IN);
        c.setKeyframe("leftArm", 10, BoneTransform.rot(42, -20, -45), EasingType.EASE_OUT);
        c.setKeyframe("leftArm", 22, BoneTransform.rot(0, 0, -6), EasingType.EASE_OUT);
        c.setKeyframe("leftLeg", 7, BoneTransform.rot(-18, 0, -8), EasingType.EASE_IN);
        c.setKeyframe("leftLeg", 10, BoneTransform.rot(-38, -10, -12), EasingType.EASE_OUT);
        c.setKeyframe("leftLeg", 22, BoneTransform.rot(0, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("rightLeg", 7, BoneTransform.rot(18, 0, 8), EasingType.EASE_IN);
        c.setKeyframe("rightLeg", 10, BoneTransform.rot(34, 10, 12), EasingType.EASE_OUT);
        c.setKeyframe("rightLeg", 22, BoneTransform.rot(0, 0, 0), EasingType.EASE_OUT);
        return c;
    }

    private static AnimationClip zombieLunge() {
        AnimationClip c = new AnimationClip("zombie_lunge", 30, true, false, 1.0F, BlendMode.OVERRIDE, "zombie");
        c.setKeyframe("root", 0, BoneTransform.rotPos(0, 0, -5, 0, 0, 0), EasingType.SMOOTHSTEP);
        c.setKeyframe("root", 15, BoneTransform.rotPos(8, 0, 6, 0, -1.5F, 0), EasingType.SMOOTHSTEP);
        c.setKeyframe("root", 30, BoneTransform.rotPos(0, 0, -5, 0, 0, 0), EasingType.SMOOTHSTEP);
        c.setKeyframe("body", 0, BoneTransform.rot(20, 0, 0), EasingType.SMOOTHSTEP);
        c.setKeyframe("body", 15, BoneTransform.rot(28, 6, 0), EasingType.SMOOTHSTEP);
        c.setKeyframe("body", 30, BoneTransform.rot(20, 0, 0), EasingType.SMOOTHSTEP);
        c.setKeyframe("head", 0, BoneTransform.rot(-14, 10, -18), EasingType.SMOOTHSTEP);
        c.setKeyframe("head", 15, BoneTransform.rot(-8, -12, 16), EasingType.SMOOTHSTEP);
        c.setKeyframe("head", 30, BoneTransform.rot(-14, 10, -18), EasingType.SMOOTHSTEP);
        c.setKeyframe("leftArm", 0, BoneTransform.rot(-96, 8, -10), EasingType.SMOOTHSTEP);
        c.setKeyframe("leftArm", 15, BoneTransform.rot(-76, -6, -18), EasingType.SMOOTHSTEP);
        c.setKeyframe("leftArm", 30, BoneTransform.rot(-96, 8, -10), EasingType.SMOOTHSTEP);
        c.setKeyframe("rightArm", 0, BoneTransform.rot(-78, -8, 14), EasingType.SMOOTHSTEP);
        c.setKeyframe("rightArm", 15, BoneTransform.rot(-102, 6, 8), EasingType.SMOOTHSTEP);
        c.setKeyframe("rightArm", 30, BoneTransform.rot(-78, -8, 14), EasingType.SMOOTHSTEP);
        c.setKeyframe("leftLeg", 0, BoneTransform.rot(-32, 0, -4), EasingType.SMOOTHSTEP);
        c.setKeyframe("leftLeg", 15, BoneTransform.rot(24, 0, -4), EasingType.SMOOTHSTEP);
        c.setKeyframe("leftLeg", 30, BoneTransform.rot(-32, 0, -4), EasingType.SMOOTHSTEP);
        c.setKeyframe("rightLeg", 0, BoneTransform.rot(24, 0, 4), EasingType.SMOOTHSTEP);
        c.setKeyframe("rightLeg", 15, BoneTransform.rot(-32, 0, 4), EasingType.SMOOTHSTEP);
        c.setKeyframe("rightLeg", 30, BoneTransform.rot(24, 0, 4), EasingType.SMOOTHSTEP);
        return c;
    }

    private static AnimationClip sitDown() {
        AnimationClip c = new AnimationClip("sit_down", 20, false, true, 1.0F, BlendMode.OVERRIDE, "humanoid");
        c.setKeyframe("root", 0, BoneTransform.pos(0, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("root", 14, BoneTransform.pos(0, -10, 0), EasingType.EASE_OUT);
        c.setKeyframe("body", 0, BoneTransform.rot(0, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("body", 14, BoneTransform.rot(6, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("leftArm", 0, BoneTransform.rot(0, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("leftArm", 14, BoneTransform.rot(-28, 14, -12), EasingType.EASE_OUT);
        c.setKeyframe("rightArm", 0, BoneTransform.rot(0, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("rightArm", 14, BoneTransform.rot(-28, -14, 12), EasingType.EASE_OUT);
        c.setKeyframe("leftLeg", 0, BoneTransform.rot(0, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("leftLeg", 14, BoneTransform.rot(-86, -12, -4), EasingType.EASE_OUT);
        c.setKeyframe("rightLeg", 0, BoneTransform.rot(0, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("rightLeg", 14, BoneTransform.rot(-86, 12, 4), EasingType.EASE_OUT);
        return c;
    }

    private static AnimationClip danceGroove() {
        AnimationClip c = new AnimationClip("dance_groove", 32, true, false, 1.0F, BlendMode.OVERRIDE, "humanoid");
        c.setKeyframe("root", 0, BoneTransform.pos(0, 0, 0), EasingType.EASE_IN_OUT);
        c.setKeyframe("root", 8, BoneTransform.rotPos(0, 12, 8, -2, -2, 0), EasingType.EASE_IN_OUT);
        c.setKeyframe("root", 16, BoneTransform.pos(0, 2, 0), EasingType.EASE_IN_OUT);
        c.setKeyframe("root", 24, BoneTransform.rotPos(0, -12, -8, 2, -2, 0), EasingType.EASE_IN_OUT);
        c.setKeyframe("root", 32, BoneTransform.pos(0, 0, 0), EasingType.EASE_IN_OUT);
        c.setKeyframe("head", 0, BoneTransform.rot(4, 0, -8), EasingType.EASE_IN_OUT);
        c.setKeyframe("head", 16, BoneTransform.rot(-8, 0, 10), EasingType.EASE_IN_OUT);
        c.setKeyframe("head", 32, BoneTransform.rot(4, 0, -8), EasingType.EASE_IN_OUT);
        c.setKeyframe("leftArm", 0, BoneTransform.rot(-120, 0, -30), EasingType.EASE_IN_OUT);
        c.setKeyframe("leftArm", 16, BoneTransform.rot(-35, 30, -70), EasingType.EASE_IN_OUT);
        c.setKeyframe("leftArm", 32, BoneTransform.rot(-120, 0, -30), EasingType.EASE_IN_OUT);
        c.setKeyframe("rightArm", 0, BoneTransform.rot(-35, -30, 70), EasingType.EASE_IN_OUT);
        c.setKeyframe("rightArm", 16, BoneTransform.rot(-120, 0, 30), EasingType.EASE_IN_OUT);
        c.setKeyframe("rightArm", 32, BoneTransform.rot(-35, -30, 70), EasingType.EASE_IN_OUT);
        c.setKeyframe("leftLeg", 0, BoneTransform.rot(-15, 0, -10), EasingType.EASE_IN_OUT);
        c.setKeyframe("leftLeg", 16, BoneTransform.rot(20, 0, -18), EasingType.EASE_IN_OUT);
        c.setKeyframe("leftLeg", 32, BoneTransform.rot(-15, 0, -10), EasingType.EASE_IN_OUT);
        c.setKeyframe("rightLeg", 0, BoneTransform.rot(20, 0, 18), EasingType.EASE_IN_OUT);
        c.setKeyframe("rightLeg", 16, BoneTransform.rot(-15, 0, 10), EasingType.EASE_IN_OUT);
        c.setKeyframe("rightLeg", 32, BoneTransform.rot(20, 0, 18), EasingType.EASE_IN_OUT);
        return c;
    }

    private static AnimationClip spinningDodge() {
        AnimationClip c = new AnimationClip("spinning_dodge", 20, false, false, 1.0F, BlendMode.OVERRIDE, "humanoid");
        c.setKeyframe("root", 0, BoneTransform.rotPos(0, 0, 0, 0, 0, 0), EasingType.EASE_OUT);
        c.setKeyframe("root", 6, BoneTransform.rotPos(18, 160, 12, 0, 4, 0), EasingType.LINEAR);
        c.setKeyframe("root", 14, BoneTransform.rotPos(10, 330, -8, 0, 2, 0), EasingType.EASE_OUT);
        c.setKeyframe("root", 20, BoneTransform.rotPos(0, 360, 0, 0, 0, 0), EasingType.LINEAR);
        c.setKeyframe("leftArm", 0, BoneTransform.rot(0, 0, -10), EasingType.EASE_OUT);
        c.setKeyframe("leftArm", 8, BoneTransform.rot(-20, 0, -82), EasingType.EASE_IN_OUT);
        c.setKeyframe("leftArm", 20, BoneTransform.rot(0, 0, -6), EasingType.EASE_OUT);
        c.setKeyframe("rightArm", 0, BoneTransform.rot(0, 0, 10), EasingType.EASE_OUT);
        c.setKeyframe("rightArm", 8, BoneTransform.rot(-20, 0, 82), EasingType.EASE_IN_OUT);
        c.setKeyframe("rightArm", 20, BoneTransform.rot(0, 0, 6), EasingType.EASE_OUT);
        return c;
    }
}
