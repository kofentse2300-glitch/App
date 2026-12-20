package com.abyssalvoyage.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Lightweight zero-dependency parser & validator for Abyssal Voyage custom shader pack manifests.
 */
public final class ShaderManifestParser {
    public static final class ShaderPackInfo {
        public final String id;
        public final String displayName;
        public final String vertexShader;
        public final String fragmentShader;
        public final double foamIntensity;
        public final double waveBrightness;
        public final List<String> errors;

        public ShaderPackInfo(
                String id,
                String displayName,
                String vertexShader,
                String fragmentShader,
                double foamIntensity,
                double waveBrightness,
                List<String> errors
        ) {
            this.id = id;
            this.displayName = displayName;
            this.vertexShader = vertexShader;
            this.fragmentShader = fragmentShader;
            this.foamIntensity = clamp(foamIntensity, 0.0, 2.5);
            this.waveBrightness = clamp(waveBrightness, 0.2, 2.0);
            this.errors = Collections.unmodifiableList(new ArrayList<>(errors));
        }

        public boolean isValid() {
            return errors.isEmpty();
        }
    }

    private static double clamp(double v, double lo, double hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private static String extractString(String json, String key) {
        Pattern p = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*\"([^\"]*)\"");
        Matcher m = p.matcher(json);
        return m.find() ? m.group(1).trim() : null;
    }

    private static Double extractNumber(String json, String key) {
        Pattern p = Pattern.compile("\"" + Pattern.quote(key) + "\"\\s*:\\s*(-?\\d+(?:\\.\\d+)?)");
        Matcher m = p.matcher(json);
        if (!m.find()) return null;
        try {
            return Double.parseDouble(m.group(1));
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private ShaderManifestParser() {}

    public static ShaderPackInfo parse(String jsonText) {
        List<String> errors = new ArrayList<>();
        if (jsonText == null || jsonText.isBlank()) {
            errors.add("Manifest is empty");
            return new ShaderPackInfo("", "", "", "", 1.0, 1.0, errors);
        }
        String id = extractString(jsonText, "id");
        String displayName = extractString(jsonText, "name");
        String vertex = extractString(jsonText, "vertex");
        String fragment = extractString(jsonText, "fragment");
        Double foam = extractNumber(jsonText, "foamIntensity");
        Double bright = extractNumber(jsonText, "waveBrightness");

        if (id == null || !id.matches("[a-z0-9_\\-]{2,40}")) {
            errors.add("Invalid or missing shader pack 'id'");
        }
        if (displayName == null || displayName.isEmpty()) {
            errors.add("Missing shader pack 'name'");
        }
        if (vertex == null || !vertex.endsWith(".vsh") || vertex.contains("..")) {
            errors.add("Invalid vertex shader path (must end with .vsh and contain no '..')");
        }
        if (fragment == null || !fragment.endsWith(".fsh") || fragment.contains("..")) {
            errors.add("Invalid fragment shader path (must end with .fsh and contain no '..')");
        }
        return new ShaderPackInfo(
                id == null ? "" : id,
                displayName == null ? "" : displayName,
                vertex == null ? "" : vertex,
                fragment == null ? "" : fragment,
                foam == null ? 1.0 : foam,
                bright == null ? 1.0 : bright,
                errors
        );
    }

    public static boolean looksLikeValidGlsl(String source, boolean isVertex) {
        if (source == null || source.isBlank()) return false;
        if (!source.contains("void main")) return false;
        if (isVertex && !source.contains("gl_Position")) return false;
        if (!isVertex && !source.contains("fragColor") && !source.contains("gl_FragColor")) return false;
        return true;
    }
}
