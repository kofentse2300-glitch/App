package com.rigstudio.ai;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Client-only local storage for the player's own Gemini API key and chosen model.
 * Stored strictly in config/rigstudio-gemini.json on the player's machine; never logged
 * and never transmitted to any Minecraft server.
 */
public final class GeminiConfig {
    private static final Logger LOGGER = LoggerFactory.getLogger("RigStudio/GeminiConfig");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    public static final String DEFAULT_MODEL = "gemini-4-hydrogen";
    public static final List<String> MODEL_PRESETS = List.of(
            "gemini-4-hydrogen",
            "gemini-3.5-flash-lite",
            "gemini-2.5-flash"
    );

    private static String apiKey = "";
    private static String model = DEFAULT_MODEL;
    private static boolean loaded = false;

    private GeminiConfig() {
    }

    public static Path getConfigPath() {
        return FMLPaths.CONFIGDIR.get().resolve("rigstudio-gemini.json");
    }

    public static synchronized void load() {
        Path path = getConfigPath();
        loaded = true;
        if (!Files.exists(path)) {
            return;
        }
        try {
            String content = Files.readString(path, StandardCharsets.UTF_8);
            JsonObject obj = JsonParser.parseString(content).getAsJsonObject();
            if (obj.has("apiKey") && obj.get("apiKey").isJsonPrimitive()) {
                apiKey = obj.get("apiKey").getAsString().trim();
            }
            if (obj.has("model") && obj.get("model").isJsonPrimitive()) {
                String m = sanitizeModel(obj.get("model").getAsString());
                if (!m.isEmpty()) {
                    model = m;
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Failed to read local RigStudio Gemini config: {}", e.getMessage());
        }
    }

    public static synchronized void save(String newApiKey, String newModel) {
        apiKey = newApiKey != null ? newApiKey.trim() : "";
        String sanitizedModel = sanitizeModel(newModel);
        model = sanitizedModel.isEmpty() ? DEFAULT_MODEL : sanitizedModel;
        loaded = true;
        Path path = getConfigPath();
        try {
            Files.createDirectories(path.getParent());
            JsonObject obj = new JsonObject();
            obj.addProperty("apiKey", apiKey);
            obj.addProperty("model", model);
            Files.writeString(path, GSON.toJson(obj), StandardCharsets.UTF_8);
        } catch (Exception e) {
            LOGGER.warn("Failed to save local RigStudio Gemini config: {}", e.getMessage());
        }
    }

    public static synchronized void clearKey() {
        save("", model);
    }

    public static synchronized String getApiKey() {
        if (!loaded) {
            load();
        }
        return apiKey;
    }

    public static synchronized boolean hasApiKey() {
        return !getApiKey().isBlank();
    }

    public static synchronized String getModel() {
        if (!loaded) {
            load();
        }
        return model;
    }

    public static String nextModelPreset(String current) {
        String norm = sanitizeModel(current);
        for (int i = 0; i < MODEL_PRESETS.size(); i++) {
            if (MODEL_PRESETS.get(i).equalsIgnoreCase(norm)) {
                return MODEL_PRESETS.get((i + 1) % MODEL_PRESETS.size());
            }
        }
        return MODEL_PRESETS.get(0);
    }

    public static String sanitizeModel(String raw) {
        if (raw == null) {
            return "";
        }
        String trimmed = raw.trim();
        if (trimmed.startsWith("models/")) {
            trimmed = trimmed.substring("models/".length());
        }
        return trimmed.replaceAll("[^a-zA-Z0-9._\\-]", "");
    }
}
