package com.rigstudio.data;

import java.util.Locale;

/**
 * Helpers for mirroring bone names and transforms across the X plane (left <-> right),
 * and normalizing snake_case / camelCase bone aliases across humanoid & hierarchical mobs.
 */
public final class BoneMirror {
    private BoneMirror() {
    }

    public static String mirrorBoneName(String bone) {
        if (bone == null || bone.isEmpty()) {
            return bone;
        }
        if (bone.startsWith("left")) {
            return "right" + bone.substring(4);
        }
        if (bone.startsWith("right")) {
            return "left" + bone.substring(5);
        }
        if (bone.contains("_left")) {
            return bone.replace("_left", "_right");
        }
        if (bone.contains("_right")) {
            return bone.replace("_right", "_left");
        }
        if (bone.contains("Left")) {
            return bone.replace("Left", "Right");
        }
        if (bone.contains("Right")) {
            return bone.replace("Right", "Left");
        }
        if (bone.endsWith("_l")) {
            return bone.substring(0, bone.length() - 2) + "_r";
        }
        if (bone.endsWith("_r")) {
            return bone.substring(0, bone.length() - 2) + "_l";
        }
        return bone;
    }

    public static BoneTransform mirrorTransform(BoneTransform src) {
        if (src == null) {
            return BoneTransform.identity();
        }
        return new BoneTransform(
                src.rx,
                -src.ry,
                -src.rz,
                -src.px,
                src.py,
                src.pz,
                src.sx,
                src.sy,
                src.sz
        );
    }

    public static String normalizeKey(String bone) {
        if (bone == null) {
            return "";
        }
        return bone.toLowerCase(Locale.ROOT).replace("_", "").replace("-", "").replace(" ", "");
    }
}
