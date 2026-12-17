package com.toonphysics.core;

import net.minecraft.nbt.CompoundTag;

public class PartTransform {
    public float offX = 0.0F;
    public float offY = 0.0F;
    public float offZ = 0.0F;
    public float rotX = 0.0F; // degrees
    public float rotY = 0.0F;
    public float rotZ = 0.0F;
    public float scaleX = 1.0F;
    public float scaleY = 1.0F;
    public float scaleZ = 1.0F;
    public boolean visible = true;
    public boolean wobble = false;
    public String swapTarget = "";

    public PartTransform() {}

    public PartTransform copy() {
        PartTransform c = new PartTransform();
        c.offX = offX; c.offY = offY; c.offZ = offZ;
        c.rotX = rotX; c.rotY = rotY; c.rotZ = rotZ;
        c.scaleX = scaleX; c.scaleY = scaleY; c.scaleZ = scaleZ;
        c.visible = visible;
        c.wobble = wobble;
        c.swapTarget = swapTarget == null ? "" : swapTarget;
        return c;
    }

    public boolean isIdentity() {
        return Math.abs(offX) < 1e-3F && Math.abs(offY) < 1e-3F && Math.abs(offZ) < 1e-3F
                && Math.abs(rotX) < 1e-3F && Math.abs(rotY) < 1e-3F && Math.abs(rotZ) < 1e-3F
                && Math.abs(scaleX - 1.0F) < 1e-3F && Math.abs(scaleY - 1.0F) < 1e-3F && Math.abs(scaleZ - 1.0F) < 1e-3F
                && visible && !wobble && (swapTarget == null || swapTarget.isEmpty());
    }

    public CompoundTag toTag() {
        CompoundTag t = new CompoundTag();
        t.putFloat("ox", CartoonMath.clamp(offX, -32.0F, 32.0F));
        t.putFloat("oy", CartoonMath.clamp(offY, -32.0F, 32.0F));
        t.putFloat("oz", CartoonMath.clamp(offZ, -32.0F, 32.0F));
        t.putFloat("rx", CartoonMath.clamp(rotX, -180.0F, 180.0F));
        t.putFloat("ry", CartoonMath.clamp(rotY, -180.0F, 180.0F));
        t.putFloat("rz", CartoonMath.clamp(rotZ, -180.0F, 180.0F));
        t.putFloat("sx", CartoonMath.clamp(scaleX, 0.1F, 4.0F));
        t.putFloat("sy", CartoonMath.clamp(scaleY, 0.1F, 4.0F));
        t.putFloat("sz", CartoonMath.clamp(scaleZ, 0.1F, 4.0F));
        t.putBoolean("v", visible);
        t.putBoolean("w", wobble);
        if (swapTarget != null && !swapTarget.isEmpty()) {
            t.putString("sw", swapTarget);
        }
        return t;
    }

    public static PartTransform fromTag(CompoundTag t) {
        PartTransform p = new PartTransform();
        p.offX = CartoonMath.clamp(t.getFloat("ox"), -32.0F, 32.0F);
        p.offY = CartoonMath.clamp(t.getFloat("oy"), -32.0F, 32.0F);
        p.offZ = CartoonMath.clamp(t.getFloat("oz"), -32.0F, 32.0F);
        p.rotX = CartoonMath.clamp(t.getFloat("rx"), -180.0F, 180.0F);
        p.rotY = CartoonMath.clamp(t.getFloat("ry"), -180.0F, 180.0F);
        p.rotZ = CartoonMath.clamp(t.getFloat("rz"), -180.0F, 180.0F);
        p.scaleX = t.contains("sx") ? CartoonMath.clamp(t.getFloat("sx"), 0.1F, 4.0F) : 1.0F;
        p.scaleY = t.contains("sy") ? CartoonMath.clamp(t.getFloat("sy"), 0.1F, 4.0F) : 1.0F;
        p.scaleZ = t.contains("sz") ? CartoonMath.clamp(t.getFloat("sz"), 0.1F, 4.0F) : 1.0F;
        p.visible = !t.contains("v") || t.getBoolean("v");
        p.wobble = t.getBoolean("w");
        p.swapTarget = t.getString("sw");
        return p;
    }
}
