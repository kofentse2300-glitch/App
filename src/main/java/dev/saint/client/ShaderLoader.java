package dev.saint.client;

import dev.saint.SaintFrontier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.resources.ResourceLocation;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Our own shader loader: picks a post-processing chain from the mod's assets and keeps it applied. */
public final class ShaderLoader {
    public record Preset(String name, ResourceLocation chain) {
    }

    public static final List<Preset> PRESETS = List.of(
            new Preset("Anime Cel", SaintFrontier.rl("shaders/post/anime.json")),
            new Preset("Dreamy Glow", SaintFrontier.rl("shaders/post/dream.json")),
            new Preset("Off", null));

    private static int current;
    private static final Set<String> broken = new HashSet<>();
    private static boolean applied;

    public static Preset current() {
        return PRESETS.get(current);
    }

    public static void cycle() {
        current = (current + 1) % PRESETS.size();
        applied = false;
        var mc = Minecraft.getInstance();
        if (current().chain() == null) mc.gameRenderer.shutdownEffect();
    }

    public static void select(int i) {
        current = Math.floorMod(i, PRESETS.size());
        applied = false;
        if (current().chain() == null) Minecraft.getInstance().gameRenderer.shutdownEffect();
    }

    public static void tick() {
        var mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Preset p = current();
        if (p.chain() == null) {
            if (applied) {
                mc.gameRenderer.shutdownEffect();
                applied = false;
            }
            return;
        }
        String id = p.chain().toString();
        if (broken.contains(id)) return;
        PostChain now = mc.gameRenderer.currentEffect();
        if (now != null && now.getName().equals(id)) return;
        mc.gameRenderer.loadEffect(p.chain());
        if (mc.gameRenderer.currentEffect() == null) broken.add(id);
        applied = true;
    }

    public static boolean working() {
        PostChain now = Minecraft.getInstance().gameRenderer.currentEffect();
        return now != null && current().chain() != null && now.getName().equals(current().chain().toString());
    }
}
