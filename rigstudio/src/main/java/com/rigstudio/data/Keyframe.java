package com.rigstudio.data;

public final class Keyframe {
    public int tick;
    public EasingType easing;
    public BoneTransform transform;

    public Keyframe(int tick, EasingType easing, BoneTransform transform) {
        this.tick = Math.max(0, tick);
        this.easing = easing != null ? easing : EasingType.EASE_IN_OUT;
        this.transform = transform != null ? transform.copy() : BoneTransform.identity();
    }

    public Keyframe copy() {
        return new Keyframe(tick, easing, transform.copy());
    }
}
