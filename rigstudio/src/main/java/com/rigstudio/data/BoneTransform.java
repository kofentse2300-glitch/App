package com.rigstudio.data;

/**
 * Transform values for a single bone in a keyframe.
 * Rotations are stored in degrees (converted to radians only when applying to ModelPart).
 * Positions are stored in model-unit offsets for child bones (or block offsets * 16; for "root", 16 units = 1 block).
 * Scales default to (1, 1, 1) in OVERRIDE mode (and 1 = unchanged in both modes).
 */
public final class BoneTransform {
    public static final float MAX_ROT = 720.0F;
    public static final float MAX_POS = 64.0F;
    public static final float MIN_SCALE = 0.05F;
    public static final float MAX_SCALE = 5.0F;

    public float rx;
    public float ry;
    public float rz;
    public float px;
    public float py;
    public float pz;
    public float sx;
    public float sy;
    public float sz;

    public BoneTransform() {
        this(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
    }

    public BoneTransform(float rx, float ry, float rz, float px, float py, float pz, float sx, float sy, float sz) {
        this.rx = clampFinite(rx, -MAX_ROT, MAX_ROT, 0.0F);
        this.ry = clampFinite(ry, -MAX_ROT, MAX_ROT, 0.0F);
        this.rz = clampFinite(rz, -MAX_ROT, MAX_ROT, 0.0F);
        this.px = clampFinite(px, -MAX_POS, MAX_POS, 0.0F);
        this.py = clampFinite(py, -MAX_POS, MAX_POS, 0.0F);
        this.pz = clampFinite(pz, -MAX_POS, MAX_POS, 0.0F);
        this.sx = clampFinite(sx, MIN_SCALE, MAX_SCALE, 1.0F);
        this.sy = clampFinite(sy, MIN_SCALE, MAX_SCALE, 1.0F);
        this.sz = clampFinite(sz, MIN_SCALE, MAX_SCALE, 1.0F);
    }

    public static BoneTransform rot(float rx, float ry, float rz) {
        return new BoneTransform(rx, ry, rz, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F, 1.0F);
    }

    public static BoneTransform pos(float px, float py, float pz) {
        return new BoneTransform(0.0F, 0.0F, 0.0F, px, py, pz, 1.0F, 1.0F, 1.0F);
    }

    public static BoneTransform rotPos(float rx, float ry, float rz, float px, float py, float pz) {
        return new BoneTransform(rx, ry, rz, px, py, pz, 1.0F, 1.0F, 1.0F);
    }

    public static BoneTransform identity() {
        return new BoneTransform();
    }

    public BoneTransform copy() {
        return new BoneTransform(rx, ry, rz, px, py, pz, sx, sy, sz);
    }

    public boolean isNearIdentity() {
        return Math.abs(rx) < 1e-3F && Math.abs(ry) < 1e-3F && Math.abs(rz) < 1e-3F
                && Math.abs(px) < 1e-3F && Math.abs(py) < 1e-3F && Math.abs(pz) < 1e-3F
                && Math.abs(sx - 1.0F) < 1e-3F && Math.abs(sy - 1.0F) < 1e-3F && Math.abs(sz - 1.0F) < 1e-3F;
    }

    public static BoneTransform lerp(BoneTransform a, BoneTransform b, float t) {
        return new BoneTransform(
                a.rx + (b.rx - a.rx) * t,
                a.ry + (b.ry - a.ry) * t,
                a.rz + (b.rz - a.rz) * t,
                a.px + (b.px - a.px) * t,
                a.py + (b.py - a.py) * t,
                a.pz + (b.pz - a.pz) * t,
                a.sx + (b.sx - a.sx) * t,
                a.sy + (b.sy - a.sy) * t,
                a.sz + (b.sz - a.sz) * t
        );
    }

    public void clampInPlace() {
        this.rx = clampFinite(rx, -MAX_ROT, MAX_ROT, 0.0F);
        this.ry = clampFinite(ry, -MAX_ROT, MAX_ROT, 0.0F);
        this.rz = clampFinite(rz, -MAX_ROT, MAX_ROT, 0.0F);
        this.px = clampFinite(px, -MAX_POS, MAX_POS, 0.0F);
        this.py = clampFinite(py, -MAX_POS, MAX_POS, 0.0F);
        this.pz = clampFinite(pz, -MAX_POS, MAX_POS, 0.0F);
        this.sx = clampFinite(sx, MIN_SCALE, MAX_SCALE, 1.0F);
        this.sy = clampFinite(sy, MIN_SCALE, MAX_SCALE, 1.0F);
        this.sz = clampFinite(sz, MIN_SCALE, MAX_SCALE, 1.0F);
    }

    private static float clampFinite(float v, float min, float max, float fallback) {
        if (!Float.isFinite(v)) {
            return fallback;
        }
        return Math.max(min, Math.min(max, v));
    }
}
