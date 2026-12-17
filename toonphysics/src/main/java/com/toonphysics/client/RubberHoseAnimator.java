package com.toonphysics.client;

import com.toonphysics.core.AnimationClip;
import com.toonphysics.core.AnimationProfile;
import com.toonphysics.core.CartoonMath;
import com.toonphysics.core.EntityCartoonState;
import com.toonphysics.core.PartTransform;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

import java.util.HashMap;
import java.util.Map;

/**
 * Applies classic 1930s rubber-hose & locomotive procedural animation, custom keyframe clips,
 * and MobRigConfig body-part rearrangements directly onto discovered ModelParts.
 */
public final class RubberHoseAnimator {
    private static final float DEG2RAD = (float) (Math.PI / 180.0);

    private static final Map<String, String> OUTER_LAYERS = Map.of(
            "hat", "head",
            "jacket", "body",
            "right_sleeve", "right_arm",
            "left_sleeve", "left_arm",
            "right_pants", "right_leg",
            "left_pants", "left_leg"
    );

    private RubberHoseAnimator() {}

    public static void apply(LivingEntity entity, EntityCartoonState st, AnimationProfile prof,
                             Map<String, PartTransform> overrides, Map<String, ModelPart> parts,
                             float partialTicks) {
        if (parts.isEmpty()) return;
        float rawTicks = entity.tickCount + partialTicks;
        float t = CartoonMath.applyStepMode(rawTicks, prof.stepMode);
        float sec = t / 20.0F;

        double hSpeed = Math.hypot(entity.getDeltaMovement().x, entity.getDeltaMovement().z);
        float walkAmt = entity.walkAnimation.speed(partialTicks);
        float walkPos = CartoonMath.applyStepMode(entity.walkAnimation.position(partialTicks) * 4.0F, prof.stepMode) * 0.25F;
        boolean sprinting = entity.isSprinting() || (st != null && st.wheelAlpha > 0.35F);
        boolean airborne = !entity.onGround() && !entity.isInWater();
        boolean suspended = st != null && st.isSuspended();
        String animState = suspended ? "air" : (sprinting ? "run" : (airborne ? "air" : (walkAmt > 0.08F ? "walk" : "idle")));

        // 1. Procedural rubber-hose & locomotive animation
        ModelPart head = parts.get("head");
        ModelPart body = parts.get("body");
        ModelPart rArm = parts.get("right_arm");
        ModelPart lArm = parts.get("left_arm");
        ModelPart rLeg = parts.get("right_leg");
        ModelPart lLeg = parts.get("left_leg");

        // 1930s double-bounce idle (120 BPM)
        if (prof.idleBounceAmp > 0.01F && !suspended) {
            float beat = (float) Math.sin(sec * Math.PI * 2.0 * prof.idleBounceFreq);
            float doubleBeat = (float) Math.abs(Math.sin(sec * Math.PI * 2.0 * prof.idleBounceFreq));
            float idleWeight = CartoonMath.clamp(1.0F - walkAmt * 2.0F, 0.15F, 1.0F);
            float bob = doubleBeat * 1.15F * prof.idleBounceAmp * idleWeight;
            if (body != null) {
                body.y += bob;
                body.zRot += beat * 0.075F * prof.idleBounceAmp * idleWeight;
            }
            if (head != null) {
                head.y += bob * 1.15F;
                head.zRot -= beat * 0.11F * prof.headBobble * idleWeight;
            }
            float sway = (float) Math.sin(sec * Math.PI * 2.0 * prof.idleBounceFreq - 0.55F)
                    * 0.22F * prof.noodleFactor * idleWeight;
            if (rArm != null) {
                rArm.y += bob;
                rArm.zRot += 0.18F * prof.noodleFactor + sway;
                rArm.xRot += (float) Math.cos(sec * Math.PI * 2.0 * prof.idleBounceFreq) * 0.16F * prof.noodleFactor * idleWeight;
            }
            if (lArm != null) {
                lArm.y += bob;
                lArm.zRot -= 0.18F * prof.noodleFactor - sway;
                lArm.xRot -= (float) Math.cos(sec * Math.PI * 2.0 * prof.idleBounceFreq) * 0.16F * prof.noodleFactor * idleWeight;
            }
        }

        // Exaggerated locomotive walk/sprint stride
        if (walkAmt > 0.05F && prof.locomotiveLean > 0.01F) {
            float stride = CartoonMath.clamp(walkAmt, 0.0F, 1.0F);
            float swing = (float) Math.sin(walkPos * 0.72F);
            float piston = (float) Math.cos(walkPos * 0.72F);
            float bounce = (float) Math.abs(swing) * 1.45F * stride * prof.locomotiveLean;
            float fwdLean = (sprinting ? 0.36F : 0.12F) * stride * prof.locomotiveLean;

            if (body != null) {
                body.xRot += fwdLean;
                body.y -= bounce;
                body.yRot += swing * 0.18F * stride * prof.overshoot;
                body.zRot += piston * 0.08F * stride * prof.locomotiveLean;
            }
            if (head != null) {
                head.y -= bounce * 1.2F;
                head.xRot -= fwdLean * 0.45F;
                head.zRot -= piston * 0.14F * stride * prof.headBobble;
            }
            // Sweeping circular locomotive arm pump (overshoot + rubber-hose stretch)
            float armArc = (sprinting ? 0.95F : 0.52F) * stride * prof.overshoot;
            if (rArm != null) {
                rArm.xRot += swing * armArc - fwdLean * 0.6F;
                rArm.zRot += (0.28F + 0.24F * Math.max(0.0F, piston)) * prof.noodleFactor * stride;
                rArm.yScale *= 1.0F + 0.18F * Math.abs(swing) * prof.noodleFactor * stride;
            }
            if (lArm != null) {
                lArm.xRot -= swing * armArc + fwdLean * 0.6F;
                lArm.zRot -= (0.28F + 0.24F * Math.max(0.0F, -piston)) * prof.noodleFactor * stride;
                lArm.yScale *= 1.0F + 0.18F * Math.abs(swing) * prof.noodleFactor * stride;
            }
            if (rLeg != null && lLeg != null && (!prof.wheelLegsEnabled || (st != null && st.wheelAlpha < 0.55F))) {
                rLeg.xRot += -swing * 0.45F * stride * prof.overshoot;
                lLeg.xRot += swing * 0.45F * stride * prof.overshoot;
                rLeg.y -= Math.max(0.0F, piston) * 1.2F * stride * prof.locomotiveLean;
                lLeg.y -= Math.max(0.0F, -piston) * 1.2F * stride * prof.locomotiveLean;
            }
        }

        // Coyote-time midair frantic windmill scramble!
        if (suspended) {
            float spin = t * 1.35F;
            if (rArm != null) { rArm.xRot = spin; rArm.zRot = 0.85F; }
            if (lArm != null) { lArm.xRot = -spin; lArm.zRot = -0.85F; }
            if (head != null) {
                head.xRot = st.coyoteGulpTicks > 0 ? 0.85F : 0.35F * (float) Math.sin(t * 0.55F);
                head.zRot = (float) Math.sin(t * 1.1F) * 0.25F;
            }
            if (body != null) {
                body.y -= (float) Math.sin(t * 0.9F) * 0.9F;
            }
        }

        // Mallet overhead wind-up & snap slam pose
        if (st != null && st.malletSlamTicks > 0) {
            float u = 1.0F - (st.malletSlamTicks / 14.0F);
            float armPitch;
            float torsoPitch;
            if (u < 0.55F) {
                float w = CartoonMath.ease(u / 0.55F, CartoonMath.Easing.EASE_IN_OUT);
                armPitch = CartoonMath.lerp(-0.3F, -2.95F, w);
                torsoPitch = CartoonMath.lerp(0.0F, -0.38F, w);
            } else {
                float s = CartoonMath.ease((u - 0.55F) / 0.45F, CartoonMath.Easing.OVERSHOOT);
                armPitch = CartoonMath.lerp(-2.95F, 0.95F, s);
                torsoPitch = CartoonMath.lerp(-0.38F, 0.48F, s);
            }
            if (rArm != null) { rArm.xRot = armPitch; rArm.zRot = -0.18F; }
            if (lArm != null) { lArm.xRot = armPitch * 0.88F; lArm.zRot = 0.28F; }
            if (body != null) { body.xRot += torsoPitch; }
        }

        // Rug-pull grab & heave pose
        if (st != null && st.rugPullTicks > 0) {
            float u = 1.0F - (st.rugPullTicks / 12.0F);
            float heave = u < 0.4F ? (u / 0.4F) : (1.0F - (u - 0.4F) / 0.6F) * 1.4F;
            if (body != null) { body.xRot += u < 0.4F ? 0.55F * heave : -0.42F * heave; }
            if (rArm != null) { rArm.xRot = u < 0.4F ? 0.9F : -1.55F; }
            if (lArm != null) { lArm.xRot = u < 0.4F ? 0.9F : -1.55F; }
        }

        // Dramatic Roadrunner skid-stop backward brace!
        if (st != null && st.skidTicks > 0) {
            float su = st.skidTicks / 8.0F;
            if (body != null) body.xRot -= 0.58F * su;
            if (rArm != null) { rArm.xRot = -0.85F * su; rArm.zRot = 0.72F * su; }
            if (lArm != null) { lArm.xRot = -0.85F * su; lArm.zRot = -0.72F * su; }
        }
        // Horizontal home-run mallet whack twist!
        if (st != null && st.malletWhackTicks > 0) {
            float wu = 1.0F - (st.malletWhackTicks / 8.0F);
            float twist = wu < 0.35F ? CartoonMath.lerp(-1.1F, 1.35F, wu / 0.35F)
                    : CartoonMath.lerp(1.35F, 0.0F, (wu - 0.35F) / 0.65F);
            if (body != null) body.yRot += twist * 0.72F;
            if (rArm != null) { rArm.xRot = -1.45F; rArm.yRot = twist; rArm.zRot = 0.35F; }
            if (lArm != null) { lArm.xRot = -1.15F; lArm.yRot = twist * 0.7F; }
        }
        // Comedic spread-eagle pose while stuck flat against a wall!
        if (st != null && st.wallSplatTicks > 0) {
            if (rArm != null) { rArm.xRot = -2.2F; rArm.zRot = 1.15F; }
            if (lArm != null) { lArm.xRot = -2.2F; lArm.zRot = -1.15F; }
            if (rLeg != null) { rLeg.xRot = 0.0F; rLeg.zRot = 0.55F; }
            if (lLeg != null) { lLeg.xRot = 0.0F; lLeg.zRot = -0.55F; }
        }

        // 2. Custom user-authored keyframe clips
        for (AnimationClip clip : prof.clips) {
            if (!clip.matchesState(animState)) continue;
            ModelPart target = parts.get(clip.partName);
            if (target == null) continue;
            float[] s = clip.sample(t);
            target.xRot += s[0] * DEG2RAD;
            target.yRot += s[1] * DEG2RAD;
            target.zRot += s[2] * DEG2RAD;
            target.y += s[3];
            target.yScale *= s[4];
        }

        // 3. Body-part rearrangement overrides (swap anchor positions first, then offsets/rot/scale)
        if (!overrides.isEmpty()) {
            Map<String, float[]> origPos = new HashMap<>();
            for (Map.Entry<String, ModelPart> e : parts.entrySet()) {
                origPos.put(e.getKey(), new float[]{e.getValue().x, e.getValue().y, e.getValue().z});
            }
            for (Map.Entry<String, PartTransform> e : overrides.entrySet()) {
                ModelPart mp = parts.get(e.getKey());
                PartTransform pt = e.getValue();
                if (mp == null || pt == null) continue;
                if (pt.swapTarget != null && !pt.swapTarget.isEmpty() && origPos.containsKey(pt.swapTarget)) {
                    float[] anchor = origPos.get(pt.swapTarget);
                    mp.x = anchor[0];
                    mp.y = anchor[1];
                    mp.z = anchor[2];
                }
                mp.x += pt.offX;
                mp.y += pt.offY;
                mp.z += pt.offZ;
                mp.xRot += pt.rotX * DEG2RAD;
                mp.yRot += pt.rotY * DEG2RAD;
                mp.zRot += pt.rotZ * DEG2RAD;
                mp.xScale *= pt.scaleX;
                mp.yScale *= pt.scaleY;
                mp.zScale *= pt.scaleZ;
                mp.visible = pt.visible;
                if (pt.wobble) {
                    float w = (float) Math.sin(sec * 9.5 + e.getKey().hashCode());
                    mp.zRot += w * 0.28F;
                    mp.xRot += (float) Math.cos(sec * 7.2 + e.getKey().hashCode()) * 0.16F;
                }
            }
        }

        // 4. Mirror base humanoid layer transforms onto outer skin layers unless explicitly overridden
        for (Map.Entry<String, String> pair : OUTER_LAYERS.entrySet()) {
            if (overrides.containsKey(pair.getKey())) continue;
            ModelPart outer = parts.get(pair.getKey());
            ModelPart inner = parts.get(pair.getValue());
            if (outer != null && inner != null) {
                outer.x = inner.x; outer.y = inner.y; outer.z = inner.z;
                outer.xRot = inner.xRot; outer.yRot = inner.yRot; outer.zRot = inner.zRot;
                outer.xScale = inner.xScale; outer.yScale = inner.yScale; outer.zScale = inner.zScale;
                outer.visible = inner.visible;
            }
        }

        // 5. Hide solid legs when spinning wheel-of-feet blur takes over (players & humanoids)
        if (prof.wheelLegsEnabled && entity instanceof Player && st != null && st.wheelAlpha > 0.35F && !st.isPancaked()) {
            hideIfPresent(parts, "left_leg");
            hideIfPresent(parts, "right_leg");
            hideIfPresent(parts, "left_pants");
            hideIfPresent(parts, "right_pants");
        }
    }

    private static void hideIfPresent(Map<String, ModelPart> parts, String key) {
        ModelPart mp = parts.get(key);
        if (mp != null) mp.visible = false;
    }
}
