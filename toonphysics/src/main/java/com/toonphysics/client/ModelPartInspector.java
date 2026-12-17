package com.toonphysics.client;

import com.toonphysics.mixin.client.ModelPartAccessor;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.client.model.geom.ModelPart;

import java.lang.reflect.Field;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Discovers named ModelParts on any vanilla or modded EntityModel and snapshots/restores
 * their transforms safely around renderToBuffer so shared model instances never bleed.
 */
public final class ModelPartInspector {
    private static final Map<Class<?>, List<Field>> FIELD_CACHE = new ConcurrentHashMap<>();
    private static final ThreadLocal<Deque<List<SavedPart>>> SNAPSHOT_STACK =
            ThreadLocal.withInitial(ArrayDeque::new);

    public static final class SavedPart {
        final ModelPart part;
        final float x, y, z, xRot, yRot, zRot, xScale, yScale, zScale;
        final boolean visible;

        SavedPart(ModelPart p) {
            this.part = p;
            this.x = p.x; this.y = p.y; this.z = p.z;
            this.xRot = p.xRot; this.yRot = p.yRot; this.zRot = p.zRot;
            this.xScale = p.xScale; this.yScale = p.yScale; this.zScale = p.zScale;
            this.visible = p.visible;
        }

        void restore() {
            part.x = x; part.y = y; part.z = z;
            part.xRot = xRot; part.yRot = yRot; part.zRot = zRot;
            part.xScale = xScale; part.yScale = yScale; part.zScale = zScale;
            part.visible = visible;
        }
    }

    private ModelPartInspector() {}

    public static Map<String, ModelPart> collectParts(EntityModel<?> model) {
        Map<String, ModelPart> out = new LinkedHashMap<>();
        if (model instanceof HumanoidModel<?> hm) {
            put(out, "head", hm.head);
            put(out, "hat", hm.hat);
            put(out, "body", hm.body);
            put(out, "right_arm", hm.rightArm);
            put(out, "left_arm", hm.leftArm);
            put(out, "right_leg", hm.rightLeg);
            put(out, "left_leg", hm.leftLeg);
            if (model instanceof PlayerModel<?> pm) {
                put(out, "jacket", pm.jacket);
                put(out, "right_sleeve", pm.rightSleeve);
                put(out, "left_sleeve", pm.leftSleeve);
                put(out, "right_pants", pm.rightPants);
                put(out, "left_pants", pm.leftPants);
            }
        }
        if (model instanceof HierarchicalModel<?> hier) {
            try {
                ModelPart root = hier.root();
                walkChildren(root, out, 0);
            } catch (Exception ignored) {}
        }
        // Reflective fallback for AgeableListModel, QuadrupedModel, etc. (works on official & SRG names)
        List<Field> fields = FIELD_CACHE.computeIfAbsent(model.getClass(), ModelPartInspector::scanFields);
        int idx = 0;
        for (Field f : fields) {
            try {
                Object val = f.get(model);
                if (val instanceof ModelPart mp) {
                    if (!containsIdentity(out, mp)) {
                        String name = sanitizeFieldName(f.getName(), idx++);
                        put(out, name, mp);
                    }
                    walkChildren(mp, out, 0);
                }
            } catch (Exception ignored) {}
        }
        return out;
    }

    private static void walkChildren(ModelPart part, Map<String, ModelPart> out, int depth) {
        if (part == null || depth > 5) return;
        try {
            Map<String, ModelPart> kids = ((ModelPartAccessor) (Object) part).toonphysics$getChildren();
            if (kids == null) return;
            for (Map.Entry<String, ModelPart> e : kids.entrySet()) {
                if (e.getValue() != null && !containsIdentity(out, e.getValue())) {
                    String key = e.getKey().toLowerCase();
                    if (!out.containsKey(key)) {
                        out.put(key, e.getValue());
                    }
                }
                walkChildren(e.getValue(), out, depth + 1);
            }
        } catch (Exception ignored) {}
    }

    private static boolean containsIdentity(Map<String, ModelPart> map, ModelPart target) {
        for (ModelPart mp : map.values()) {
            if (mp == target) return true;
        }
        return false;
    }

    private static void put(Map<String, ModelPart> map, String key, ModelPart mp) {
        if (mp != null && !map.containsKey(key)) map.put(key, mp);
    }

    private static String sanitizeFieldName(String raw, int idx) {
        if (raw.startsWith("f_")) {
            return "part_" + idx;
        }
        return raw.replaceAll("([a-z])([A-Z])", "$1_$2").toLowerCase();
    }

    private static List<Field> scanFields(Class<?> cls) {
        List<Field> found = new ArrayList<>();
        Class<?> cur = cls;
        while (cur != null && cur != Object.class) {
            for (Field f : cur.getDeclaredFields()) {
                if (ModelPart.class.isAssignableFrom(f.getType())) {
                    try {
                        f.setAccessible(true);
                        found.add(f);
                    } catch (Exception ignored) {}
                }
            }
            cur = cur.getSuperclass();
        }
        return found;
    }

    public static void pushSnapshot(Map<String, ModelPart> parts) {
        IdentityHashMap<ModelPart, Boolean> seen = new IdentityHashMap<>();
        List<SavedPart> list = new ArrayList<>(parts.size());
        for (ModelPart mp : parts.values()) {
            if (mp != null && seen.putIfAbsent(mp, Boolean.TRUE) == null) {
                list.add(new SavedPart(mp));
            }
        }
        SNAPSHOT_STACK.get().push(list);
    }

    public static void popSnapshot() {
        Deque<List<SavedPart>> stack = SNAPSHOT_STACK.get();
        if (stack.isEmpty()) return;
        List<SavedPart> list = stack.pop();
        for (int i = list.size() - 1; i >= 0; i--) {
            list.get(i).restore();
        }
    }
}
