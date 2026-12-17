package com.rigstudio.data;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.util.List;
import java.util.Map;

/**
 * Serializes and deserializes AnimationClip using a clean flat JSON format shared
 * between the Forge mod and the RigStudio companion web studio.
 */
public final class AnimationSerializer {
    public static final int MAX_SYNC_BYTES = 128 * 1024;
    private static final Gson PRETTY = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Gson COMPACT = new GsonBuilder().disableHtmlEscaping().create();

    private AnimationSerializer() {
    }

    public static String toJson(AnimationClip clip, boolean pretty) {
        JsonObject root = toJsonObject(clip);
        return pretty ? PRETTY.toJson(root) : COMPACT.toJson(root);
    }

    public static JsonObject toJsonObject(AnimationClip clip) {
        JsonObject root = new JsonObject();
        root.addProperty("version", AnimationClip.FORMAT_VERSION);
        root.addProperty("name", AnimationClip.sanitizeName(clip.name));
        root.addProperty("durationTicks", AnimationClip.clampDuration(clip.durationTicks));
        root.addProperty("loop", clip.loop);
        root.addProperty("holdEnd", clip.holdEnd);
        root.addProperty("speed", round3(AnimationClip.clampSpeed(clip.speed)));
        root.addProperty("blendMode", (clip.blendMode != null ? clip.blendMode : BlendMode.OVERRIDE).getId());
        root.addProperty("targetHint", clip.targetHint != null ? clip.targetHint : "humanoid");

        JsonObject tracksObj = new JsonObject();
        for (Map.Entry<String, List<Keyframe>> entry : clip.tracks.entrySet()) {
            if (entry.getValue() == null || entry.getValue().isEmpty()) {
                continue;
            }
            JsonArray arr = new JsonArray();
            for (Keyframe kf : entry.getValue()) {
                JsonObject ko = new JsonObject();
                ko.addProperty("tick", Math.max(0, Math.min(clip.durationTicks, kf.tick)));
                ko.addProperty("easing", (kf.easing != null ? kf.easing : EasingType.EASE_IN_OUT).getId());
                BoneTransform t = kf.transform != null ? kf.transform : BoneTransform.identity();
                ko.addProperty("rx", round3(t.rx));
                ko.addProperty("ry", round3(t.ry));
                ko.addProperty("rz", round3(t.rz));
                ko.addProperty("px", round3(t.px));
                ko.addProperty("py", round3(t.py));
                ko.addProperty("pz", round3(t.pz));
                ko.addProperty("sx", round3(t.sx));
                ko.addProperty("sy", round3(t.sy));
                ko.addProperty("sz", round3(t.sz));
                arr.add(ko);
            }
            tracksObj.add(entry.getKey(), arr);
        }
        root.add("tracks", tracksObj);
        return root;
    }

    public static AnimationClip fromJson(String json) {
        if (json == null || json.isBlank()) {
            throw new JsonParseException("Empty animation JSON");
        }
        JsonElement parsed = JsonParser.parseString(json);
        if (!parsed.isJsonObject()) {
            throw new JsonParseException("Animation JSON must be an object");
        }
        return fromJsonObject(parsed.getAsJsonObject());
    }

    public static AnimationClip fromJsonObject(JsonObject root) {
        String name = getString(root, "name", "untitled_clip");
        int duration = getInt(root, "durationTicks", getInt(root, "duration", 40));
        boolean loop = getBoolean(root, "loop", true);
        boolean holdEnd = getBoolean(root, "holdEnd", false);
        float speed = getFloat(root, "speed", 1.0F);
        BlendMode blendMode = BlendMode.fromString(getString(root, "blendMode", "override"));
        String targetHint = getString(root, "targetHint", "humanoid");

        AnimationClip clip = new AnimationClip(name, duration, loop, holdEnd, speed, blendMode, targetHint);

        if (root.has("tracks") && root.get("tracks").isJsonObject()) {
            JsonObject tracksObj = root.getAsJsonObject("tracks");
            int boneCount = 0;
            for (Map.Entry<String, JsonElement> entry : tracksObj.entrySet()) {
                if (++boneCount > 128) {
                    break;
                }
                String bone = entry.getKey() != null ? entry.getKey().trim() : "";
                if (bone.isEmpty() || bone.length() > 64 || !entry.getValue().isJsonArray()) {
                    continue;
                }
                JsonArray arr = entry.getValue().getAsJsonArray();
                int kfCount = 0;
                for (JsonElement el : arr) {
                    if (++kfCount > 256 || !el.isJsonObject()) {
                        continue;
                    }
                    JsonObject ko = el.getAsJsonObject();
                    int tick = getInt(ko, "tick", 0);
                    EasingType easing = EasingType.fromString(getString(ko, "easing", "ease_in_out"));
                    BoneTransform t = readTransform(ko);
                    clip.setKeyframe(bone, tick, t, easing);
                }
            }
        } else if (root.has("keyframes") && root.get("keyframes").isJsonArray()) {
            // Alternate friendly structure sometimes emitted by LLMs:
            // { keyframes: [ { tick: 0, easing: "...", bones: { rightArm: { rx: ... } } } ] }
            for (JsonElement el : root.getAsJsonArray("keyframes")) {
                if (!el.isJsonObject()) {
                    continue;
                }
                JsonObject ko = el.getAsJsonObject();
                int tick = getInt(ko, "tick", 0);
                EasingType easing = EasingType.fromString(getString(ko, "easing", "ease_in_out"));
                JsonObject bones = ko.has("bones") && ko.get("bones").isJsonObject()
                        ? ko.getAsJsonObject("bones") : null;
                if (bones == null) {
                    continue;
                }
                for (Map.Entry<String, JsonElement> be : bones.entrySet()) {
                    if (be.getValue().isJsonObject()) {
                        clip.setKeyframe(be.getKey().trim(), tick, readTransform(be.getValue().getAsJsonObject()), easing);
                    }
                }
            }
        }

        clip.sortAndClampTracks();
        return clip;
    }

    private static BoneTransform readTransform(JsonObject obj) {
        JsonObject src = obj.has("transform") && obj.get("transform").isJsonObject()
                ? obj.getAsJsonObject("transform") : obj;
        float rx = getFloat(src, "rx", 0.0F);
        float ry = getFloat(src, "ry", 0.0F);
        float rz = getFloat(src, "rz", 0.0F);
        float px = getFloat(src, "px", 0.0F);
        float py = getFloat(src, "py", 0.0F);
        float pz = getFloat(src, "pz", 0.0F);
        float sx = getFloat(src, "sx", 1.0F);
        float sy = getFloat(src, "sy", 1.0F);
        float sz = getFloat(src, "sz", 1.0F);

        if (src.has("rot") && src.get("rot").isJsonArray()) {
            JsonArray a = src.getAsJsonArray("rot");
            rx = getArrFloat(a, 0, rx);
            ry = getArrFloat(a, 1, ry);
            rz = getArrFloat(a, 2, rz);
        }
        if (src.has("pos") && src.get("pos").isJsonArray()) {
            JsonArray a = src.getAsJsonArray("pos");
            px = getArrFloat(a, 0, px);
            py = getArrFloat(a, 1, py);
            pz = getArrFloat(a, 2, pz);
        }
        if (src.has("scale") && src.get("scale").isJsonArray()) {
            JsonArray a = src.getAsJsonArray("scale");
            sx = getArrFloat(a, 0, sx);
            sy = getArrFloat(a, 1, sy);
            sz = getArrFloat(a, 2, sz);
        }
        return new BoneTransform(rx, ry, rz, px, py, pz, sx, sy, sz);
    }

    private static float getArrFloat(JsonArray a, int idx, float fallback) {
        if (idx >= a.size()) {
            return fallback;
        }
        JsonElement el = a.get(idx);
        if (el != null && el.isJsonPrimitive() && el.getAsJsonPrimitive().isNumber()) {
            return el.getAsFloat();
        }
        return fallback;
    }

    private static String getString(JsonObject obj, String key, String fallback) {
        if (obj.has(key) && obj.get(key).isJsonPrimitive()) {
            return obj.get(key).getAsString();
        }
        return fallback;
    }

    private static int getInt(JsonObject obj, String key, int fallback) {
        if (obj.has(key) && obj.get(key).isJsonPrimitive() && obj.get(key).getAsJsonPrimitive().isNumber()) {
            return obj.get(key).getAsInt();
        }
        return fallback;
    }

    private static float getFloat(JsonObject obj, String key, float fallback) {
        if (obj.has(key) && obj.get(key).isJsonPrimitive() && obj.get(key).getAsJsonPrimitive().isNumber()) {
            return obj.get(key).getAsFloat();
        }
        return fallback;
    }

    private static boolean getBoolean(JsonObject obj, String key, boolean fallback) {
        if (obj.has(key) && obj.get(key).isJsonPrimitive() && obj.get(key).getAsJsonPrimitive().isBoolean()) {
            return obj.get(key).getAsBoolean();
        }
        return fallback;
    }

    private static float round3(float v) {
        return Math.round(v * 1000.0F) / 1000.0F;
    }
}
