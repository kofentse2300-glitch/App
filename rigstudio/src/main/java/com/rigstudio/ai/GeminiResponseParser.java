package com.rigstudio.ai;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.rigstudio.data.AnimationClip;
import com.rigstudio.data.AnimationSerializer;
import com.rigstudio.data.BoneMirror;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Pure-Java request builder and response parser for Gemini animation generation.
 * Unit-tested independently of Minecraft or HTTP networking.
 */
public final class GeminiResponseParser {
    private static final Gson GSON = new GsonBuilder().disableHtmlEscaping().create();

    private GeminiResponseParser() {
    }

    public static String buildGenerateRequestBody(
            String userPrompt,
            String entityLabel,
            Collection<String> availableBones,
            int preferredDurationTicks,
            boolean preferredLoop,
            AnimationClip existingClipToRefine
    ) {
        StringBuilder sys = new StringBuilder();
        sys.append("You are an expert Minecraft 3D keyframe animator for the RigStudio Forge 1.20.1 mod. ");
        sys.append("Return ONLY valid JSON matching the exact schema below, with no markdown fences and no commentary.\n");
        sys.append("Coordinate rules:\n");
        sys.append("- Minecraft runs at 20 ticks per second. Duration must be 4..600 ticks.\n");
        sys.append("- Rotations rx, ry, rz are in DEGREES. Positive rx tilts forward/down for head, arms swing forward with negative rx (raising arm straight up is rx=-170, out sideways is rz=-75 for leftArm and rz=+75 for rightArm, leg forward is rx=-45).\n");
        sys.append("- Positions px, py, pz are offsets in model units (16 units = 1 block). For \"root\", positive py moves UP (jumping/floating). For child bones, keep offsets small unless detaching/squashing.\n");
        sys.append("- Scales sx, sy, sz default to 1.0.\n");
        sys.append("- Easing must be one of: linear, ease_in, ease_out, ease_in_out, smoothstep, step, bounce.\n");
        sys.append("- Include anticipation, clear silhouette, overlap, follow-through, and clean start/end poses when loop is true.\n");
        sys.append("- Use ONLY bone names from the provided availableBones list.\n");
        sys.append("JSON schema:\n");
        sys.append("{\"version\":1,\"name\":\"snake_case\",\"durationTicks\":40,\"loop\":true,\"holdEnd\":false,\"speed\":1.0,\"blendMode\":\"override\",\"targetHint\":\"entity\",\"tracks\":{\"boneName\":[{\"tick\":0,\"easing\":\"ease_in_out\",\"rx\":0,\"ry\":0,\"rz\":0,\"px\":0,\"py\":0,\"pz\":0,\"sx\":1,\"sy\":1,\"sz\":1}]}}");

        StringBuilder user = new StringBuilder();
        user.append("Entity: ").append(entityLabel != null && !entityLabel.isBlank() ? entityLabel : "Player").append("\n");
        user.append("availableBones: ").append(GSON.toJson(availableBones != null && !availableBones.isEmpty()
                ? availableBones
                : List.of("root", "head", "body", "leftArm", "rightArm", "leftLeg", "rightLeg"))).append("\n");
        user.append("Preferred durationTicks: ").append(AnimationClip.clampDuration(preferredDurationTicks)).append("\n");
        user.append("Preferred loop: ").append(preferredLoop).append("\n");
        if (existingClipToRefine != null) {
            user.append("Existing clip JSON to refine:\n");
            user.append(AnimationSerializer.toJson(existingClipToRefine, false)).append("\n");
            user.append("Refinement instruction: ").append(userPrompt.trim());
        } else {
            user.append("Animation request: ").append(userPrompt.trim());
        }

        JsonObject root = new JsonObject();
        JsonObject sysObj = new JsonObject();
        JsonArray sysParts = new JsonArray();
        JsonObject sysText = new JsonObject();
        sysText.addProperty("text", sys.toString());
        sysParts.add(sysText);
        sysObj.add("parts", sysParts);
        root.add("systemInstruction", sysObj);

        JsonArray contents = new JsonArray();
        JsonObject content = new JsonObject();
        content.addProperty("role", "user");
        JsonArray parts = new JsonArray();
        JsonObject part = new JsonObject();
        part.addProperty("text", user.toString());
        parts.add(part);
        content.add("parts", parts);
        contents.add(content);
        root.add("contents", contents);

        JsonObject genCfg = new JsonObject();
        genCfg.addProperty("responseMimeType", "application/json");
        root.add("generationConfig", genCfg);
        return GSON.toJson(root);
    }

    public static String extractModelText(String responseBody) {
        if (responseBody == null || responseBody.isBlank()) {
            throw new JsonParseException("Empty response from Gemini API");
        }
        JsonElement parsed = JsonParser.parseString(responseBody);
        if (!parsed.isJsonObject()) {
            throw new JsonParseException("Gemini response is not a JSON object");
        }
        JsonObject root = parsed.getAsJsonObject();

        // Standard generateContent format
        if (root.has("candidates") && root.get("candidates").isJsonArray()) {
            JsonArray candidates = root.getAsJsonArray("candidates");
            if (!candidates.isEmpty() && candidates.get(0).isJsonObject()) {
                JsonObject cand = candidates.get(0).getAsJsonObject();
                if (cand.has("content") && cand.get("content").isJsonObject()) {
                    JsonObject content = cand.getAsJsonObject("content");
                    if (content.has("parts") && content.get("parts").isJsonArray()) {
                        StringBuilder sb = new StringBuilder();
                        for (JsonElement pe : content.getAsJsonArray("parts")) {
                            if (pe.isJsonObject() && pe.getAsJsonObject().has("text")) {
                                sb.append(pe.getAsJsonObject().get("text").getAsString());
                            }
                        }
                        if (!sb.isEmpty()) {
                            return sb.toString();
                        }
                    }
                }
            }
        }

        // Interactions API convenience format fallback
        if (root.has("output_text") && root.get("output_text").isJsonPrimitive()) {
            return root.get("output_text").getAsString();
        }
        if (root.has("outputs") && root.get("outputs").isJsonArray()) {
            StringBuilder sb = new StringBuilder();
            for (JsonElement oe : root.getAsJsonArray("outputs")) {
                if (oe.isJsonObject() && oe.getAsJsonObject().has("text")) {
                    sb.append(oe.getAsJsonObject().get("text").getAsString());
                }
            }
            if (!sb.isEmpty()) {
                return sb.toString();
            }
        }

        if (root.has("error") && root.get("error").isJsonObject()) {
            JsonObject err = root.getAsJsonObject("error");
            String msg = err.has("message") ? err.get("message").getAsString() : "Unknown API error";
            throw new JsonParseException("Gemini error: " + msg);
        }

        throw new JsonParseException("Could not locate text output in Gemini response");
    }

    public static String stripCodeFences(String raw) {
        if (raw == null) {
            return "";
        }
        String s = raw.trim();
        if (s.startsWith("```")) {
            int firstNewline = s.indexOf('\n');
            if (firstNewline >= 0) {
                s = s.substring(firstNewline + 1);
            }
            int lastFence = s.lastIndexOf("```");
            if (lastFence >= 0) {
                s = s.substring(0, lastFence);
            }
        }
        s = s.trim();
        int firstBrace = s.indexOf('{');
        int lastBrace = s.lastIndexOf('}');
        if (firstBrace >= 0 && lastBrace > firstBrace) {
            return s.substring(firstBrace, lastBrace + 1);
        }
        return s;
    }

    public static AnimationClip parseClipFromResponse(String responseBody, Collection<String> allowedBones) {
        String text = extractModelText(responseBody);
        String json = stripCodeFences(text);
        AnimationClip clip = AnimationSerializer.fromJson(json);

        if (allowedBones != null && !allowedBones.isEmpty()) {
            Map<String, String> normalizedToCanonical = new LinkedHashMap<>();
            for (String b : allowedBones) {
                normalizedToCanonical.put(BoneMirror.normalizeKey(b), b);
            }
            Map<String, List<com.rigstudio.data.Keyframe>> remapped = new LinkedHashMap<>();
            for (Map.Entry<String, List<com.rigstudio.data.Keyframe>> entry : clip.tracks.entrySet()) {
                String canonical = normalizedToCanonical.get(BoneMirror.normalizeKey(entry.getKey()));
                if (canonical != null) {
                    remapped.put(canonical, entry.getValue());
                }
            }
            if (!remapped.isEmpty()) {
                clip.tracks.clear();
                clip.tracks.putAll(remapped);
            }
        }
        clip.sortAndClampTracks();
        if (clip.tracks.isEmpty()) {
            throw new JsonParseException("Generated clip contained no valid bone keyframes");
        }
        return clip;
    }

    public static String formatHttpError(int statusCode, String body) {
        String detail = "";
        try {
            if (body != null && !body.isBlank()) {
                JsonElement el = JsonParser.parseString(body);
                if (el.isJsonObject() && el.getAsJsonObject().has("error")) {
                    JsonObject err = el.getAsJsonObject().getAsJsonObject("error");
                    if (err.has("message")) {
                        detail = err.get("message").getAsString();
                    }
                }
            }
        } catch (Exception ignored) {
        }
        if (detail.length() > 140) {
            detail = detail.substring(0, 140) + "...";
        }
        return switch (statusCode) {
            case 400 -> "HTTP 400: Invalid request or API key" + (detail.isEmpty() ? "" : " (" + detail + ")");
            case 401, 403 -> "HTTP " + statusCode + ": API key rejected — check your Gemini key";
            case 404 -> "HTTP 404: Model not found — try switching model preset";
            case 429 -> "HTTP 429: Rate limit or quota exceeded — try again shortly";
            default -> "HTTP " + statusCode + (detail.isEmpty() ? "" : ": " + detail);
        };
    }
}
