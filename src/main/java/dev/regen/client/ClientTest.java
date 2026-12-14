package dev.regen.client;

import dev.regen.Abilities;
import dev.regen.Body;
import dev.regen.Regen;
import dev.regen.entity.Mech;
import dev.regen.entity.SeveredPart;
import dev.regen.net.Net;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.apache.logging.log4j.LogManager;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Predicate;

/** Used only by the build server: plays the mod in a flat world, checks it and takes screenshots. */
final class ClientTest {
    private static final boolean ON = Boolean.getBoolean("regenesis.clienttest");
    private static final List<Runnable> STEPS = new ArrayList<>();
    private static final List<Integer> WAITS = new ArrayList<>();
    private static boolean created;
    private static int t, step, elapsed;
    private static double markX, markZ;
    private static float plainGrow;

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

    private static Body body(ServerPlayer p) {
        return Regen.body(p);
    }

    private static void zoom(int fov) {
        Minecraft.getInstance().options.fov().set(fov);
    }

    /** Fresh body, standing on open ground looking south, nothing else about. */
    private static void reset(CameraType camera) {
        Minecraft.getInstance().options.setCameraType(camera);
        ClientEvents.restore = null;
        zoom(70);
        server(p -> {
            p.stopRiding();
            body(p).reset();
            p.setForcedPose(null);
            p.clearFire();
            p.setHealth(20);
            for (var e : p.serverLevel().getAllEntities()) if (e instanceof Mob || e instanceof SeveredPart) e.discard();
            p.connection.teleport(0.5, -60, 0.5, 0, 12);
            Net.sync(p, body(p));
        });
    }

    private static void lose(int part, float grow) {
        server(p -> {
            Regen.sever(p, part, false);
            body(p).grow[part] = grow;
            Net.sync(p, body(p));
        });
    }

    private static void pig(double x, double z) {
        server(p -> {
            Pig pig = EntityType.PIG.create(p.serverLevel());
            pig.moveTo(x, -60, z, 90, 0);
            pig.setNoAi(true);
            p.serverLevel().addFreshEntity(pig);
        });
    }

    private static long pigs(ServerPlayer p) {
        return p.serverLevel().getEntitiesOfClass(Pig.class, p.getBoundingBox().inflate(60), LivingEntity::isAlive).size();
    }

    private static void press(int ability) {
        KeyMapping.click(ClientEvents.KEYS[ability].getKey());
    }

    private static void script() {
        then(60, () -> {
            server(p -> p.serverLevel().setDayTime(5000));
            reset(CameraType.THIRD_PERSON_FRONT);
        });
        then(5, () -> shot("00-whole"));
        then(20, () -> lose(Body.LLEG, 0.1f));
        then(5, () -> {
            check("one leg leaves you standing", p -> body(p).gone[Body.LLEG] && !body(p).crawling() && p.isAlive());
            shot("01-one-leg");
        });
        then(25, () -> lose(Body.RLEG, 0.1f));
        then(5, () -> {
            check("no legs means crawling", p -> p.getPose() == Pose.SWIMMING);
            shot("02-crawl");
        });
        then(10, () -> reset(CameraType.THIRD_PERSON_FRONT));
        for (float g : new float[]{0.15f, 0.4f, 0.62f, 0.85f, 0.93f}) {
            then(30, () -> {
                zoom(32);
                lose(Body.RARM, g);
            });
            then(2, () -> shot("03-arm-regrow-" + (int) (g * 100)));
            then(3, () -> reset(CameraType.THIRD_PERSON_FRONT));
        }
        then(10, () -> lose(Body.RARM, 0.45f));
        then(2, () -> Minecraft.getInstance().options.setCameraType(CameraType.FIRST_PERSON));
        then(3, () -> shot("04-first-person-regrow"));
        then(5, () -> {
            server(p -> p.serverLevel().setBlockAndUpdate(new BlockPos(0, -60, 2), Blocks.DIRT.defaultBlockState()));
        });
        then(5, () -> server(p -> p.gameMode.destroyBlock(new BlockPos(0, -60, 2))));
        then(3, () -> {
            check("cannot mine without main arm", p -> p.level().getBlockState(new BlockPos(0, -60, 2)).is(Blocks.DIRT));
            server(p -> p.serverLevel().setBlockAndUpdate(new BlockPos(0, -60, 2), Blocks.AIR.defaultBlockState()));
        });
        then(200, () -> {});
        then(5, () -> check("arm regrows and leaves a scar", p -> !body(p).gone[Body.RARM] && body(p).scars[Body.RARM] > 0));
        then(5, () -> reset(CameraType.THIRD_PERSON_FRONT));
        then(2, () -> {
            server(p -> {
                body(p).scars[Body.RARM] = 4;
                body(p).scars[Body.LARM] = 3;
                body(p).scars[Body.TORSO] = 3;
                Net.sync(p, body(p));
            });
        });
        then(5, () -> zoom(32));
        then(10, () -> shot("05-scars"));
        then(5, () -> reset(CameraType.FIRST_PERSON));
        then(5, () -> lose(Body.HEAD, 0.05f));
        then(20, () -> {
            check("no head means ragdoll", p -> body(p).ragdoll() && p.getPose() == Pose.SWIMMING);
            shot("06-headless-ragdoll");
        });
        then(5, () -> reset(CameraType.THIRD_PERSON_FRONT));
        then(30, () -> {
            zoom(32);
            lose(Body.TORSO, 0.35f);
        });
        then(8, () -> shot("07-torso-open"));
        then(5, () -> reset(CameraType.FIRST_PERSON));

        then(30, () -> server(p -> {
            for (int i = 0; i < 6; i++) {
                p.invulnerableTime = 0;
                p.hurt(p.damageSources().generic(), 9);
            }
        }));
        then(5, () -> check("hearts cannot kill while the body remains", p -> p.isAlive() && p.getHealth() >= 1 && body(p).anyGone()));
        then(5, () -> check("never hungry", p -> p.getFoodData().getFoodLevel() == 20));
        then(5, () -> reset(CameraType.FIRST_PERSON));
        then(5, () -> lose(Body.LARM, 0));
        then(30, () -> server(p -> {
            plainGrow = body(p).grow[Body.LARM];
            body(p).grow[Body.LARM] = 0;
            p.setSecondsOnFire(20);
        }));
        then(30, () -> check("fire slows regrowth", p -> body(p).grow[Body.LARM] < plainGrow * 0.6f && body(p).grow[Body.LARM] > 0));

        then(5, () -> reset(CameraType.THIRD_PERSON_BACK));
        then(30, () -> server(p -> {
            for (int i = 0; i < 3; i++) {
                var z = EntityType.ZOMBIE.create(p.serverLevel());
                z.moveTo(-2 + i * 2, -60, 5, 180, 0);
                z.setBaby(false);
                p.serverLevel().addFreshEntity(z);
            }
        }));
        then(100, () -> shot("08-mobs-tearing"));
        then(5, () -> check("zombies damage limbs", p -> {
            for (int i = 0; i < Body.PARTS; i++) if (body(p).gone[i] || body(p).hp[i] < Body.MAX[i] || body(p).scars[i] > 0) return true;
            return false;
        }));

        then(5, () -> reset(CameraType.THIRD_PERSON_BACK));
        then(10, () -> pig(3.5, 14.5));
        then(20, () -> press(Abilities.ARM));
        then(6, () -> shot("09-rocket-arm"));
        then(1, () -> check("rocket arm costs an arm", p -> body(p).gone[Body.RARM] || body(p).gone[Body.LARM]));
        then(12, () -> shot("10-arm-explosion"));
        then(30, () -> check("rocket arm kills its target", p -> pigs(p) == 0));

        then(5, () -> reset(CameraType.THIRD_PERSON_BACK));
        then(20, () -> {
            markX = Minecraft.getInstance().player.getX();
            markZ = Minecraft.getInstance().player.getZ();
            press(Abilities.SKATE);
        });
        then(40, () -> {
            shot("11-skating");
            double dx = Minecraft.getInstance().player.getX() - markX, dz = Minecraft.getInstance().player.getZ() - markZ;
            LogManager.getLogger().info("CLIENTTEST check {} skating moves you ({} blocks)", dx * dx + dz * dz > 100 ? "PASS" : "FAIL", Math.sqrt(dx * dx + dz * dz));
        });
        then(200, () -> shot("12-legs-grinding"));
        then(120, () -> {
            check("skating grinds both legs away", p -> body(p).legsGone() == 2 || body(p).scars[Body.RLEG] > 0 && body(p).scars[Body.LLEG] > 0);
            shot("13-after-grind");
        });

        then(5, () -> reset(CameraType.THIRD_PERSON_BACK));
        then(10, () -> {
            pig(0.5, 9.5);
            pig(5.5, 12.5);
            pig(-7.5, 8.5);
        });
        then(20, () -> press(Abilities.HUG));
        then(22, () -> shot("14-bear-hug"));
        then(13, () -> shot("15-blood-blast"));
        then(5, () -> {
            check("blood hug kills everything near", p -> pigs(p) == 0);
            check("blood hug leaves only the legs", p -> body(p).stump && body(p).gone[Body.HEAD] && body(p).gone[Body.TORSO]
                    && !body(p).gone[Body.RLEG] && !body(p).gone[Body.LLEG] && p.isAlive());
        });
        then(60, () -> shot("16-legs-only"));
        then(200, () -> shot("17-rebuilding"));
        then(360, () -> check("body rebuilds after hug", p -> !body(p).anyGone() && !body(p).stump));

        then(5, () -> reset(CameraType.FIRST_PERSON));
        then(30, () -> press(Abilities.MECH));
        then(20, () -> shot("18-sinking"));
        then(45, () -> shot("19-mech-assembling"));
        then(25, () -> shot("19b-mech-face"));
        then(25, () -> {
            check("you ride the mech", p -> p.getVehicle() instanceof Mech m && m.ready());
            shot("20-mech");
        });
        then(5, () -> {
            pig(0.5, 3.5);
            Minecraft.getInstance().options.keyUp.setDown(true);
        });
        then(8, () -> Net.CHANNEL.sendToServer(new Net.Action(Abilities.PUNCH)));
        then(7, () -> shot("21-mech-punch"));
        then(10, () -> {
            Minecraft.getInstance().options.keyUp.setDown(false);
            double dz = Minecraft.getInstance().player.getZ() - 0.5;
            LogManager.getLogger().info("CLIENTTEST check {} mech walks ({} blocks)", Math.abs(dz) > 0.8 ? "PASS" : "FAIL", dz);
            Net.CHANNEL.sendToServer(new Net.Action(Abilities.STOMP));
        });
        then(15, () -> shot("22-mech-stomp"));
        then(20, () -> press(Abilities.MECH));
        then(20, () -> check("you can leave the mech", p -> p.getVehicle() == null));

        then(5, () -> reset(CameraType.THIRD_PERSON_BACK));
        then(5, () -> server(p -> {
            Regen.sever(p, Body.RARM, true);
            Regen.sever(p, Body.LLEG, true);
            Net.sync(p, body(p));
        }));
        then(8, () -> shot("23-severed-falling"));
        then(30, () -> {
            Minecraft.getInstance().player.setXRot(35);
            zoom(40);
        });
        then(5, () -> shot("24-severed-on-floor"));
        then(2, () -> press(Abilities.RECALL));
        then(40, () -> check("recall puts parts back", p -> !body(p).gone[Body.RARM] && !body(p).gone[Body.LLEG]));

        then(5, () -> reset(CameraType.FIRST_PERSON));
        then(30, () -> server(p -> {
            for (int i = 1; i < Body.PARTS; i++) Regen.sever(p, i, false);
            p.invulnerableTime = 0;
            p.hurt(p.damageSources().generic(), 100);
        }));
        then(10, () -> check("destroying the whole body kills", p -> !p.isAlive()));
        then(10, () -> {
            LogManager.getLogger().info("CLIENTTEST OK: finished");
            Minecraft.getInstance().stop();
        });
    }

    static void tick() {
        if (!ON) return;
        Minecraft mc = Minecraft.getInstance();
        if (!created) {
            if (mc.screen instanceof TitleScreen && mc.getOverlay() == null && ++t > 20) {
                created = true;
                GameRules rules = new GameRules();
                rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
                rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
                rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
                script();
                mc.createWorldOpenFlows().createFreshLevel("regentest",
                        new LevelSettings("regentest", GameType.SURVIVAL, false, Difficulty.EASY, true, rules, WorldDataConfiguration.DEFAULT),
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
