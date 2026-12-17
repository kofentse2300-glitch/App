package com.rigstudio;

import com.rigstudio.ai.GeminiResponseParser;
import com.rigstudio.data.AnimationClip;
import com.rigstudio.data.AnimationSerializer;
import com.rigstudio.data.BlendMode;
import com.rigstudio.data.BoneMirror;
import com.rigstudio.data.BoneTransform;
import com.rigstudio.data.BuiltInPresets;
import com.rigstudio.data.EasingType;
import com.rigstudio.data.RigState;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

public class RigStudioCoreTest {

    @Test
    void easingBoundariesAndMonotonicity() {
        for (EasingType type : EasingType.values()) {
            assertEquals(0.0F, type.apply(0.0F), 1e-4F, type.name() + " at 0");
            assertEquals(1.0F, type.apply(1.0F), 1e-4F, type.name() + " at 1");
            assertEquals(0.0F, type.apply(-2.0F), 1e-4F, type.name() + " clamps low");
            assertEquals(1.0F, type.apply(5.0F), 1e-4F, type.name() + " clamps high");
        }
        assertEquals(0.0F, EasingType.STEP.apply(0.99F), 1e-4F);
        assertTrue(EasingType.EASE_IN.apply(0.5F) < 0.5F);
        assertTrue(EasingType.EASE_OUT.apply(0.5F) > 0.5F);
        assertEquals(0.5F, EasingType.EASE_IN_OUT.apply(0.5F), 1e-4F);
    }

    @Test
    void clipInterpolationAndLoopWrap() {
        AnimationClip clip = new AnimationClip("test_wave", 20, true, false, 1.0F, BlendMode.OVERRIDE, "humanoid");
        clip.setKeyframe("rightArm", 0, BoneTransform.rot(0, 0, 0), EasingType.LINEAR);
        clip.setKeyframe("rightArm", 10, BoneTransform.rot(-100, 20, 40), EasingType.LINEAR);
        clip.setKeyframe("rightArm", 20, BoneTransform.rot(0, 0, 0), EasingType.LINEAR);

        BoneTransform mid = clip.evaluateBone("rightArm", 5.0F);
        assertEquals(-50.0F, mid.rx, 1e-3F);
        assertEquals(10.0F, mid.ry, 1e-3F);
        assertEquals(20.0F, mid.rz, 1e-3F);

        BoneTransform wrapped = clip.evaluateBone("rightArm", 25.0F);
        assertEquals(-50.0F, wrapped.rx, 1e-3F);

        assertTrue(clip.moveKeyframe("rightArm", 10, 8));
        assertNotNull(clip.getKeyframeAt("rightArm", 8));
        assertNull(clip.getKeyframeAt("rightArm", 10));
    }

    @Test
    void serializerRoundTripPreservesTracksAndClampsOutliers() {
        AnimationClip clip = new AnimationClip("My Heroic Clip!!", 48, false, true, 1.5F, BlendMode.ADDITIVE, "player");
        clip.setKeyframe("root", 0, BoneTransform.pos(0, 0, 0), EasingType.SMOOTHSTEP);
        clip.setKeyframe("root", 24, BoneTransform.rotPos(-180, 90, 0, 0, 12, 0), EasingType.BOUNCE);
        clip.setKeyframe("leftArm", 12, new BoneTransform(-120, 0, -45, 0, 0, 0, 1.2F, 1.0F, 1.0F), EasingType.EASE_OUT);

        String json = AnimationSerializer.toJson(clip, true);
        AnimationClip decoded = AnimationSerializer.fromJson(json);

        assertEquals("my_heroic_clip", decoded.name);
        assertEquals(48, decoded.durationTicks);
        assertFalse(decoded.loop);
        assertTrue(decoded.holdEnd);
        assertEquals(1.5F, decoded.speed, 1e-3F);
        assertEquals(BlendMode.ADDITIVE, decoded.blendMode);
        assertEquals(3, decoded.totalKeyframeCount());
        assertEquals(EasingType.BOUNCE, decoded.getKeyframeAt("root", 24).easing);
        assertEquals(1.2F, decoded.getKeyframeAt("leftArm", 12).transform.sx, 1e-3F);

        // Alternate keyframes-array format
        String alt = "{\"name\":\"alt\",\"duration\":20,\"keyframes\":[{\"tick\":10,\"bones\":{\"head\":{\"rx\":35}}}]}";
        AnimationClip altClip = AnimationSerializer.fromJson(alt);
        assertEquals(35.0F, altClip.evaluateBone("head", 10).rx, 1e-3F);
    }

    @Test
    void boneMirrorAndNormalization() {
        assertEquals("rightArm", BoneMirror.mirrorBoneName("leftArm"));
        assertEquals("left_hind_leg", BoneMirror.mirrorBoneName("right_hind_leg"));
        assertEquals("head", BoneMirror.mirrorBoneName("head"));
        assertEquals(BoneMirror.normalizeKey("right_arm"), BoneMirror.normalizeKey("rightArm"));

        BoneTransform mirrored = BoneMirror.mirrorTransform(new BoneTransform(30, 20, -45, 4, 2, -1, 1, 1, 1));
        assertEquals(30, mirrored.rx, 1e-3F);
        assertEquals(-20, mirrored.ry, 1e-3F);
        assertEquals(45, mirrored.rz, 1e-3F);
        assertEquals(-4, mirrored.px, 1e-3F);
    }

    @Test
    void builtInPresetsAreValid() {
        Map<String, AnimationClip> presets = BuiltInPresets.createAll();
        assertEquals(10, presets.size());
        for (AnimationClip c : presets.values()) {
            assertTrue(c.durationTicks >= AnimationClip.MIN_DURATION);
            assertTrue(c.totalKeyframeCount() > 0, "Empty preset: " + c.name);
            Map<String, BoneTransform> sample = c.evaluate(c.durationTicks * 0.5F);
            for (BoneTransform bt : sample.values()) {
                assertTrue(Float.isFinite(bt.rx) && Float.isFinite(bt.ry) && Float.isFinite(bt.rz));
                assertTrue(bt.sx >= BoneTransform.MIN_SCALE && bt.sx <= BoneTransform.MAX_SCALE);
            }
        }
    }

    @Test
    void geminiResponseParserHandlesFencesAndRemapsBones() {
        String inner = "{\"version\":1,\"name\":\"Happy Wave\",\"durationTicks\":30,\"loop\":true,\"tracks\":{"
                + "\"right_arm\":[{\"tick\":0,\"easing\":\"ease_in_out\",\"rx\":-150,\"rz\":20},"
                + "{\"tick\":15,\"easing\":\"ease_in_out\",\"rx\":-150,\"rz\":55}]}}";
        String escaped = inner.replace("\\", "\\\\").replace("\"", "\\\"");
        String envelope = "{\"candidates\":[{\"content\":{\"parts\":[{\"text\":\"```json\\n" + escaped + "\\n```\"}]}}]}";

        AnimationClip clip = GeminiResponseParser.parseClipFromResponse(
                envelope, List.of("root", "head", "rightArm", "leftArm"));
        assertEquals("happy_wave", clip.name);
        assertTrue(clip.tracks.containsKey("rightArm"), "Expected right_arm remapped to rightArm");
        assertEquals(2, clip.totalKeyframeCount());

        String reqBody = GeminiResponseParser.buildGenerateRequestBody(
                "wave happily", "Player", List.of("root", "rightArm"), 40, true, null);
        assertTrue(reqBody.contains("rightArm"));
        assertTrue(reqBody.contains("responseMimeType"));
        assertTrue(GeminiResponseParser.formatHttpError(403, "{}").contains("403"));
    }

    @Test
    void rigStateNbtRoundTrip() {
        RigState state = new RigState();
        state.rigged = true;
        state.frozen = true;
        state.activeClip = "backflip";
        state.playing = true;
        state.loop = false;
        state.speed = 2.0F;
        state.blendMode = BlendMode.ADDITIVE;
        state.setStateClip("walk", "dance_groove");

        RigState decoded = RigState.fromTag(state.toTag());
        assertTrue(decoded.rigged);
        assertTrue(decoded.frozen);
        assertEquals("backflip", decoded.activeClip);
        assertTrue(decoded.playing);
        assertFalse(decoded.loop);
        assertEquals(2.0F, decoded.speed, 1e-3F);
        assertEquals(BlendMode.ADDITIVE, decoded.blendMode);
        assertEquals("dance_groove", decoded.getStateClip("walk"));
    }
}
