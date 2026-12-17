package com.rigstudio.client;

import com.rigstudio.data.BoneMirror;
import com.rigstudio.mixin.client.ModelPartAccessor;
import com.rigstudio.mixin.client.QuadrupedModelAccessor;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.geom.ModelPart;

import java.lang.reflect.Field;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Dynamically discovers named ModelParts from any vanilla or modded EntityModel.
 * Uses direct fields/accessors for clean names in obfuscated jars, and ModelPart.children
 * string keys for HierarchicalModels, with a safe reflection fallback.
 */
public final class ModelRigInspector {
    public static final class BoneEntry {
        public final String name;
        public final int depth;
        public final ModelPart part; // null for virtual "root"

        public BoneEntry(String name, int depth, ModelPart part) {
            this.name = name;
            this.depth = depth;
            this.part = part;
        }
    }

    public static final class InspectedRig {
        public final List<BoneEntry> entries = new ArrayList<>();
        public final Map<String, ModelPart> byName = new LinkedHashMap<>();
        public final Map<String, ModelPart> byNormalized = new LinkedHashMap<>();
        public final Map<ModelPart, ModelPart> overlaysToParent = new IdentityHashMap<>();

        public ModelPart find(String boneName) {
            if (boneName == null) {
                return null;
            }
            ModelPart direct = byName.get(boneName);
            if (direct != null) {
                return direct;
            }
            return byNormalized.get(BoneMirror.normalizeKey(boneName));
        }

        public List<String> getBoneNames() {
            List<String> list = new ArrayList<>(entries.size());
            for (BoneEntry e : entries) {
                list.add(e.name);
            }
            return list;
        }
    }

    private ModelRigInspector() {
    }

    public static InspectedRig inspect(EntityModel<?> model) {
        InspectedRig rig = new InspectedRig();
        rig.entries.add(new BoneEntry("root", 0, null));
        if (model == null) {
            return rig;
        }

        IdentityHashMap<ModelPart, Boolean> seen = new IdentityHashMap<>();

        if (model instanceof HumanoidModel<?> hm) {
            addPart(rig, seen, "head", 1, hm.head);
            addPart(rig, seen, "body", 1, hm.body);
            addPart(rig, seen, "rightArm", 1, hm.rightArm);
            addPart(rig, seen, "leftArm", 1, hm.leftArm);
            addPart(rig, seen, "rightLeg", 1, hm.rightLeg);
            addPart(rig, seen, "leftLeg", 1, hm.leftLeg);
            if (hm.hat != null) {
                rig.overlaysToParent.put(hm.hat, hm.head);
                seen.put(hm.hat, Boolean.TRUE);
            }
            if (model instanceof PlayerModel<?> pm) {
                registerOverlay(rig, seen, pm.jacket, hm.body);
                registerOverlay(rig, seen, pm.leftSleeve, hm.leftArm);
                registerOverlay(rig, seen, pm.rightSleeve, hm.rightArm);
                registerOverlay(rig, seen, pm.leftPants, hm.leftLeg);
                registerOverlay(rig, seen, pm.rightPants, hm.rightLeg);
            }
            // Also expose any child parts attached inside humanoid bones (e.g. ears, snout on piglin)
            walkChildren(rig, seen, hm.head, 2, 0);
            walkChildren(rig, seen, hm.body, 2, 0);
            walkChildren(rig, seen, hm.rightArm, 2, 0);
            walkChildren(rig, seen, hm.leftArm, 2, 0);
            walkChildren(rig, seen, hm.rightLeg, 2, 0);
            walkChildren(rig, seen, hm.leftLeg, 2, 0);
            return rig;
        }

        if (model instanceof QuadrupedModel<?> qm) {
            QuadrupedModelAccessor acc = (QuadrupedModelAccessor) qm;
            addPart(rig, seen, "head", 1, acc.rigstudio$getHead());
            addPart(rig, seen, "body", 1, acc.rigstudio$getBody());
            addPart(rig, seen, "rightFrontLeg", 1, acc.rigstudio$getRightFrontLeg());
            addPart(rig, seen, "leftFrontLeg", 1, acc.rigstudio$getLeftFrontLeg());
            addPart(rig, seen, "rightHindLeg", 1, acc.rigstudio$getRightHindLeg());
            addPart(rig, seen, "leftHindLeg", 1, acc.rigstudio$getLeftHindLeg());
            walkChildren(rig, seen, acc.rigstudio$getHead(), 2, 0);
            walkChildren(rig, seen, acc.rigstudio$getBody(), 2, 0);
        }

        if (model instanceof HierarchicalModel<?> hierarchical) {
            try {
                ModelPart rootPart = hierarchical.root();
                if (rootPart != null) {
                    walkChildren(rig, seen, rootPart, 1, 0);
                }
            } catch (Exception ignored) {
            }
        }

        // Reflection fallback for any remaining ModelPart fields (e.g. Wolf, Horse, Chicken, modded mobs)
        int unnamedIdx = 1;
        Class<?> cls = model.getClass();
        while (cls != null && cls != Object.class) {
            for (Field field : cls.getDeclaredFields()) {
                if (Modifier.isStatic(field.getModifiers())) {
                    continue;
                }
                if (!ModelPart.class.isAssignableFrom(field.getType())) {
                    continue;
                }
                try {
                    field.setAccessible(true);
                    ModelPart part = (ModelPart) field.get(model);
                    if (part == null || seen.containsKey(part)) {
                        continue;
                    }
                    String rawName = field.getName();
                    if (rawName.startsWith("f_") && rawName.endsWith("_")) {
                        rawName = "part_" + (unnamedIdx++);
                    }
                    addPart(rig, seen, rawName, 1, part);
                    walkChildren(rig, seen, part, 2, 0);
                } catch (Exception ignored) {
                }
            }
            cls = cls.getSuperclass();
        }

        return rig;
    }

    private static void registerOverlay(InspectedRig rig, IdentityHashMap<ModelPart, Boolean> seen, ModelPart overlay, ModelPart parent) {
        if (overlay != null && parent != null) {
            rig.overlaysToParent.put(overlay, parent);
            seen.put(overlay, Boolean.TRUE);
        }
    }

    private static void addPart(InspectedRig rig, IdentityHashMap<ModelPart, Boolean> seen, String desiredName, int depth, ModelPart part) {
        if (part == null || seen.containsKey(part)) {
            return;
        }
        String name = uniqueName(rig, desiredName);
        seen.put(part, Boolean.TRUE);
        rig.entries.add(new BoneEntry(name, depth, part));
        rig.byName.put(name, part);
        rig.byNormalized.putIfAbsent(BoneMirror.normalizeKey(name), part);
    }

    private static void walkChildren(InspectedRig rig, IdentityHashMap<ModelPart, Boolean> seen, ModelPart parent, int depth, int guard) {
        if (parent == null || guard > 12 || rig.entries.size() >= 80) {
            return;
        }
        try {
            Map<String, ModelPart> children = ((ModelPartAccessor) (Object) parent).rigstudio$getChildren();
            if (children == null || children.isEmpty()) {
                return;
            }
            for (Map.Entry<String, ModelPart> entry : children.entrySet()) {
                ModelPart child = entry.getValue();
                if (child == null || seen.containsKey(child)) {
                    continue;
                }
                addPart(rig, seen, entry.getKey(), depth, child);
                walkChildren(rig, seen, child, depth + 1, guard + 1);
            }
        } catch (Exception ignored) {
        }
    }

    private static String uniqueName(InspectedRig rig, String base) {
        String clean = (base == null || base.isBlank()) ? "part" : base.trim();
        if (!rig.byName.containsKey(clean) && !"root".equals(clean)) {
            return clean;
        }
        int suffix = 2;
        while (rig.byName.containsKey(clean + "_" + suffix)) {
            suffix++;
        }
        return clean + "_" + suffix;
    }
}
