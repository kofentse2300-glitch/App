package dev.saint.client;

import dev.saint.SaintFrontier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.apache.logging.log4j.LogManager;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Used only by the build server: plays the mod, checks it and takes screenshots. */
final class ClientTest {
    private static final boolean ON = Boolean.getBoolean("saintfrontier.clienttest");
    private static final List<Runnable> STEPS = new ArrayList<>();
    private static final List<Integer> WAITS = new ArrayList<>();
    private static boolean created;
    private static int t, step, elapsed;

    private static void then(int delay, Runnable r) {
        STEPS.add(r);
        WAITS.add(delay);
    }

    private static void server(Consumer<ServerPlayer> what) {
        var s = Minecraft.getInstance().getSingleplayerServer();
        s.execute(() -> what.accept(s.getPlayerList().getPlayers().get(0)));
    }

    private static void check(String name, Predicate<ServerPlayer> test) {
        server(p -> LogManager.getLogger().info("CLIENTTEST check {} {}", test.test(p) ? "PASS" : "FAIL", name));
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> {});
        LogManager.getLogger().info("CLIENTTEST shot {}", name);
    }

    private static void look(double x, double y, double z, double tx, double ty, double tz) {
        double dx = tx - x, dy = ty - y, dz = tz - z;
        float yaw = (float) (Math.toDegrees(Math.atan2(-dx, dz)));
        float pitch = (float) (-Math.toDegrees(Math.atan2(dy, Math.sqrt(dx * dx + dz * dz))));
        server(p -> {
            ServerLevel l = p.server.getLevel(SaintFrontier.DIM);
            p.teleportTo(l, x, y, z, yaw, pitch);
        });
    }

    private static void view(String name, double x, double y, double z, double tx, double ty, double tz) {
        then(10, () -> look(x, y, z, tx, ty, tz));
        then(170, () -> look(x, y, z, tx, ty, tz));
        then(25, () -> shot(name));
    }

    private static void script() {
        then(60, () -> {
            Minecraft.getInstance().options.hideGui = false;
            server(p -> {
                p.serverLevel().setDayTime(5000);
                LogManager.getLogger().info("CLIENTTEST dimension {} at {}", p.level().dimension().location(), p.blockPosition());
            });
        });
        then(120, () -> check("arrived in the Saint Frontier", p -> p.level().dimension().equals(SaintFrontier.DIM)));
        then(5, () -> shot("00-arrival"));
        then(5, () -> server(p -> p.setGameMode(GameType.SPECTATOR)));
        then(5, () -> Minecraft.getInstance().options.hideGui = true);
        int D = 600;
        view("01-capital-front", 0, 100, 120, 0, 85, 0);
        then(5, () -> ShaderLoader.select(0));
        then(60, () -> LogManager.getLogger().info("CLIENTTEST check {} anime shader loaded", ShaderLoader.working() ? "PASS" : "FAIL"));
        then(5, () -> shot("01b-anime-shader"));
        then(5, () -> ShaderLoader.select(2));
        view("02-capital-town", 70, 125, 95, 0, 70, 20);
        view("03-throne-hall", 0, 76.5, 12, 0, 78, -18);
        view("04-docks-aerial", 0, 120, D - 140, 0, 66, D + 20);
        view("05-docks-island", 45, 90, D - 50, 0, 70, D + 20);
        view("06-lake-ships", 0, 100, D + 70, 0, 64, D + 215);
        view("07-peaks", 330, 190, 0, 450, 150, 0);
        view("08-peaks-summit", 570, 282, 45, 600, 252, 0);
        view("09-forest", -480, 125, 90, -600, 60, 0);
        view("10-world-tree", -566, 78, 22, -600, 75, 0);
        view("11-hell", 0, 112, -470, 0, 65, -600);
        view("12-old-hell", -170, 95, -640, -170, 65, -750);
        view("13-crater", -118, 85, 150, -150, 62, 120);
        view("14-ancient-city", 0, 16, D + 100, 0, 15, D + 170);
        view("15-kraken-domain", -170, 14, 700, -170, 10, 740);
        view("16-observatory", -380, 200, -380, -460, 155, -460);
        view("17-abyss", 400, 60, 400, 460, -5, 460);
        view("18-road", 0, 74, -100, 0, 70, -300);
        then(5, () -> server(p -> {
            var s = p.server;
            LogManager.getLogger().info("CLIENTTEST done");
        }));
        then(5, () -> Minecraft.getInstance().stop());
    }

    static void tick() {
        if (!ON) return;
        Minecraft mc = Minecraft.getInstance();
        if (!created) {
            if (mc.screen instanceof TitleScreen && mc.getOverlay() == null && ++t > 20) {
                created = true;
                GameRules rules = new GameRules();
                rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
                rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
                script();
                mc.createWorldOpenFlows().createFreshLevel("sftest",
                        new LevelSettings("sftest", GameType.SURVIVAL, false, Difficulty.EASY, true, rules, WorldDataConfiguration.DEFAULT),
                        new WorldOptions(1, false, false),
                        ra -> ra.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
            }
            return;
        }
        if (mc.player == null || mc.level == null || step >= STEPS.size()) return;
        if (mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen)) return;
        if (++elapsed < WAITS.get(step)) return;
        elapsed = 0;
        STEPS.get(step++).run();
    }
}
