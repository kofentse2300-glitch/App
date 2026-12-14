package dev.clay.crown.client;

import dev.clay.crown.Ability;
import dev.clay.crown.ClayCrown;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import org.apache.logging.log4j.LogManager;

import java.util.function.Consumer;

/** Used only by the build server: plays the mod in a flat world and takes screenshots. */
final class ClientTest {
    private static final boolean ON = Boolean.getBoolean("claycrown.clienttest");
    private static boolean created;
    private static int t;

    private static void server(Consumer<ServerPlayer> what) {
        MinecraftServer s = Minecraft.getInstance().getSingleplayerServer();
        s.execute(() -> what.accept(s.getPlayerList().getPlayers().get(0)));
    }

    private static void stand(double x, double z, float yaw, float pitch) {
        server(p -> p.connection.teleport(x, -60, z, yaw, pitch));
    }

    private static void shot(String name) {
        Minecraft mc = Minecraft.getInstance();
        Screenshot.grab(mc.gameDirectory, name + ".png", mc.getMainRenderTarget(), c -> {});
        LogManager.getLogger().info("CLIENTTEST shot {}", name);
    }

    private static void hold(boolean down) {
        Minecraft.getInstance().options.keyUse.setDown(down);
    }

    private static void pitch(float from, float to, int start, int end) {
        if (t >= start && t <= end) Minecraft.getInstance().player.setXRot(from + (to - from) * (t - start) / (end - start));
    }

    private static void report(String label) {
        server(p -> {
            int clay = 0, top = -99;
            for (BlockPos b : BlockPos.betweenClosed(-16, -63, -16, 16, -45, 24))
                if (p.level().getBlockState(b).is(ClayCrown.CLAY.get())) {
                    clay++;
                    top = Math.max(top, b.getY() + 60);
                }
            LogManager.getLogger().info("CLIENTTEST {} clayBlocks={} highest={}", label, clay, top);
        });
    }

    static void tick() {
        if (!ON) return;
        Minecraft mc = Minecraft.getInstance();
        if (!created) {
            if (mc.screen instanceof TitleScreen && mc.getOverlay() == null && ++t > 20) {
                created = true;
                t = 0;
                GameRules rules = new GameRules();
                rules.getRule(GameRules.RULE_DOMOBSPAWNING).set(false, null);
                rules.getRule(GameRules.RULE_DAYLIGHT).set(false, null);
                rules.getRule(GameRules.RULE_WEATHER_CYCLE).set(false, null);
                mc.createWorldOpenFlows().createFreshLevel("claytest",
                        new LevelSettings("claytest", GameType.CREATIVE, false, Difficulty.EASY, true, rules, WorldDataConfiguration.DEFAULT),
                        new WorldOptions(1, false, false),
                        ra -> ra.registryOrThrow(Registries.WORLD_PRESET).getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions());
            }
            return;
        }
        if (mc.player == null || mc.level == null || mc.screen != null) return;
        t++;
        if (t == 20) server(p -> {
            p.serverLevel().setDayTime(5000);
            p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ClayCrown.CROWN.get()));
        });
        if (t == 25) stand(0.5, 0.5, 0, 16);
        if (t == 100) { ClientEvents.ability = Ability.STRETCH.ordinal(); hold(true); }
        pitch(16, -24, 110, 160);
        if (t == 185) { shot("1-stretching"); report("stretching"); }
        if (t == 195) hold(false);
        if (t == 205) { report("released"); stand(8.5, 4.5, 90, 8); }
        if (t == 260) shot("2-stretched-side-view");

        if (t == 265) stand(-12.5, 0.5, 0, 28);
        if (t == 290) { ClientEvents.ability = Ability.BUILD.ordinal(); hold(true); }
        if (t == 340) hold(false);
        if (t == 345) stand(-9.5, 0.5, 0, 28);
        if (t == 370) { ClientEvents.ability = Ability.CARVE.ordinal(); hold(true); }
        if (t == 420) hold(false);
        if (t == 425) stand(-11, -2.5, 0, 24);
        if (t == 480) { shot("3-build-and-carve"); report("brushes"); }

        if (t == 490) {
            stand(20.5, 0.5, 0, 12);
            server(p -> {
                Pig pig = EntityType.PIG.create(p.serverLevel());
                pig.moveTo(20.5, -60, 5.5, 90, 0);
                pig.setNoAi(true);
                p.serverLevel().addFreshEntity(pig);
            });
        }
        if (t == 540) { ClientEvents.ability = Ability.STRETCH.ordinal(); hold(true); }
        pitch(12, -18, 545, 570);
        if (t == 590) shot("4-mob-stretched");
        if (t == 600) hold(false);

        if (t == 610) {
            server(p -> p.serverLevel().setBlockAndUpdate(new BlockPos(30, -60, 30), Blocks.AIR.defaultBlockState()));
            stand(30.5, 30.5, 0, 5);
        }
        if (t == 630) mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT);
        if (t == 690) shot("5-crown-worn");
        if (t == 700) {
            LogManager.getLogger().info("CLIENTTEST OK: finished");
            mc.stop();
        }
    }
}
