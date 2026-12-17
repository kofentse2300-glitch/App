package com.toonphysics.core;

import net.minecraft.nbt.CompoundTag;

public class Keyframe implements Comparable<Keyframe> {
    public float time; // 0.0 .. 1.0
    public float rotX;
    public float rotY;
    public float rotZ;
    public float offY;
    public float scaleY = 1.0F;
    public CartoonMath.Easing easing = CartoonMath.Easing.EASE_IN_OUT;

    public Keyframe() {}

    public Keyframe(float time, float rotX, float rotY, float rotZ, float offY, float scaleY, CartoonMath.Easing easing) {
        this.time = CartoonMath.clamp(time, 0.0F, 1.0F);
        this.rotX = rotX;
        this.rotY = rotY;
        this.rotZ = rotZ;
        this.offY = offY;
        this.scaleY = scaleY;
        this.easing = easing == null ? CartoonMath.Easing.EASE_IN_OUT : easing;
    }

    public Keyframe copy() {
        return new Keyframe(time, rotX, rotY, rotZ, offY, scaleY, easing);
    }

    @Override
    public int compareTo(Keyframe o) {
        return Float.compare(this.time, o.time);
    }

    public CompoundTag toTag() {
        CompoundTag t = new CompoundTag();
        t.putFloat("t", time);
        t.putFloat("rx", rotX);
        t.putFloat("ry", rotY);
        t.putFloat("rz", rotZ);
        t.putFloat("oy", offY);
        t.putFloat("sy", scaleY);
        t.putInt("e", easing.ordinal());
        return t;
    }

    public static Keyframe fromTag(CompoundTag t) {
        return new Keyframe(
                t.getFloat("t"),
                t.getFloat("rx"),
                t.getFloat("ry"),
                t.getFloat("rz"),
                t.getFloat("oy"),
                t.contains("sy") ? CartoonMath.clamp(t.getFloat("sy"), 0.2F, 3.0F) : 1.0F,
                CartoonMath.Easing.byOrdinal(t.getInt("e"))
        );
    }
}
