package dev.regen.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.resources.ResourceLocation;

import java.util.*;

/** The shape of any mob, looked up by name so it works for every creature that follows the game's naming. */
final class Models {
    /** A model tree plus the path of every part in it, such as "/bone/body/head". */
    record Tree(ModelPart root, List<String> paths) {
        ModelPart at(String path) {
            ModelPart p = root;
            for (String step : path.split("/")) if (!step.isEmpty()) p = p.getChild(step);
            return p;
        }
    }

    private static final Map<String, Optional<Tree>> TREES = new HashMap<>();

    static Tree tree(String type) {
        return TREES.computeIfAbsent(type, k -> {
            ResourceLocation id = new ResourceLocation(k);
            String name = switch (id.getPath()) {
                case "tropical_fish" -> "tropical_fish_small";
                case "pufferfish" -> "pufferfish_big";
                default -> id.getPath();
            };
            try {
                ModelPart root = Minecraft.getInstance().getEntityModels()
                        .bakeLayer(new ModelLayerLocation(new ResourceLocation(id.getNamespace(), name), "main"));
                Set<String> paths = new LinkedHashSet<>();
                root.visit(new PoseStack(), (pose, path, index, cube) -> {
                    for (int i = path.indexOf('/', 1); i > 0; i = path.indexOf('/', i + 1)) paths.add(path.substring(0, i));
                    if (!path.isEmpty()) paths.add(path);
                });
                return Optional.of(new Tree(root, new ArrayList<>(paths)));
            } catch (IllegalArgumentException e) {
                return Optional.empty();
            }
        }).orElse(null);
    }

    /** What kind of body part a name describes, or null for trunk pieces. */
    static String kind(String name) {
        if (name.contains("leg") || name.contains("foot") || name.contains("haunch")) return "leg";
        if (name.contains("arm")) return "arm";
        if (name.contains("wing") || name.contains("fin") || name.contains("tentacle")) return "wing";
        if (name.contains("tail")) return "tail";
        if (name.contains("head") || name.equals("hat") || name.contains("nose") || name.contains("jaw") || name.contains("mouth")
                || name.contains("ear") || name.contains("horn") || name.contains("skull")) return "head";
        return null;
    }

    static float scale(String type) {
        return switch (new ResourceLocation(type).getPath()) {
            case "ghast" -> 4.5f;
            case "giant" -> 6;
            case "elder_guardian" -> 2.35f;
            case "wither" -> 2;
            case "wither_skeleton" -> 1.2f;
            case "husk", "horse" -> 1.0625f;
            case "cave_spider" -> 0.7f;
            case "bat" -> 0.35f;
            case "villager", "witch", "evoker", "pillager", "vindicator", "wandering_trader", "illusioner" -> 0.9375f;
            default -> 1;
        };
    }
}
