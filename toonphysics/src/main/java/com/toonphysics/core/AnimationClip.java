package com.toonphysics.core;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class AnimationClip {
    public String name = "custom";
    public String stateTrigger = "always"; // always, idle, walk, run, air, attack
    public String partName = "right_arm";
    public float durationTicks = 20.0F;
    public boolean enabled = true;
    public List<Keyframe> keyframes = new ArrayList<>();

    public AnimationClip() {}

    public AnimationClip(String name, String stateTrigger, String partName, float durationTicks) {
        this.name = name;
        this.stateTrigger = stateTrigger;
        this.partName = partName;
        this.durationTicks = Math.max(4.0F, durationTicks);
    }

    public AnimationClip copy() {
        AnimationClip c = new AnimationClip(name, stateTrigger, partName, durationTicks);
        c.enabled = enabled;
        for (Keyframe k : keyframes) {
            c.keyframes.add(k.copy());
        }
        return c;
    }

    public void sort() {
        Collections.sort(keyframes);
    }

    public boolean matchesState(String state) {
        return enabled && ("always".equalsIgnoreCase(stateTrigger) || stateTrigger.equalsIgnoreCase(state));
    }

    /** Samples {rotX, rotY, rotZ, offY, scaleY} at continuous tick time. */
    public float[] sample(float ticks) {
        if (keyframes.isEmpty()) {
            return new float[]{0, 0, 0, 0, 1};
        }
        if (keyframes.size() == 1) {
            Keyframe k = keyframes.get(0);
            return new float[]{k.rotX, k.rotY, k.rotZ, k.offY, k.scaleY};
        }
        sort();
        float dur = Math.max(4.0F, durationTicks);
        float u = (ticks % dur) / dur;
        if (u < 0.0F) u += 1.0F;

        Keyframe a = keyframes.get(keyframes.size() - 1);
        Keyframe b = keyframes.get(0);
        for (int i = 0; i < keyframes.size(); i++) {
            Keyframe cur = keyframes.get(i);
            if (cur.time >= u) {
                b = cur;
                a = keyframes.get((i - 1 + keyframes.size()) % keyframes.size());
                break;
            }
        }
        float span = b.time >= a.time ? (b.time - a.time) : (1.0F - a.time + b.time);
        float local = span < 1e-4F ? 0.0F : ((u >= a.time ? (u - a.time) : (1.0F - a.time + u)) / span);
        float e = CartoonMath.ease(local, a.easing);
        return new float[]{
                CartoonMath.lerp(a.rotX, b.rotX, e),
                CartoonMath.lerp(a.rotY, b.rotY, e),
                CartoonMath.lerp(a.rotZ, b.rotZ, e),
                CartoonMath.lerp(a.offY, b.offY, e),
                CartoonMath.lerp(a.scaleY, b.scaleY, e)
        };
    }

    public CompoundTag toTag() {
        CompoundTag t = new CompoundTag();
        t.putString("n", name);
        t.putString("st", stateTrigger);
        t.putString("p", partName);
        t.putFloat("d", durationTicks);
        t.putBoolean("en", enabled);
        ListTag list = new ListTag();
        for (Keyframe k : keyframes) {
            list.add(k.toTag());
        }
        t.put("kf", list);
        return t;
    }

    public static AnimationClip fromTag(CompoundTag t) {
        AnimationClip c = new AnimationClip(
                t.getString("n"),
                t.contains("st") ? t.getString("st") : "always",
                t.getString("p"),
                t.contains("d") ? t.getFloat("d") : 20.0F
        );
        c.enabled = !t.contains("en") || t.getBoolean("en");
        ListTag list = t.getList("kf", Tag.TAG_COMPOUND);
        for (int i = 0; i < Math.min(list.size(), 32); i++) {
            c.keyframes.add(Keyframe.fromTag(list.getCompound(i)));
        }
        c.sort();
        return c;
    }
}
