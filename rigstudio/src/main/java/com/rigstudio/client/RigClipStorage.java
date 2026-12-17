package com.rigstudio.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.rigstudio.data.AnimationClip;
import com.rigstudio.data.AnimationSerializer;
import com.rigstudio.data.BuiltInPresets;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/**
 * Local client storage for built-in presets, custom saved JSON clips, multiplayer-synced clips,
 * and quick-trigger hotkey slots (1-3).
 */
public final class RigClipStorage {
    private static final Logger LOGGER = LoggerFactory.getLogger("RigStudio/Storage");
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private static final Map<String, AnimationClip> BUILT_IN = new LinkedHashMap<>();
    private static final Map<String, AnimationClip> SAVED = new LinkedHashMap<>();
    private static final Map<String, AnimationClip> SYNCED = new LinkedHashMap<>();
    private static final String[] QUICK_SLOTS = new String[]{"wave_hello", "backflip", "dance_groove"};
    private static boolean initialized = false;

    private RigClipStorage() {
    }

    public static Path getAnimationsDir() {
        return FMLPaths.CONFIGDIR.get().resolve("rigstudio").resolve("animations");
    }

    public static Path getSlotsFile() {
        return FMLPaths.CONFIGDIR.get().resolve("rigstudio").resolve("slots.json");
    }

    public static synchronized void ensureLoaded() {
        if (initialized) {
            return;
        }
        initialized = true;
        BUILT_IN.clear();
        BUILT_IN.putAll(BuiltInPresets.createAll());
        reloadFromDisk();
    }

    public static synchronized void reloadFromDisk() {
        SAVED.clear();
        Path dir = getAnimationsDir();
        try {
            Files.createDirectories(dir);
            try (DirectoryStream<Path> stream = Files.newDirectoryStream(dir, "*.json")) {
                for (Path file : stream) {
                    try {
                        String raw = Files.readString(file, StandardCharsets.UTF_8);
                        AnimationClip clip = AnimationSerializer.fromJson(raw);
                        SAVED.put(clip.name, clip);
                    } catch (Exception e) {
                        LOGGER.warn("Skipping invalid animation file {}: {}", file.getFileName(), e.getMessage());
                    }
                }
            }
        } catch (Exception e) {
            LOGGER.warn("Failed reading animations directory: {}", e.getMessage());
        }

        Path slots = getSlotsFile();
        if (Files.exists(slots)) {
            try {
                JsonObject obj = JsonParser.parseString(Files.readString(slots, StandardCharsets.UTF_8)).getAsJsonObject();
                if (obj.has("slots") && obj.get("slots").isJsonArray()) {
                    JsonArray arr = obj.getAsJsonArray("slots");
                    for (int i = 0; i < Math.min(3, arr.size()); i++) {
                        JsonElement el = arr.get(i);
                        if (el.isJsonPrimitive()) {
                            QUICK_SLOTS[i] = AnimationClip.sanitizeName(el.getAsString());
                        }
                    }
                }
            } catch (Exception e) {
                LOGGER.warn("Failed reading quick slots: {}", e.getMessage());
            }
        }
    }

    public static synchronized boolean saveClip(AnimationClip clip) {
        ensureLoaded();
        if (clip == null) {
            return false;
        }
        clip.name = AnimationClip.sanitizeName(clip.name);
        clip.sortAndClampTracks();
        AnimationClip copy = clip.copy();
        SAVED.put(copy.name, copy);
        try {
            Path dir = getAnimationsDir();
            Files.createDirectories(dir);
            Path file = dir.resolve(copy.name + ".json");
            Files.writeString(file, AnimationSerializer.toJson(copy, true), StandardCharsets.UTF_8);
            return true;
        } catch (Exception e) {
            LOGGER.warn("Failed saving clip {}: {}", copy.name, e.getMessage());
            return false;
        }
    }

    public static synchronized boolean deleteClip(String name) {
        ensureLoaded();
        String safe = AnimationClip.sanitizeName(name);
        boolean removed = SAVED.remove(safe) != null;
        try {
            Path file = getAnimationsDir().resolve(safe + ".json");
            if (Files.deleteIfExists(file)) {
                removed = true;
            }
        } catch (Exception e) {
            LOGGER.warn("Failed deleting clip {}: {}", safe, e.getMessage());
        }
        return removed;
    }

    public static synchronized void putSyncedClip(AnimationClip clip) {
        ensureLoaded();
        if (clip == null) {
            return;
        }
        clip.name = AnimationClip.sanitizeName(clip.name);
        SYNCED.put(clip.name, clip.copy());
    }

    public static synchronized void clearSynced() {
        SYNCED.clear();
    }

    public static synchronized AnimationClip getClip(String name) {
        ensureLoaded();
        if (name == null || name.isBlank()) {
            return null;
        }
        String safe = AnimationClip.sanitizeName(name);
        AnimationClip c = SAVED.get(safe);
        if (c != null) {
            return c;
        }
        c = SYNCED.get(safe);
        if (c != null) {
            return c;
        }
        return BUILT_IN.get(safe);
    }

    public static synchronized boolean isSavedOnDisk(String name) {
        ensureLoaded();
        return SAVED.containsKey(AnimationClip.sanitizeName(name));
    }

    public static synchronized List<String> listAllClipNames() {
        ensureLoaded();
        Set<String> names = new TreeSet<>();
        names.addAll(SAVED.keySet());
        names.addAll(BUILT_IN.keySet());
        names.addAll(SYNCED.keySet());
        return new ArrayList<>(names);
    }

    public static synchronized String getQuickSlot(int index) {
        ensureLoaded();
        if (index < 0 || index >= QUICK_SLOTS.length) {
            return "";
        }
        return QUICK_SLOTS[index];
    }

    public static synchronized void setQuickSlot(int index, String clipName) {
        ensureLoaded();
        if (index < 0 || index >= QUICK_SLOTS.length) {
            return;
        }
        QUICK_SLOTS[index] = clipName == null || clipName.isBlank() ? "" : AnimationClip.sanitizeName(clipName);
        try {
            Path slots = getSlotsFile();
            Files.createDirectories(slots.getParent());
            JsonObject obj = new JsonObject();
            JsonArray arr = new JsonArray();
            for (String s : QUICK_SLOTS) {
                arr.add(s);
            }
            obj.add("slots", arr);
            Files.writeString(slots, GSON.toJson(obj), StandardCharsets.UTF_8);
        } catch (Exception e) {
            LOGGER.warn("Failed saving quick slots: {}", e.getMessage());
        }
    }

    public static synchronized Set<String> getBuiltInNames() {
        ensureLoaded();
        return Collections.unmodifiableSet(BUILT_IN.keySet());
    }
}
