package com.animeshaders.client;

import com.animeshaders.AnimeConfig;
import com.animeshaders.AnimeShaders;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraftforge.fml.loading.FMLPaths;

import javax.annotation.Nullable;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.function.Predicate;
import java.util.stream.Stream;

/**
 * The Anime Shaders pack loader.
 *
 * Discovers shader packs (folders or .zip files) in {@code <gamedir>/animeshaders/}, and acts as the
 * resource manager the post-processing chain is loaded from: files in the {@code animeshaders}
 * namespace come from the active pack, everything else (e.g. vanilla's blit program) falls through
 * to the normal game resources. A pack is valid when it contains {@code shaders/post/anime.json}.
 */
public final class AnimeShaderLoader implements ResourceManager {
    public static final AnimeShaderLoader INSTANCE = new AnimeShaderLoader();
    public static final String BUILTIN = "built-in";
    public static final String ENTRY = "shaders/post/anime.json";
    private static final String[] TEMPLATE_FILES = {
            "shaders/post/anime.json", "shaders/program/anime.json",
            "shaders/program/anime.vsh", "shaders/program/anime.fsh"
    };

    public record Pack(String id, String display, @Nullable Path root, @Nullable FileSystem fs) {}

    private final List<Pack> packs = new ArrayList<>();
    private Pack active;
    private PackResources source;

    private AnimeShaderLoader() {}

    public List<Pack> packs() { return packs; }

    public Pack active() { return active; }

    private ResourceManager vanilla() { return Minecraft.getInstance().getResourceManager(); }

    // ------------------------------------------------------------------ discovery

    public void scan() {
        closeFileSystems();
        packs.clear();
        source = null;
        packs.add(new Pack(BUILTIN, "Anime (built-in)", null, null));

        Path dir = FMLPaths.GAMEDIR.get().resolve("animeshaders");
        try {
            Files.createDirectories(dir);
            exportTemplate(dir.resolve("anime-template"));
            try (Stream<Path> s = Files.list(dir)) {
                for (Path p : (Iterable<Path>) s.sorted()::iterator) {
                    String name = p.getFileName().toString();
                    if (Files.isDirectory(p)) {
                        Path root = p.toAbsolutePath().normalize();
                        if (Files.isRegularFile(root.resolve(ENTRY))) {
                            packs.add(new Pack(name, name, root, null));
                        }
                    } else if (name.toLowerCase(Locale.ROOT).endsWith(".zip")) {
                        try {
                            FileSystem fs = FileSystems.newFileSystem(p);
                            Path root = fs.getPath("/");
                            if (Files.isRegularFile(root.resolve(ENTRY))) {
                                packs.add(new Pack(name, name, root, fs));
                            } else {
                                fs.close();
                            }
                        } catch (Exception e) {
                            AnimeShaders.LOGGER.warn("Could not open shader pack zip {}: {}", name, e.toString());
                        }
                    }
                }
            }
        } catch (IOException e) {
            AnimeShaders.LOGGER.warn("Could not scan shader pack folder: {}", e.toString());
        }

        String wanted = AnimeConfig.ACTIVE_PACK.get();
        active = packs.get(0);
        for (Pack p : packs) {
            if (p.id().equals(wanted)) { active = p; break; }
        }
        AnimeShaders.LOGGER.info("Anime shader loader: {} pack(s) found, active = {}", packs.size(), active.id());
    }

    public void setActive(Pack pack) {
        active = pack;
        AnimeConfig.ACTIVE_PACK.set(pack.id());
    }

    public Pack next() {
        int i = Math.max(0, packs.indexOf(active));
        return packs.get((i + 1) % packs.size());
    }

    private void closeFileSystems() {
        for (Pack p : packs) {
            if (p.fs() != null) {
                try { p.fs().close(); } catch (IOException ignored) {}
            }
        }
    }

    /** Copies the built-in pack to a folder once, as an editable starting point for pack authors. */
    private void exportTemplate(Path target) {
        if (Files.exists(target)) return;
        try {
            for (String f : TEMPLATE_FILES) {
                Optional<Resource> r = vanilla().getResource(new ResourceLocation(AnimeShaders.MODID, f));
                if (r.isEmpty()) continue;
                Path out = target.resolve(f);
                Files.createDirectories(out.getParent());
                try (InputStream in = r.get().open()) {
                    Files.copy(in, out);
                }
            }
        } catch (IOException e) {
            AnimeShaders.LOGGER.warn("Could not export template pack: {}", e.toString());
        }
    }

    // ------------------------------------------------------------------ resource lookup

    private PackResources source() {
        if (source == null) {
            source = vanilla().getResource(new ResourceLocation(AnimeShaders.MODID, ENTRY))
                    .map(Resource::source).orElse(null);
        }
        return source;
    }

    @Override
    public Optional<Resource> getResource(ResourceLocation id) {
        Pack p = active;
        if (p != null && p.root() != null && id.getNamespace().equals(AnimeShaders.MODID)) {
            Path root = p.root();
            Path file = root.resolve(id.getPath()).normalize();
            if (file.startsWith(root) && Files.isRegularFile(file)) {
                return Optional.of(new Resource(source(), () -> Files.newInputStream(file)));
            }
        }
        return vanilla().getResource(id);
    }

    @Override public Set<String> getNamespaces() { return vanilla().getNamespaces(); }

    @Override public List<Resource> getResourceStack(ResourceLocation id) { return vanilla().getResourceStack(id); }

    @Override public Map<ResourceLocation, Resource> listResources(String path, Predicate<ResourceLocation> filter) {
        return vanilla().listResources(path, filter);
    }

    @Override public Map<ResourceLocation, List<Resource>> listResourceStacks(String path, Predicate<ResourceLocation> filter) {
        return vanilla().listResourceStacks(path, filter);
    }

    @Override public Stream<PackResources> listPacks() { return vanilla().listPacks(); }
}
