package com.toonphysics.core;

import net.minecraft.nbt.CompoundTag;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Stores rearranged ModelPart transforms plus an optional per-target AnimationProfile.
 */
public class MobRigConfig {
    public final Map<String, PartTransform> parts = new LinkedHashMap<>();
    public AnimationProfile animationProfile = null; // null = inherit global

    public MobRigConfig() {}

    public MobRigConfig copy() {
        MobRigConfig c = new MobRigConfig();
        for (Map.Entry<String, PartTransform> e : parts.entrySet()) {
            c.parts.put(e.getKey(), e.getValue().copy());
        }
        c.animationProfile = animationProfile == null ? null : animationProfile.copy();
        return c;
    }

    public PartTransform getOrCreate(String part) {
        return parts.computeIfAbsent(part, k -> new PartTransform());
    }

    public void swapParts(String a, String b) {
        if (a == null || b == null || a.equals(b)) return;
        PartTransform ta = getOrCreate(a);
        PartTransform tb = getOrCreate(b);
        ta.swapTarget = b;
        tb.swapTarget = a;
    }

    public boolean isEmpty() {
        if (animationProfile != null) return false;
        for (PartTransform pt : parts.values()) {
            if (!pt.isIdentity()) return false;
        }
        return true;
    }

    public void pruneIdentity() {
        parts.entrySet().removeIf(e -> e.getValue() == null || e.getValue().isIdentity());
    }

    public static MobRigConfig applyPreset(String preset, List<String> availableParts, long seed) {
        MobRigConfig cfg = new MobRigConfig();
        if (preset == null) return cfg;
        switch (preset.toLowerCase()) {
            case "bobblehead" -> {
                PartTransform h = cfg.getOrCreate("head");
                h.scaleX = 2.15F; h.scaleY = 2.15F; h.scaleZ = 2.15F;
                h.wobble = true;
            }
            case "upside_down" -> {
                PartTransform h = cfg.getOrCreate("head");
                h.offY = 20.0F; h.rotZ = 180.0F;
                cfg.swapParts("right_arm", "right_leg");
                cfg.swapParts("left_arm", "left_leg");
            }
            case "tiny_head" -> {
                PartTransform h = cfg.getOrCreate("head");
                h.scaleX = 0.42F; h.scaleY = 0.42F; h.scaleZ = 0.42F;
                for (String arm : List.of("left_arm", "right_arm")) {
                    PartTransform a = cfg.getOrCreate(arm);
                    a.scaleX = 1.9F; a.scaleY = 1.85F; a.scaleZ = 1.9F;
                }
            }
            case "floating" -> {
                PartTransform b = cfg.getOrCreate("body");
                b.visible = false;
                PartTransform h = cfg.getOrCreate("head");
                h.offY = -4.5F; h.wobble = true;
                for (String arm : List.of("left_arm", "right_arm")) {
                    PartTransform a = cfg.getOrCreate(arm);
                    a.offX = arm.startsWith("left") ? 4.0F : -4.0F;
                    a.wobble = true;
                }
            }
            case "picasso" -> {
                PartTransform h = cfg.getOrCreate("head");
                h.offX = 6.5F; h.offY = 3.0F; h.rotZ = 34.0F; h.wobble = true;
                cfg.swapParts("left_arm", "right_leg");
                PartTransform ra = cfg.getOrCreate("right_arm");
                ra.offY = -6.0F; ra.rotZ = -45.0F; ra.scaleY = 1.55F;
            }
            case "giant_arms" -> {
                PartTransform h = cfg.getOrCreate("head");
                h.scaleX = 0.52F; h.scaleY = 0.52F; h.scaleZ = 0.52F;
                for (String arm : List.of("left_arm", "right_arm")) {
                    PartTransform a = cfg.getOrCreate(arm);
                    a.scaleX = 2.15F; a.scaleY = 2.25F; a.scaleZ = 2.15F;
                    a.wobble = true;
                }
            }
            case "noodle_legs" -> {
                for (String leg : List.of("left_leg", "right_leg")) {
                    PartTransform l = cfg.getOrCreate(leg);
                    l.scaleX = 0.55F; l.scaleY = 2.35F; l.scaleZ = 0.55F;
                    l.wobble = true;
                }
                for (String arm : List.of("left_arm", "right_arm")) {
                    PartTransform a = cfg.getOrCreate(arm);
                    a.scaleX = 0.60F; a.scaleY = 2.05F; a.scaleZ = 0.60F;
                    a.wobble = true;
                }
                PartTransform b = cfg.getOrCreate("body");
                b.offY = -8.0F;
                PartTransform h = cfg.getOrCreate("head");
                h.offY = -8.0F; h.wobble = true;
            }
            case "pancake" -> {
                for (String p : List.of("head", "body", "left_arm", "right_arm", "left_leg", "right_leg")) {
                    PartTransform t = cfg.getOrCreate(p);
                    t.scaleX = 1.9F; t.scaleY = 0.35F; t.scaleZ = 1.9F;
                }
            }
            case "scramble" -> {
                if (availableParts != null && availableParts.size() >= 2) {
                    Random rng = new Random(seed);
                    List<String> copy = new java.util.ArrayList<>(availableParts);
                    java.util.Collections.shuffle(copy, rng);
                    for (int i = 0; i + 1 < copy.size(); i += 2) {
                        cfg.swapParts(copy.get(i), copy.get(i + 1));
                    }
                    for (String p : copy) {
                        PartTransform t = cfg.getOrCreate(p);
                        t.rotZ = (rng.nextFloat() - 0.5F) * 90.0F;
                        t.scaleX = 0.65F + rng.nextFloat() * 1.15F;
                        t.scaleY = 0.65F + rng.nextFloat() * 1.15F;
                        t.scaleZ = 0.65F + rng.nextFloat() * 1.15F;
                        t.wobble = rng.nextBoolean();
                    }
                }
            }
            default -> {}
        }
        return cfg;
    }

    public CompoundTag toTag() {
        pruneIdentity();
        CompoundTag t = new CompoundTag();
        CompoundTag pm = new CompoundTag();
        for (Map.Entry<String, PartTransform> e : parts.entrySet()) {
            pm.put(e.getKey(), e.getValue().toTag());
        }
        t.put("parts", pm);
        if (animationProfile != null) {
            t.put("anim", animationProfile.toTag());
        }
        return t;
    }

    public static MobRigConfig fromTag(CompoundTag t) {
        MobRigConfig c = new MobRigConfig();
        CompoundTag pm = t.getCompound("parts");
        for (String key : pm.getAllKeys()) {
            c.parts.put(key, PartTransform.fromTag(pm.getCompound(key)));
        }
        if (t.contains("anim")) {
            c.animationProfile = AnimationProfile.fromTag(t.getCompound("anim"));
        }
        return c;
    }
}
