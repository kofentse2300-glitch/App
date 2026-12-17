package com.rigstudio.data;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;

public final class AnimationClip {
    public static final int FORMAT_VERSION = 1;
    public static final int MIN_DURATION = 4;
    public static final int MAX_DURATION = 600;

    public int version = FORMAT_VERSION;
    public String name;
    public int durationTicks;
    public boolean loop;
    public boolean holdEnd;
    public float speed;
    public BlendMode blendMode;
    public String targetHint;
    public final Map<String, List<Keyframe>> tracks = new LinkedHashMap<>();

    public AnimationClip(String name, int durationTicks, boolean loop, boolean holdEnd, float speed, BlendMode blendMode, String targetHint) {
        this.name = sanitizeName(name);
        this.durationTicks = clampDuration(durationTicks);
        this.loop = loop;
        this.holdEnd = holdEnd;
        this.speed = clampSpeed(speed);
        this.blendMode = blendMode != null ? blendMode : BlendMode.OVERRIDE;
        this.targetHint = targetHint != null ? targetHint.trim() : "humanoid";
    }

    public static String sanitizeName(String raw) {
        if (raw == null || raw.isBlank()) {
            return "untitled_clip";
        }
        String cleaned = raw.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[^a-z0-9_\\-]+", "_")
                .replaceAll("_+", "_")
                .replaceAll("^_|_$", "");
        if (cleaned.isEmpty()) {
            return "untitled_clip";
        }
        return cleaned.length() > 48 ? cleaned.substring(0, 48) : cleaned;
    }

    public static int clampDuration(int ticks) {
        return Math.max(MIN_DURATION, Math.min(MAX_DURATION, ticks));
    }

    public static float clampSpeed(float speed) {
        if (!Float.isFinite(speed)) {
            return 1.0F;
        }
        return Math.max(0.1F, Math.min(5.0F, speed));
    }

    public AnimationClip copy() {
        AnimationClip out = new AnimationClip(name, durationTicks, loop, holdEnd, speed, blendMode, targetHint);
        for (Map.Entry<String, List<Keyframe>> entry : tracks.entrySet()) {
            List<Keyframe> list = new ArrayList<>(entry.getValue().size());
            for (Keyframe kf : entry.getValue()) {
                list.add(kf.copy());
            }
            out.tracks.put(entry.getKey(), list);
        }
        return out;
    }

    public void setKeyframe(String bone, int tick, BoneTransform transform, EasingType easing) {
        if (bone == null || bone.isBlank()) {
            return;
        }
        int clampedTick = Math.max(0, Math.min(durationTicks, tick));
        List<Keyframe> list = tracks.computeIfAbsent(bone, k -> new ArrayList<>());
        for (Keyframe kf : list) {
            if (kf.tick == clampedTick) {
                kf.transform = transform.copy();
                if (easing != null) {
                    kf.easing = easing;
                }
                return;
            }
        }
        list.add(new Keyframe(clampedTick, easing != null ? easing : EasingType.EASE_IN_OUT, transform));
        list.sort(Comparator.comparingInt(k -> k.tick));
    }

    public boolean removeKeyframe(String bone, int tick) {
        List<Keyframe> list = tracks.get(bone);
        if (list == null) {
            return false;
        }
        boolean removed = list.removeIf(kf -> kf.tick == tick);
        if (list.isEmpty()) {
            tracks.remove(bone);
        }
        return removed;
    }

    public boolean moveKeyframe(String bone, int fromTick, int toTick) {
        if (fromTick == toTick) {
            return false;
        }
        List<Keyframe> list = tracks.get(bone);
        if (list == null) {
            return false;
        }
        Keyframe target = null;
        for (Keyframe kf : list) {
            if (kf.tick == fromTick) {
                target = kf;
                break;
            }
        }
        if (target == null) {
            return false;
        }
        int clamped = Math.max(0, Math.min(durationTicks, toTick));
        list.removeIf(kf -> kf.tick == clamped && kf.tick != fromTick);
        target.tick = clamped;
        list.sort(Comparator.comparingInt(k -> k.tick));
        return true;
    }

    public Keyframe getKeyframeAt(String bone, int tick) {
        List<Keyframe> list = tracks.get(bone);
        if (list == null) {
            return null;
        }
        for (Keyframe kf : list) {
            if (kf.tick == tick) {
                return kf;
            }
        }
        return null;
    }

    public boolean hasKeyframeAt(String bone, int tick) {
        return getKeyframeAt(bone, tick) != null;
    }

    public TreeSet<Integer> getAllKeyframeTicks() {
        TreeSet<Integer> ticks = new TreeSet<>();
        for (List<Keyframe> list : tracks.values()) {
            for (Keyframe kf : list) {
                ticks.add(kf.tick);
            }
        }
        return ticks;
    }

    public int totalKeyframeCount() {
        int count = 0;
        for (List<Keyframe> list : tracks.values()) {
            count += list.size();
        }
        return count;
    }

    public void sortAndClampTracks() {
        List<String> empty = new ArrayList<>();
        for (Map.Entry<String, List<Keyframe>> entry : tracks.entrySet()) {
            List<Keyframe> list = entry.getValue();
            if (list == null || list.isEmpty()) {
                empty.add(entry.getKey());
                continue;
            }
            Map<Integer, Keyframe> dedup = new LinkedHashMap<>();
            list.sort(Comparator.comparingInt(k -> k.tick));
            for (Keyframe kf : list) {
                if (kf == null) {
                    continue;
                }
                kf.tick = Math.max(0, Math.min(durationTicks, kf.tick));
                if (kf.easing == null) {
                    kf.easing = EasingType.EASE_IN_OUT;
                }
                if (kf.transform == null) {
                    kf.transform = BoneTransform.identity();
                } else {
                    kf.transform.clampInPlace();
                }
                dedup.put(kf.tick, kf);
            }
            list.clear();
            list.addAll(dedup.values());
            list.sort(Comparator.comparingInt(k -> k.tick));
            if (list.isEmpty()) {
                empty.add(entry.getKey());
            }
        }
        for (String key : empty) {
            tracks.remove(key);
        }
    }

    public Map<String, BoneTransform> evaluate(float rawTick) {
        Map<String, BoneTransform> pose = new LinkedHashMap<>();
        if (tracks.isEmpty()) {
            return pose;
        }
        float t = normalizeTick(rawTick);
        for (Map.Entry<String, List<Keyframe>> entry : tracks.entrySet()) {
            BoneTransform evaluated = evaluateTrack(entry.getValue(), t);
            if (evaluated != null) {
                pose.put(entry.getKey(), evaluated);
            }
        }
        return pose;
    }

    public BoneTransform evaluateBone(String bone, float rawTick) {
        List<Keyframe> list = tracks.get(bone);
        if (list == null || list.isEmpty()) {
            return BoneTransform.identity();
        }
        BoneTransform result = evaluateTrack(list, normalizeTick(rawTick));
        return result != null ? result : BoneTransform.identity();
    }

    private float normalizeTick(float rawTick) {
        if (!Float.isFinite(rawTick)) {
            return 0.0F;
        }
        if (loop && durationTicks > 0) {
            float mod = rawTick % durationTicks;
            return mod < 0.0F ? mod + durationTicks : mod;
        }
        return Math.max(0.0F, Math.min((float) durationTicks, rawTick));
    }

    private BoneTransform evaluateTrack(List<Keyframe> list, float t) {
        if (list == null || list.isEmpty()) {
            return null;
        }
        if (list.size() == 1) {
            return list.get(0).transform.copy();
        }
        Keyframe first = list.get(0);
        Keyframe last = list.get(list.size() - 1);

        if (t <= first.tick) {
            if (loop && first.tick > 0 && last.tick < durationTicks) {
                float span = (durationTicks - last.tick) + first.tick;
                if (span > 0.0F) {
                    float alpha = ((durationTicks - last.tick) + t) / span;
                    return BoneTransform.lerp(last.transform, first.transform, last.easing.apply(alpha));
                }
            }
            return first.transform.copy();
        }

        if (t >= last.tick) {
            if (loop && last.tick < durationTicks) {
                float span = (durationTicks - last.tick) + first.tick;
                if (span > 0.0F) {
                    float alpha = (t - last.tick) / span;
                    return BoneTransform.lerp(last.transform, first.transform, last.easing.apply(alpha));
                }
            }
            return last.transform.copy();
        }

        for (int i = 0; i < list.size() - 1; i++) {
            Keyframe a = list.get(i);
            Keyframe b = list.get(i + 1);
            if (t >= a.tick && t <= b.tick) {
                int span = b.tick - a.tick;
                if (span <= 0) {
                    return b.transform.copy();
                }
                float alpha = (t - a.tick) / (float) span;
                return BoneTransform.lerp(a.transform, b.transform, a.easing.apply(alpha));
            }
        }
        return last.transform.copy();
    }
}
