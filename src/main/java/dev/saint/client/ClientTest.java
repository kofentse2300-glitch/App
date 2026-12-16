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
        stage2();
        then(5, () -> server(p -> {
            var s = p.server;
            LogManager.getLogger().info("CLIENTTEST done");
        }));
        then(5, () -> Minecraft.getInstance().stop());
    }


    private static final List<net.minecraft.world.entity.Entity> SHOW = new ArrayList<>();

    private static void spawnRow(ServerPlayer p, boolean people, int from, int to, double z) {
        ServerLevel l = p.server.getLevel(SaintFrontier.DIM);
        for (var e : SHOW) e.discard();
        SHOW.clear();
        if (people) {
            var races = dev.saint.entity.Race.values();
            for (int i = 0; i < races.length; i++) {
                double x = -10.5 + i * 3;
                var n = dev.saint.Director.spawnNpc(l, races[i], i % 3, dev.saint.entity.SfNpc.Role.RESIDENT, races[i].label, "", x, dev.saint.world.Sites.height((int) x, (int) z) + 1, z, false);
                n.setNoAi(true);
                n.setYRot(180);
                n.yBodyRot = 180;
                n.setYHeadRot(180);
                if (i == 3) n.setBark("The water sings tonight.", 4000);
                SHOW.add(n);
            }
        } else {
            var kinds = dev.saint.entity.Kind.values();
            for (int i = from; i < to; i++) {
                double x = -7.5 + (i - from) * 3;
                var m = dev.saint.entity.Ents.MON.get(kinds[i]).get().create(l);
                int y = dev.saint.world.Sites.height((int) x, (int) z) + 1;
                m.moveTo(x, y + (kinds[i].flying ? 1.5 : 0), z, 180, 0);
                m.setNoAi(true);
                m.setYHeadRot(180);
                l.addFreshEntity(m);
                SHOW.add(m);
            }
        }
    }

    private static void stage2() {
        int gz = 150;
        then(5, () -> server(p -> {
            p.setGameMode(GameType.SPECTATOR);
            spawnRow(p, true, 0, 0, gz);
        }));
        then(20, () -> {
        });
        view("20-races", 0, dev.saint.world.Sites.height(0, 136) + 3, 136, 0, dev.saint.world.Sites.height(0, gz) + 2, gz);
        then(5, () -> server(p -> spawnRow(p, false, 0, 6, gz)));
        view("21-monsters-a", 0, dev.saint.world.Sites.height(0, 138) + 3, 138, 0, dev.saint.world.Sites.height(0, gz) + 1.5, gz);
        then(5, () -> server(p -> spawnRow(p, false, 6, 12, gz)));
        view("22-monsters-b", 0, dev.saint.world.Sites.height(0, 138) + 3, 138, 0, dev.saint.world.Sites.height(0, gz) + 1.5, gz);
        then(5, () -> server(p -> {
            for (var e : SHOW) e.discard();
            SHOW.clear();
        }));
        // ---- the story engine ----
        then(10, () -> server(p -> {
            p.setGameMode(GameType.SURVIVAL);
            var l = p.server.getLevel(SaintFrontier.DIM);
            p.teleportTo(l, -134.5, dev.saint.world.Sites.height(-134, 122) + 1, 122.5, 0, 0);
        }));
        then(60, () -> check("first quest started automatically", p -> dev.saint.story.Journal.state(p, "c1_starfall") >= 0));
        then(5, () -> server(p -> dev.saint.story.Story.touchAltar(p)));
        then(10, () -> check("altar gives Star Steel", p -> dev.saint.story.Story.count(p, "saintfrontier:star_steel") == 1));
        then(5, () -> check("altar step moves the quest on", p -> dev.saint.story.Journal.state(p, "c1_starfall") == 1));
        then(5, () -> server(p -> {
            var l = p.server.getLevel(SaintFrontier.DIM);
            p.teleportTo(l, 0.5, dev.saint.world.Sites.height(0, 60) + 1, 60.5, 0, 0);
            dev.saint.story.Story.refresh(p);
        }));
        then(10, () -> check("walking to the capital completes the GO step", p -> dev.saint.story.Journal.state(p, "c1_starfall") == 2));
        then(5, () -> server(p -> {
            var l = p.server.getLevel(SaintFrontier.DIM);
            var n = dev.saint.Director.spawnNpc(l, dev.saint.entity.Race.HUMAN, 1, dev.saint.entity.SfNpc.Role.QUEST, "Elder Maren", "maren", p.getX() + 2, p.getY(), p.getZ(), false);
            n.setNoAi(true);
            dev.saint.story.Dialogues.open(p, n);
        }));
        then(40, () -> {
            boolean open = Minecraft.getInstance().screen instanceof DialogueScreen;
            LogManager.getLogger().info("CLIENTTEST check {} dialogue screen opens", open ? "PASS" : "FAIL");
        });
        then(30, () -> shot("23-dialogue"));
        for (int i = 0; i < 6; i++) then(8, () -> server(p -> dev.saint.story.Dialogues.choose(p, 0)));
        then(10, () -> check("finishing Maren's talk completes the quest", p -> dev.saint.story.Journal.state(p, "c1_starfall") == dev.saint.story.Journal.DONE));
        then(5, () -> check("quest reward gold arrives", p -> dev.saint.story.Story.count(p, "saintfrontier:gold_coin") >= 15));
        then(5, () -> check("next quest starts by itself", p -> dev.saint.story.Journal.state(p, "c1_audience") >= 0));
        then(5, () -> Minecraft.getInstance().setScreen(null));
        then(30, () -> {
            Minecraft.getInstance().options.hideGui = false;
            Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        });
        then(60, () -> shot("24-hud-tracker"));
        // puzzle: watch the pattern, then repeat it
        then(5, () -> server(p -> {
            var d = dev.saint.world.PuzzleSites.ALL.get("docks_tide");
            dev.saint.story.Puzzles.touch(p, d.pedestals().get(0));
        }));
        then(150, () -> {
        });
        for (int k = 0; k < 3; k++) {
            final int kk = k;
            then(6, () -> server(p -> {
                var d = dev.saint.world.PuzzleSites.ALL.get("docks_tide");
                dev.saint.story.Puzzles.touch(p, d.pedestals().get(d.order()[kk]));
            }));
        }
        then(10, () -> check("tide puzzle can be solved by repeating the pattern", p -> dev.saint.story.Puzzles.solved(p.server, "docks_tide")));
        // kill counting on the ghost-ship quest
        then(5, () -> server(p -> {
            for (String id : new String[]{"c1_audience", "c1_road", "c1_runes"}) dev.saint.story.Story.cheatComplete(p, dev.saint.story.Quests.ALL.get(id));
        }));
        then(10, () -> check("ghost ships quest is active", p -> dev.saint.story.Journal.state(p, "c1_ghosts") == 0));
        for (int i = 0; i < 8; i++) then(2, () -> server(p -> dev.saint.story.Story.onKill(p, "drowned_fishman")));
        then(10, () -> check("eight kills advance the quest", p -> dev.saint.story.Journal.state(p, "c1_ghosts") == 1));
        then(5, () -> check("waypoints unlock when entering kingdoms", p -> dev.saint.story.Journal.waypoint(p, "capital") && dev.saint.story.Journal.waypoint(p, "docks")));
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
        if (mc.screen != null && !(mc.screen instanceof net.minecraft.client.gui.screens.DeathScreen) && !(mc.screen instanceof DialogueScreen)) return;
        if (++elapsed < WAITS.get(step)) return;
        elapsed = 0;
        STEPS.get(step++).run();
    }
}
