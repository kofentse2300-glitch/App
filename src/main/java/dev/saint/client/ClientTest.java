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
        then(5, () -> ShaderLoader.select(0));
        then(60, () -> LogManager.getLogger().info("CLIENTTEST check {} anime shader loaded", ShaderLoader.working() ? "PASS" : "FAIL"));
        then(5, () -> shot("01b-anime-shader"));
        then(5, () -> ShaderLoader.select(2));
        view("18-road", 0, 74, -100, 0, 70, -300);
        stage2();
        stage3();
        stage4();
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
        then(5, () -> server(p -> spawnRow(p, false, 0, 6, gz)));
        then(5, () -> server(p -> spawnRow(p, false, 6, 12, gz)));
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
    }


    // ---------------------------------------------------------------- stage 3: combat and movement
    private static java.util.UUID foeId, skyId;
    private static double gx, gy, gz;
    private static double[] mark = new double[3];

    private static dev.saint.entity.SfMonster mon(ServerPlayer p, java.util.UUID id) {
        return (dev.saint.entity.SfMonster) p.serverLevel().getEntity(id);
    }

    private static void cl(String name, java.util.function.BooleanSupplier test) {
        LogManager.getLogger().info("CLIENTTEST check {} {}", test.getAsBoolean() ? "PASS" : "FAIL", name);
    }

    private static void act(int kind) {
        server(p -> dev.saint.combat.Combat.act(p, kind));
    }

    private static void stage3() {
        var C = dev.saint.combat.Combat.class;
        then(5, () -> server(p -> {
            ServerLevel l = p.server.getLevel(SaintFrontier.DIM);
            gx = 6.5;
            gz = -150.5;
            gy = dev.saint.world.Sites.height((int) gx, (int) gz) + 1;
            p.teleportTo(l, gx, gy, gz, 180, 8);
            p.getInventory().clearContent();
            p.getInventory().setItem(0, new net.minecraft.world.item.ItemStack(dev.saint.Reg.STAR_STEEL.get()));
            p.getInventory().selected = 0;
            p.setItemInHand(net.minecraft.world.InteractionHand.OFF_HAND, new net.minecraft.world.item.ItemStack(dev.saint.Reg.WIND_GLIDER.get()));
            for (String f : new String[]{"form_oni_fury", "form_sea_beast", "form_dragon_born"}) dev.saint.story.Journal.setFlag(p, f);
            p.setHealth(20);
            var tank = dev.saint.entity.Ents.MON.get(dev.saint.entity.Kind.STONE_GOLEM).get().create(l);
            tank.moveTo(gx, gy, gz - 6, 0, 0);
            tank.setNoAi(true);
            tank.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(600);
            tank.setHealth(600);
            l.addFreshEntity(tank);
            foeId = tank.getUUID();
            var sky = dev.saint.entity.Ents.MON.get(dev.saint.entity.Kind.HAUNT).get().create(l);
            sky.moveTo(gx + 3, gy + 26, gz - 9, 0, 0);
            sky.setNoAi(true);
            sky.setNoGravity(true);
            sky.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(600);
            sky.setHealth(600);
            l.addFreshEntity(sky);
            skyId = sky.getUUID();
        }));
        then(30, () -> {
            var mc = Minecraft.getInstance();
            mc.options.hideGui = false;
            mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK);
        });
        then(40, () -> shot("30-sword-stance"));
        // a four hit combo
        for (int i = 0; i < 4; i++) {
            then(7, () -> act(dev.saint.combat.Combat.A_ATTACK));
            if (i == 1) then(3, () -> shot("31-slash"));
        }
        then(25, () -> check("the four hit combo hurts the target", p -> mon(p, foeId).getHealth() < 600));
        then(1, () -> check("the combo has wrapped round to the first hit", p -> dev.saint.combat.Combat.ps(p).combo == 0));
        then(40, () -> act(dev.saint.combat.Combat.A_ATTACK));
        then(3, () -> check("the combo reset after a pause", p -> dev.saint.combat.Combat.ps(p).combo == 1));
        then(30, () -> server(p -> mark[0] = mon(p, foeId).getHealth()));
        then(2, () -> act(dev.saint.combat.Combat.A_RUSH));
        then(2, () -> shot("32-comet-rush"));
        then(20, () -> check("Comet Rush hits the target", p -> mon(p, foeId).getHealth() < mark[0]));
        then(2, () -> check("Comet Rush goes on cooldown", p -> dev.saint.combat.Combat.ps(p).cd[0] > dev.saint.combat.Combat.now));
        then(5, () -> server(p -> {
            ServerLevel l = p.server.getLevel(SaintFrontier.DIM);
            p.teleportTo(l, gx, gy, gz, 180, 8);
            p.setDeltaMovement(0, 0, 0);
            mark[0] = mon(p, foeId).getHealth();
        }));
        then(4, () -> act(dev.saint.combat.Combat.A_STARFALL));
        then(8, () -> shot("33-starfall"));
        then(25, () -> check("Starfall Burst hits the target", p -> mon(p, foeId).getHealth() < mark[0]));
        then(2, () -> server(p -> mark[0] = mon(p, foeId).getHealth()));
        then(2, () -> act(dev.saint.combat.Combat.A_VOLLEY));
        then(10, () -> shot("34-volley"));
        then(25, () -> check("Crescent Volley hits the target", p -> mon(p, foeId).getHealth() < mark[0]));
        // the ultimate, with a monster hovering 26 blocks up
        then(5, () -> server(p -> mark[1] = mon(p, skyId).getY()));
        then(2, () -> act(dev.saint.combat.Combat.A_SPIRES));
        then(14, () -> shot("35-spire-charge"));
        then(22, () -> shot("36-spires"));
        then(8, () -> shot("37-spires-impale"));
        then(6, () -> check("the sky monster was pulled down", p -> mon(p, skyId).getY() < mark[1] - 15));
        then(1, () -> check("spires stand where the monsters were", p -> !p.serverLevel().getEntitiesOfClass(dev.saint.entity.SpireEntity.class, p.getBoundingBox().inflate(40)).isEmpty()));
        then(1, () -> check("impaled monsters bleed", p -> mon(p, foeId).hasEffect(dev.saint.Reg.BLEED.get()) || mon(p, skyId).hasEffect(dev.saint.Reg.BLEED.get())));
        then(1, () -> check("the ultimate is on cooldown", p -> dev.saint.combat.Combat.ps(p).cd[3] > dev.saint.combat.Combat.now));
        then(40, () -> shot("38-hud-cooldowns"));
        // transformations
        for (int f = 1; f <= 3; f++) {
            final int ff = f;
            then(60, () -> act(dev.saint.combat.Combat.A_FORM));
            then(4, () -> check("press C: form " + ff, p -> dev.saint.combat.Combat.ps(p).form == ff));
            then(34, () -> shot("4" + ff + "-form-" + ff + "-back"));
            then(2, () -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
            then(6, () -> shot("4" + ff + "-form-" + ff + "-front"));
            then(2, () -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_BACK));
        }
        then(20, () -> check("dragon form can fly", p -> p.getAbilities().mayfly));
        then(5, () -> act(dev.saint.combat.Combat.A_FORM));
        then(5, () -> check("press C again: back to human", p -> dev.saint.combat.Combat.ps(p).form == 0 && !p.getAbilities().mayfly));
        // sneak never crouches, and dashes 3.5 blocks
        then(10, () -> server(p -> {
            ServerLevel l = p.server.getLevel(SaintFrontier.DIM);
            // the middle of the road is clear of trees
            p.teleportTo(l, 0.5, dev.saint.world.Sites.height(0, (int) gz) + 1, gz + 4, 180, 5);
            p.setDeltaMovement(0, 0, 0);
        }));
        then(30, () -> {
            var mc = Minecraft.getInstance();
            mc.options.keyShift.setDown(true);
        });
        then(6, () -> cl("holding sneak does not crouch", () -> !Minecraft.getInstance().player.isCrouching()));
        then(1, () -> {
            var pl = Minecraft.getInstance().player;
            mark[0] = pl.getX();
            mark[1] = pl.getZ();
            ClientCombat.dash(pl);
        });
        then(3, () -> shot("50-dash"));
        then(10, () -> cl("the dash covers about 3.5 blocks", () -> {
            var pl = Minecraft.getInstance().player;
            double d = Math.hypot(pl.getX() - mark[0], pl.getZ() - mark[1]);
            LogManager.getLogger().info("CLIENTTEST dash distance {}", d);
            return d > 2.8 && d < 4.2;
        }));
        then(1, () -> Minecraft.getInstance().options.keyShift.setDown(false));
        // wall climbing
        then(5, () -> server(p -> {
            ServerLevel l = p.server.getLevel(SaintFrontier.DIM);
            for (int x = -3; x <= 3; x++)
                for (int y = 0; y < 24; y++) l.setBlockAndUpdate(new net.minecraft.core.BlockPos((int) Math.floor(gx) + x, (int) gy + y, (int) Math.floor(gz) + 8), net.minecraft.world.level.block.Blocks.STONE_BRICKS.defaultBlockState());
            p.teleportTo(l, Math.floor(gx) + 0.5, gy, Math.floor(gz) + 7.5, 0, 0);
            p.setDeltaMovement(0, 0, 0);
            p.setHealth(20);
        }));
        then(20, () -> {
            var o = Minecraft.getInstance().options;
            o.keyUp.setDown(true);
            o.keyJump.setDown(true);
        });
        then(15, () -> cl("walking into a wall while jumping starts a climb", () -> ClientCombat.climbing));
        then(5, () -> Minecraft.getInstance().options.keyJump.setDown(false));
        then(30, () -> shot("51-climb"));
        then(20, () -> cl("the climb gains height", () -> Minecraft.getInstance().player.getY() > gy + 4));
        then(1, () -> cl("climbing spends stamina", () -> ClientCombat.stamina < 90));
        then(1, () -> check("the server knows the player is climbing", p -> dev.saint.combat.Combat.ps(p).climbing));
        then(2, () -> Minecraft.getInstance().options.keyJump.setDown(true));
        then(2, () -> {
            Minecraft.getInstance().options.keyJump.setDown(false);
            Minecraft.getInstance().options.keyUp.setDown(false);
        });
        then(70, () -> check("falling after a climb does no damage", p -> p.getHealth() >= 20 && p.onGround()));
        // gliding
        then(5, () -> server(p -> {
            ServerLevel l = p.server.getLevel(SaintFrontier.DIM);
            p.teleportTo(l, gx, gy + 70, gz + 20, 180, 12);
            p.setDeltaMovement(0, 0, 0);
            p.fallDistance = 0;
        }));
        then(6, () -> {
            var pl = Minecraft.getInstance().player;
            mark[0] = pl.getX();
            mark[1] = pl.getY();
            mark[2] = pl.getZ();
            ClientCombat.test = true;
        });
        then(30, () -> shot("52-glide"));
        then(30, () -> cl("gliding is on", () -> ClientCombat.gliding));
        then(1, () -> cl("the glider carries you far and drops you slowly", () -> {
            var pl = Minecraft.getInstance().player;
            double dist = Math.hypot(pl.getX() - mark[0], pl.getZ() - mark[2]);
            double drop = mark[1] - pl.getY();
            LogManager.getLogger().info("CLIENTTEST glide distance {} drop {}", dist, drop);
            return dist > 14 && drop < 18;
        }));
        then(2, () -> ClientCombat.test = false);
        then(2, () -> server(p -> {
            ServerLevel l = p.server.getLevel(SaintFrontier.DIM);
            p.teleportTo(l, gx, gy, gz + 3, 180, 0);
            p.fallDistance = 0;
            p.setDeltaMovement(0, 0, 0);
        }));
        then(20, () -> Minecraft.getInstance().options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
        then(30, () -> shot("53-first-person-sword"));
    }

    private static net.minecraft.world.phys.Vec3 camA = net.minecraft.world.phys.Vec3.ZERO;

    private static void cl(String name, boolean ok) {
        LogManager.getLogger().info("CLIENTTEST check {} {}", ok ? "PASS" : "FAIL", name);
    }

    private static void skipCut() {
        server(p -> dev.saint.cut.Cuts.skip(p));
        CutClient.stop();
    }

    private static void tele(double x, double y, double z) {
        server(p -> p.teleportTo(p.server.getLevel(SaintFrontier.DIM), x, y, z, 180, 5));
    }

    /** walks a quest forward with the testing cheat until the step it waits on is the given flag */
    private static void toFlagStep(ServerPlayer p, String quest, String flag) {
        var q = dev.saint.story.Quests.ALL.get(quest);
        int guard = 0;
        while (guard++ < 12) {
            var st = dev.saint.story.Story.current(p, q);
            if (st == null || (st.type() == dev.saint.story.Quests.Type.FLAG && flag.equals(st.arg()))) return;
            if (st.type() == dev.saint.story.Quests.Type.FLAG) dev.saint.story.Journal.setFlag(p, st.arg());
            dev.saint.story.Story.completeStep(p, q);
        }
    }

    private static void bossRound(dev.saint.entity.Kind k, double y, boolean fly) {
        then(5, () -> server(p -> {
            var l = p.server.getLevel(SaintFrontier.DIM);
            for (var e : l.getEntitiesOfClass(dev.saint.entity.SfMonster.class, p.getBoundingBox().inflate(300))) e.discard();
            p.teleportTo(l, 0.5, dev.saint.world.Sites.height(0, -150) + 1, -150.5, 0, 8);
            double bz = -184.5;
            var m = dev.saint.boss.Bosses.spawn(l, k, new net.minecraft.world.phys.Vec3(0.5, dev.saint.world.Sites.height(0, -185) + 1 + (fly ? 6 : 0), bz), 1, 1.0);
            dev.saint.boss.Bosses.debugAll(m);
        }));
        then(70, () -> shot("5" + k.ordinal() + "-" + k.id() + "-intro"));
        then(40, () -> {
            skipCut();
        });
        then(60, () -> {
            server(p -> p.teleportTo(p.server.getLevel(SaintFrontier.DIM), 0.5, dev.saint.world.Sites.height(0, -150) + 1, -150.5, 180, 6));
            shot("5" + k.ordinal() + "-" + k.id() + "-fight-a");
        });
        then(50, () -> shot("5" + k.ordinal() + "-" + k.id() + "-fight-b"));
        then(60, () -> shot("5" + k.ordinal() + "-" + k.id() + "-fight-c"));
        then(70, () -> shot("5" + k.ordinal() + "-" + k.id() + "-fight-d"));
        then(30, () -> check(k.id() + " boss bar exists", p -> {
            for (var e : p.serverLevel().getEntitiesOfClass(dev.saint.entity.SfMonster.class, p.getBoundingBox().inflate(300)))
                if (e.kind() == k && e.boss != null && e.isAlive()) return true;
            return false;
        }));
    }

    private static void stage4() {
        var S = dev.saint.world.Sites.class;
        // ---- wind, the pure numbers ----
        then(5, () -> {
            boolean ok = true;
            for (int i = 0; i < 4000; i += 37) {
                double s = dev.saint.Wind.strength(i);
                if (!(s >= 0.05 && s <= 1.5)) ok = false;
            }
            cl("wind strength stays in range", ok);
            cl("peaks have updrafts", dev.saint.Wind.updraft(dev.saint.world.Sites.PEAK_CENTRE[0] - 20, 150, 0) > 0.03);
        });
        // ---- the intro cutscene, at the crater ----
        then(5, () -> server(p -> {
            var l = p.server.getLevel(SaintFrontier.DIM);
            for (var e : l.getEntitiesOfClass(dev.saint.entity.SfMonster.class, p.getBoundingBox().inflate(300))) e.discard();
            p.setGameMode(GameType.SURVIVAL);
            p.setInvulnerable(true);
            p.setHealth(20);
            p.teleportTo(l, -134.5, dev.saint.world.Sites.height(-134, 122) + 1, 122.5, 0, 0);
        }));
        then(60, () -> {
            Minecraft.getInstance().options.hideGui = false;
        });
        then(5, () -> server(p -> dev.saint.cut.Cuts.intro(p)));
        then(30, () -> {
            cl("cutscene starts and locks the player", CutClient.frozen());
            camA = CutClient.lastCam;
            shot("40-intro-a");
        });
        then(55, () -> shot("41-intro-meteor"));
        then(45, () -> {
            cl("camera flies along its path", CutClient.lastCam.distanceTo(camA) > 4);
            shot("42-intro-b");
        });
        then(50, () -> shot("43-intro-title"));
        then(50, () -> skipCut());
        then(15, () -> check("skipping ends the cutscene", p -> !dev.saint.cut.Cuts.busy(p)));
        then(5, () -> {
            cl("cutscene state cleared on the client", !CutClient.active());
        });
        // ---- kingdom title and the minimap ----
        then(5, () -> server(p -> dev.saint.cut.Cuts.title(p, "The Salty Docks", "Where fishmen and merfolk feed the realm")));
        then(30, () -> shot("44-kingdom-title"));
        then(120, () -> {
            cl("minimap paints land", Minimap.painted > 500);
            shot("45-minimap");
        });
        then(5, () -> server(p -> dev.saint.cut.Cuts.kingdom(p, dev.saint.world.Sites.Region.SAINT)));
        then(40, () -> shot("46-kingdom-flyin-a"));
        then(80, () -> shot("47-kingdom-flyin-b"));
        then(10, () -> skipCut());
        // ---- the throne audience ----
        then(10, () -> server(p -> {
            p.teleportTo(p.server.getLevel(SaintFrontier.DIM), 0.5, 77, -6.5, 180, 0);
            dev.saint.cut.Cuts.saint(p);
        }));
        then(60, () -> shot("48-saint-audience-a"));
        then(60, () -> shot("49-saint-audience-b"));
        then(10, () -> skipCut());
        // ---- the five regular bosses ----
        bossRound(dev.saint.entity.Kind.GLACIERFANG, 0, false);
        bossRound(dev.saint.entity.Kind.HEARTWOOD_WRAITH, 0, false);
        bossRound(dev.saint.entity.Kind.OLD_ONI_WARLORD, 0, false);
        bossRound(dev.saint.entity.Kind.ELDRITCH_WATCHER, 0, true);
        bossRound(dev.saint.entity.Kind.VOID_HERALD, 0, false);
        // ---- the Kraken, start to finish ----
        then(5, () -> server(p -> {
            var l = p.server.getLevel(SaintFrontier.DIM);
            for (var e : l.getEntitiesOfClass(dev.saint.entity.SfMonster.class, p.getBoundingBox().inflate(300))) e.discard();
            // bring the story up to the Kraken
            String at = "c1_starfall";
            outer:
            while (!at.equals("c1_kraken")) {
                var q = dev.saint.story.Quests.ALL.get(at);
                if (!dev.saint.story.Story.done(p, at)) dev.saint.story.Story.cheatComplete(p, q);
                for (var n : dev.saint.story.Quests.ALL.values()) {
                    if (!n.side && at.equals(n.after)) {
                        at = n.id;
                        continue outer;
                    }
                }
                break;
            }
            p.getInventory().setItem(1, new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.OAK_BOAT));
            p.teleportTo(l, 0.5, dev.saint.world.Sites.SEA + 2, dev.saint.world.Sites.D + 215.5, 0, 5);
        }));
        then(60, () -> check("the Kraken quest is waiting on the boss", p -> {
            var st = dev.saint.story.Story.current(p, dev.saint.story.Quests.ALL.get("c1_kraken"));
            return st != null && "boss_kraken_1".equals(st.arg());
        }));
        then(5, () -> server(p -> dev.saint.boss.Bosses.arenas(p)));
        then(60, () -> shot("60-kraken-intro"));
        then(40, () -> skipCut());
        then(40, () -> shot("61-kraken-stage1"));
        then(5, () -> check("walking into the lake arena spawns the Kraken", p -> {
            for (var e : p.serverLevel().getEntitiesOfClass(dev.saint.entity.SfMonster.class, p.getBoundingBox().inflate(300)))
                if (e.kind() == dev.saint.entity.Kind.KRAKEN) return true;
            return false;
        }));
        then(5, () -> server(p -> {
            p.setInvulnerable(true);
            for (var e : p.serverLevel().getEntitiesOfClass(dev.saint.entity.SfMonster.class, p.getBoundingBox().inflate(300)))
                if (e.kind() == dev.saint.entity.Kind.KRAKEN) e.setHealth(e.getMaxHealth() * 0.5f);
        }));
        then(50, () -> shot("62-kraken-drag"));
        then(40, () -> skipCut());
        then(30, () -> check("the Kraken drags you into its domain", p -> p.getY() < 20 && dev.saint.world.Sites.dist(p.getX(), p.getZ(), dev.saint.world.Sites.KRAKEN_DOMAIN[0], dev.saint.world.Sites.KRAKEN_DOMAIN[1]) < 40));
        then(5, () -> check("stage one sets its flag", p -> dev.saint.story.Journal.flag(p, "boss_kraken_1")));
        then(40, () -> shot("63-kraken-domain"));
        then(5, () -> server(p -> {
            toFlagStep(p, "c1_kraken", "boss_kraken_2");
            dev.saint.boss.Bosses.arenas(p);
        }));
        then(50, () -> shot("64-kraken-stage2-intro"));
        then(40, () -> skipCut());
        then(40, () -> shot("65-kraken-stage2"));
        then(5, () -> server(p -> {
            for (var e : p.serverLevel().getEntitiesOfClass(dev.saint.entity.SfMonster.class, p.getBoundingBox().inflate(300)))
                if (e.kind() == dev.saint.entity.Kind.KRAKEN) e.setHealth(e.getMaxHealth() * 0.1f);
        }));
        then(50, () -> shot("66-kraken-defeat"));
        then(40, () -> skipCut());
        then(40, () -> skipCut());
        then(20, () -> check("you fall into the ancient city", p -> p.getY() < 30 && dev.saint.world.Sites.dist(p.getX(), p.getZ(), dev.saint.world.Sites.ANCIENT_CITY[0], dev.saint.world.Sites.ANCIENT_CITY[1]) < 40));
        then(5, () -> check("stage two sets its flag", p -> dev.saint.story.Journal.flag(p, "boss_kraken_2")));
        then(5, () -> check("the Kraken quest is complete", p -> dev.saint.story.Story.done(p, "c1_kraken")));
        then(30, () -> shot("67-ancient-city"));
        then(5, () -> server(p -> {
            toFlagStep(p, "c1_archive", "got_gauntlet");
            dev.saint.story.Story.setFlag(p, "got_gauntlet");
        }));
        then(60, () -> {
            check("the gauntlet cutscene plays", p -> dev.saint.cut.Cuts.busy(p));
            shot("68-gauntlet");
        });
        then(10, () -> skipCut());
        then(5, () -> check("the Sea Beast form is unlocked", p -> dev.saint.combat.Combat.unlocked(p, dev.saint.combat.Combat.SEA)));
        then(5, () -> server(p -> {
            var l = p.server.getLevel(SaintFrontier.DIM);
            toFlagStep(p, "c1_archive", "boss_kraken_3");
            p.teleportTo(l, 0.5, dev.saint.world.Sites.SEA + 2, dev.saint.world.Sites.D + 215.5, 0, 5);
        }));
        then(40, () -> server(p -> dev.saint.boss.Bosses.arenas(p)));
        then(40, () -> skipCut());
        then(30, () -> shot("69-kraken-stage3"));
        then(5, () -> server(p -> {
            for (var e : p.serverLevel().getEntitiesOfClass(dev.saint.entity.SfMonster.class, p.getBoundingBox().inflate(300)))
                if (e.kind() == dev.saint.entity.Kind.KRAKEN) {
                    boolean was = e.isInvulnerable();
                    float hp = e.getHealth();
                    e.setInvulnerable(false);
                    boolean hit = e.hurt(p.damageSources().magic(), 100000f);
                    LogManager.getLogger().info("CLIENTTEST kraken kill: stage {} wasInvulnerable {} hp {} hit {} hpAfter {} alive {}", e.getPersistentData().getInt("ks"), was, hp, hit, e.getHealth(), e.isAlive());
                }
        }));
        then(40, () -> check("beating the final Kraken sets its flag", p -> dev.saint.story.Journal.flag(p, "boss_kraken_3")));
        then(5, () -> check("the Sunken Archive quest is complete", p -> dev.saint.story.Story.done(p, "c1_archive")));
        then(30, () -> shot("70-victory"));
        then(5, () -> skipCut());
        then(5, () -> cl("every boss attack fired without crashing", dev.saint.boss.Bosses.ran >= 20));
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
