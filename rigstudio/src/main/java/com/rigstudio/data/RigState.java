package com.rigstudio.data;

import net.minecraft.nbt.CompoundTag;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Persistent rigging and playback state attached to a LivingEntity.
 * Synced between server and clients; never contains any API keys.
 */
public final class RigState {
    public static final String NBT_KEY = "RigStudio";
    public static final List<String> STATE_SLOTS = List.of("always", "idle", "walk", "jump", "attack");

    public boolean rigged;
    public boolean frozen;
    public String activeClip = "";
    public boolean playing;
    public boolean loop = true;
    public float speed = 1.0F;
    public BlendMode blendMode = BlendMode.OVERRIDE;
    public final Map<String, String> stateClips = new LinkedHashMap<>();

    public RigState copy() {
        RigState s = new RigState();
        s.rigged = this.rigged;
        s.frozen = this.frozen;
        s.activeClip = this.activeClip != null ? this.activeClip : "";
        s.playing = this.playing;
        s.loop = this.loop;
        s.speed = this.speed;
        s.blendMode = this.blendMode != null ? this.blendMode : BlendMode.OVERRIDE;
        s.stateClips.putAll(this.stateClips);
        return s;
    }

    public CompoundTag toTag() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("rigged", rigged);
        tag.putBoolean("frozen", frozen);
        tag.putString("activeClip", activeClip != null ? activeClip : "");
        tag.putBoolean("playing", playing);
        tag.putBoolean("loop", loop);
        tag.putFloat("speed", AnimationClip.clampSpeed(speed));
        tag.putString("blendMode", (blendMode != null ? blendMode : BlendMode.OVERRIDE).getId());
        CompoundTag states = new CompoundTag();
        for (Map.Entry<String, String> entry : stateClips.entrySet()) {
            if (entry.getValue() != null && !entry.getValue().isBlank()) {
                states.putString(entry.getKey(), AnimationClip.sanitizeName(entry.getValue()));
            }
        }
        tag.put("stateClips", states);
        return tag;
    }

    public static RigState fromTag(CompoundTag tag) {
        RigState s = new RigState();
        if (tag == null) {
            return s;
        }
        s.rigged = tag.getBoolean("rigged");
        s.frozen = tag.getBoolean("frozen");
        String clip = tag.getString("activeClip");
        s.activeClip = clip.isBlank() ? "" : AnimationClip.sanitizeName(clip);
        s.playing = tag.getBoolean("playing");
        s.loop = !tag.contains("loop") || tag.getBoolean("loop");
        s.speed = tag.contains("speed") ? AnimationClip.clampSpeed(tag.getFloat("speed")) : 1.0F;
        s.blendMode = BlendMode.fromString(tag.getString("blendMode"));
        if (tag.contains("stateClips", CompoundTag.TAG_COMPOUND)) {
            CompoundTag states = tag.getCompound("stateClips");
            for (String slot : STATE_SLOTS) {
                if (states.contains(slot)) {
                    String val = states.getString(slot);
                    if (!val.isBlank()) {
                        s.stateClips.put(slot, AnimationClip.sanitizeName(val));
                    }
                }
            }
        }
        return s;
    }

    public void setStateClip(String slot, String clipName) {
        if (!STATE_SLOTS.contains(slot)) {
            return;
        }
        if (clipName == null || clipName.isBlank()) {
            stateClips.remove(slot);
        } else {
            stateClips.put(slot, AnimationClip.sanitizeName(clipName));
        }
    }

    public String getStateClip(String slot) {
        return stateClips.getOrDefault(slot, "");
    }
}
