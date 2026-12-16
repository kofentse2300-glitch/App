package dev.saint.story;

import dev.saint.SaintFrontier;
import dev.saint.net.Net;
import dev.saint.world.PuzzleSites;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** The rune pedestal puzzles: remember the order the pedestals flash, or feed the four elements. */
public final class Puzzles {
    private static final class Run {
        int phase, idx;
        long last;
    }

    private record Task(long at, Runnable what) {
    }

    private static final Map<String, Run> RUNS = new HashMap<>();
    private static final List<Task> TASKS = new ArrayList<>();
    public static final String[] ELEMENTS = {"saintfrontier:oni_coal", "saintfrontier:fish_scale", "saintfrontier:dragon_scale_item", "saintfrontier:elf_leaf"};

    public static boolean solved(MinecraftServer s, String id) {
        return SfData.get(s).solved.contains(id);
    }

    public static void tick(MinecraftServer s) {
        if (TASKS.isEmpty()) return;
        long now = s.overworld().getGameTime();
        for (Iterator<Task> it = TASKS.iterator(); it.hasNext(); ) {
            Task t = it.next();
            if (t.at() <= now) {
                it.remove();
                t.what().run();
            }
        }
    }

    private static void later(ServerLevel l, int ticks, Runnable r) {
        TASKS.add(new Task(l.getServer().overworld().getGameTime() + ticks, r));
    }

    private static void flash(ServerLevel l, BlockPos pos, boolean good, float pitch) {
        l.sendParticles(good ? ParticleTypes.END_ROD : ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5, good ? 16 : 10, 0.2, 0.3, 0.2, 0.03);
        l.playSound(null, pos, good ? SoundEvents.AMETHYST_BLOCK_CHIME : SoundEvents.VILLAGER_NO, SoundSource.BLOCKS, 1.2f, pitch);
    }

    public static void touch(ServerPlayer p, BlockPos pos) {
        PuzzleSites.Def d = PuzzleSites.at(pos);
        if (d == null) return;
        ServerLevel level = p.serverLevel();
        SfData data = SfData.get(p.server);
        if (data.solved.contains(d.id())) {
            p.displayClientMessage(Component.literal("The runes are quiet. This puzzle is already solved."), true);
            return;
        }
        if (d.type().equals("elements")) {
            element(p, d, pos, level, data);
            return;
        }
        String key = p.getUUID() + d.id();
        Run r = RUNS.computeIfAbsent(key, k -> new Run());
        long now = level.getGameTime();
        int which = d.pedestals().indexOf(pos);
        if (r.phase == 1) return;
        if (r.phase == 0 || now - r.last > 1600) {
            show(p, d, r, level);
            return;
        }
        int expected = d.order()[r.idx];
        if (which == expected) {
            flash(level, pos, true, 0.8f + 0.2f * r.idx);
            r.idx++;
            r.last = now;
            if (r.idx >= d.order().length) {
                r.phase = 0;
                solve(p, d);
            } else p.displayClientMessage(Component.literal("Good. " + r.idx + " of " + d.order().length), true);
        } else {
            flash(level, pos, false, 0.7f);
            r.phase = 0;
            r.idx = 0;
            p.displayClientMessage(Component.literal("The runes fall silent. Touch a pedestal to see the pattern again."), true);
        }
    }

    private static void show(ServerPlayer p, PuzzleSites.Def d, Run r, ServerLevel level) {
        r.phase = 1;
        r.idx = 0;
        p.displayClientMessage(Component.literal("Watch the runes..."), true);
        int n = d.order().length;
        for (int k = 0; k < n; k++) {
            final int kk = k;
            later(level, 20 + k * 26, () -> flash(level, d.pedestals().get(d.order()[kk]), true, 0.8f + 0.2f * kk));
        }
        later(level, 20 + n * 26 + 6, () -> {
            r.phase = 2;
            r.last = level.getGameTime();
            p.displayClientMessage(Component.literal("Now repeat the pattern."), true);
        });
    }

    private static void element(ServerPlayer p, PuzzleSites.Def d, BlockPos pos, ServerLevel level, SfData data) {
        int i = d.pedestals().indexOf(pos);
        String key = d.id() + "#" + i;
        if (data.lit.contains(key)) {
            p.displayClientMessage(Component.literal("This pedestal already burns with its element."), true);
            return;
        }
        String need = ELEMENTS[i % ELEMENTS.length];
        ItemStack hand = p.getMainHandItem();
        var k = net.minecraftforge.registries.ForgeRegistries.ITEMS.getKey(hand.getItem());
        if (k == null || !k.toString().equals(need)) {
            p.displayClientMessage(Component.literal("This pedestal hungers for: " + Shop.name(need)), true);
            flash(level, pos, false, 0.6f);
            return;
        }
        hand.shrink(1);
        data.lit.add(key);
        data.setDirty();
        flash(level, pos, true, 1.0f + 0.15f * i);
        level.sendParticles(ParticleTypes.FLAME, pos.getX() + 0.5, pos.getY() + 1.0, pos.getZ() + 0.5, 20, 0.2, 0.3, 0.2, 0.03);
        int lit = 0;
        for (int j = 0; j < d.pedestals().size(); j++) if (data.lit.contains(d.id() + "#" + j)) lit++;
        if (lit >= d.pedestals().size()) solve(p, d);
        else p.displayClientMessage(Component.literal("The element is accepted. " + lit + " of " + d.pedestals().size()), true);
    }

    public static void solve(ServerPlayer p, PuzzleSites.Def d) {
        ServerLevel level = p.serverLevel();
        SfData data = SfData.get(p.server);
        if (!data.solved.add(d.id())) return;
        data.setDirty();
        if (d.doorMin() != null) {
            for (BlockPos b : BlockPos.betweenClosed(d.doorMin(), d.doorMax())) level.destroyBlock(b, false);
        }
        for (BlockPos b : d.pedestals()) level.sendParticles(ParticleTypes.TOTEM_OF_UNDYING, b.getX() + 0.5, b.getY() + 1.4, b.getZ() + 0.5, 14, 0.3, 0.4, 0.3, 0.2);
        level.playSound(null, p.blockPosition(), SoundEvents.UI_TOAST_CHALLENGE_COMPLETE, SoundSource.PLAYERS, 1f, 1f);
        Net.toast(p, "Puzzle solved", d.id().replace('_', ' '), 2);
        Shop.give(p, "saintfrontier:rune_tablet", 1);
        if (d.id().equals("city_a")) {
            Shop.give(p, "saintfrontier:scaly_gauntlet", 1);
            Journal.setFlag(p, "got_gauntlet");
            p.sendSystemMessage(Component.literal("Behind the door lies the Scaly Gauntlet. It hums with the voice of the sea."));
        }
        Story.refresh(p);
    }

    private Puzzles() {
    }
}
