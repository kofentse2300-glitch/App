package dev.regen.client;

import dev.regen.Abilities;
import dev.regen.Body;
import dev.regen.Regen;
import dev.regen.entity.Corpse;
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
            dev.regen.HostPowers.release(p);
            body(p).reset();
            p.setForcedPose(null);
            p.clearFire();
            p.setHealth(20);
            for (var e : p.serverLevel().getAllEntities()) if (e instanceof Mob || e instanceof SeveredPart || e instanceof Corpse) e.discard();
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
        then(2, () -> press(6));
        then(40, () -> check("recall puts parts back", p -> !body(p).gone[Body.RARM] && !body(p).gone[Body.LLEG]));

        bodies();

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

    private static void spawn(String type, double x, double z, boolean still) {
        server(p -> {
            Mob m = (Mob) dev.regen.HostPowers.type(type).create(p.serverLevel());
            m.moveTo(x, -60, z, 180, 0);
            m.yBodyRot = m.yHeadRot = 180;
            m.setNoAi(still);
            m.setPersistenceRequired();
            p.serverLevel().addFreshEntity(m);
        });
    }

    private static <T extends net.minecraft.world.entity.Entity> List<T> all(ServerPlayer p, Class<T> type) {
        return p.serverLevel().getEntitiesOfClass(type, p.getBoundingBox().inflate(100), e -> e.isAlive());
    }

    private static boolean wearing(ServerPlayer p, String type) {
        return body(p).host.equals("minecraft:" + type);
    }

    private static void doll(String name, boolean expected) {
        boolean has = ClientEvents.DOLLS.containsKey(Minecraft.getInstance().player.getId());
        LogManager.getLogger().info("CLIENTTEST check {} {}", has == expected ? "PASS" : "FAIL", name);
    }

    private static void bodies() {
        // falling
        then(5, () -> reset(CameraType.THIRD_PERSON_BACK));
        then(30, () -> server(p -> p.connection.teleport(0.5, -34, 0.5, 0, 25)));
        then(16, () -> {
            doll("a long fall ragdolls you", true);
            shot("30-falling");
        });
        then(25, () -> shot("31-landed"));
        then(120, () -> doll("you get back up", false));

        // wearing other bodies
        String[] show = {"zombie", "warden", "wither", "ender_dragon", "creeper", "spider"};
        int n = 32;
        for (String type : show) {
            int number = n++;
            then(5, () -> reset(CameraType.THIRD_PERSON_BACK));
            then(10, () -> spawn(type, 0.5, type.equals("ender_dragon") ? 14 : 6, true));
            then(15, () -> press(4));
            then(56, () -> Minecraft.getInstance().options.setCameraType(CameraType.THIRD_PERSON_FRONT));
            then(4, () -> {
                check("V hijacks a " + type, p -> wearing(p, type) && all(p, Mob.class).isEmpty());
                shot(number + "-wearing-" + type);
            });
            if (type.equals("warden")) {
                then(2, () -> pig(0.5, 12.5));
                then(10, () -> server(p -> Abilities.use(p, Abilities.SPECIAL)));
                then(3, () -> shot("38-sonic-boom"));
                then(5, () -> check("warden sonic boom kills", p -> pigs(p) == 0));
            }
        }

        // only noticed up close
        then(5, () -> reset(CameraType.THIRD_PERSON_BACK));
        then(10, () -> spawn("zombie", 0.5, 4, true));
        then(15, () -> press(4));
        then(10, () -> spawn("husk", 0.5, 14.5, false));
        then(60, () -> {
            check("monsters 14 blocks off do not notice you", p -> all(p, Mob.class).stream().allMatch(m -> m.getTarget() != p));
            server(p -> all(p, Mob.class).forEach(m -> m.teleportTo(p.getX(), p.getY(), p.getZ() + 3)));
        });
        then(40, () -> check("monsters close up do notice you", p -> all(p, Mob.class).stream().anyMatch(m -> m.getTarget() == p)));
        then(2, () -> server(p -> all(p, Mob.class).forEach(net.minecraft.world.entity.Entity::discard)));
        then(5, () -> press(4));
        then(15, () -> check("V leaves the body alive", p -> !body(p).hosting() && all(p, Mob.class).size() == 1));

        // snapping necks
        n = 40;
        for (String type : new String[]{"zombie", "pig", "warden"}) {
            int number = n++;
            then(5, () -> reset(CameraType.THIRD_PERSON_FRONT));
            then(10, () -> spawn(type, 0.5, 5, true));
            then(15, () -> press(4));
            then(20, () -> press(5));
            for (int k = 0; k < 4; k++)
                then(2, () -> server(p -> all(p, Corpse.class).forEach(c -> LogManager.getLogger().info("CLIENTTEST corpse {} at {} v {} ground {} player {} yaw {}",
                        c.tickCount, c.position(), c.getDeltaMovement(), c.onGround(), p.position(), p.getYRot()))));
            then(8, () -> {
                check("X snaps the neck of a " + type, p -> !body(p).hosting() && all(p, Mob.class).isEmpty() && all(p, Corpse.class).size() == 1);
                shot(number + "a-snapped-" + type);
            });
            then(40, () -> {
                check("the dead " + type + " falls clear of you", p -> all(p, Corpse.class).get(0).distanceTo(p) > 1.5);
                shot(number + "b-limp-" + type);
            });
        }

        // drop a limb and grow back from it
        then(5, () -> reset(CameraType.THIRD_PERSON_BACK));
        then(20, () -> press(7));
        then(40, () -> check("N drops a limb", p -> body(p).anyGone() && all(p, SeveredPart.class).size() == 1 && !body(p).gone[Body.HEAD] && !body(p).gone[Body.TORSO]));
        then(2, () -> server(p -> p.connection.teleport(0.5, -60, -9, 0, 20)));
        then(20, () -> press(8));
        then(12, () -> {
            server(p -> LogManager.getLogger().info("CLIENTTEST limbjump anchor={} gone={} pos={} corpses={} alive={}", body(p).anchor,
                    java.util.Arrays.toString(body(p).gone), p.position(), all(p, Corpse.class).size(), p.isAlive()));
            check("H moves you into the limb", p -> body(p).anchor >= 0 && body(p).gone[Body.TORSO] && !body(p).gone[body(p).anchor]
                    && p.getZ() > -8.6 && all(p, Corpse.class).size() == 1);
            shot("45-grown-from-limb");
        });
        then(120, () -> shot("46-old-body-rotting"));
        then(520, () -> check("body regrows from the limb", p -> !body(p).anyGone() && !body(p).stump));

        // a monster eats the limb
        then(5, () -> reset(CameraType.THIRD_PERSON_BACK));
        then(20, () -> press(7));
        then(10, () -> server(p -> {
            SeveredPart s = all(p, SeveredPart.class).get(0);
            var husk = net.minecraft.world.entity.EntityType.HUSK.create(p.serverLevel());
            husk.moveTo(s.getX(), -60, s.getZ() + 0.5, 0, 0);
            husk.setBaby(false);
            p.serverLevel().addFreshEntity(husk);
            p.connection.teleport(0.5, -60, -30, 0, 20);
        }));
        then(100, () -> server(p -> LogManager.getLogger().info("CLIENTTEST eater={} limbs={} husks={}", body(p).eater,
                all(p, SeveredPart.class).stream().map(s -> s.position() + " age " + s.tickCount).toList(),
                all(p, Mob.class).stream().map(m -> m.position() + " target " + m.getTarget()).toList())));
        then(0, () -> check("a monster swallows the limb", p -> body(p).eater != null));
        then(2, () -> press(8));
        then(60, () -> {
            check("H hijacks the eater", p -> wearing(p, "husk") && !body(p).anyGone() && all(p, Corpse.class).size() == 1);
            shot("47-inside-the-eater");
        });

        // every creature in the game: wear it, use both powers, then snap its neck
        var shots = java.util.Set.of("skeleton", "cow", "sheep", "chicken", "villager", "iron_golem", "enderman", "ghast", "blaze", "slime", "horse", "wolf", "guardian", "ravager");
        for (var type : net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getValues()) {
            var id = net.minecraftforge.registries.ForgeRegistries.ENTITY_TYPES.getKey(type);
            if (!id.getNamespace().equals("minecraft") || type == net.minecraft.world.entity.EntityType.PLAYER
                    || type == net.minecraft.world.entity.EntityType.ARMOR_STAND || !net.minecraft.world.entity.ai.attributes.DefaultAttributes.hasSupplier(type)) continue;
            String name = id.getPath();
            then(2, () -> reset(CameraType.THIRD_PERSON_FRONT));
            then(3, () -> server(p -> {
                Mob m = (Mob) type.create(p.serverLevel());
                m.moveTo(0.5, -60, 6, 180, 0);
                p.serverLevel().addFreshEntity(m);
                dev.regen.HostPowers.possess(p, m);
            }));
            then(shots.contains(name) ? 45 : 8, () -> {
                if (shots.contains(name)) shot("50-" + name);
                LogManager.getLogger().info("CLIENTTEST suit {} painted={}", name, SkinSuit.painted.getOrDefault("minecraft:" + name, 0));
                check("wear " + name, p -> wearing(p, name));
                server(p -> {
                    Abilities.use(p, Abilities.PRIMARY);
                    Abilities.use(p, Abilities.SPECIAL);
                });
            });
            then(4, () -> server(p -> Abilities.use(p, Abilities.SNAP)));
            then(6, () -> check("corpse of " + name, p -> !body(p).hosting() && !all(p, Corpse.class).isEmpty() && p.isAlive()));
        }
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
                rules.getRule(GameRules.RULE_MOBGRIEFING).set(false, null);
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
