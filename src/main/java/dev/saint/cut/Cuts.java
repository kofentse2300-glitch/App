package dev.saint.cut;

import dev.saint.Reg;
import dev.saint.combat.Combat;
import dev.saint.net.Net;
import dev.saint.story.Journal;
import dev.saint.world.Sites;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Plays cutscenes and holds the player still (and safe) while they run. Also all the scripts. */
public final class Cuts {
    private static final class Active {
        long end;
        Runnable onEnd;
    }

    private static final Map<UUID, Active> ACTIVE = new HashMap<>();

    private Cuts() {
    }

    public static boolean busy(ServerPlayer p) {
        return ACTIVE.containsKey(p.getUUID());
    }

    /** plays the script; `onEnd` runs when it finishes or the player skips it */
    public static void play(ServerPlayer p, Cut c, Runnable onEnd) {
        if (busy(p)) {
            if (onEnd != null) onEnd.run();
            return;
        }
        Active a = new Active();
        a.end = Combat.now + c.total() + 4;
        a.onEnd = onEnd;
        ACTIVE.put(p.getUUID(), a);
        Net.send(p, c.packet(0));
        Combat.later(c.total() + 4, () -> finish(p, a));
    }

    private static void finish(ServerPlayer p, Active a) {
        if (ACTIVE.get(p.getUUID()) != a) return;
        ACTIVE.remove(p.getUUID());
        if (a.onEnd != null) {
            try {
                a.onEnd.run();
            } catch (RuntimeException ex) {
                org.apache.logging.log4j.LogManager.getLogger().warn("cutscene end failed", ex);
            }
        }
    }

    public static void skip(ServerPlayer p) {
        Active a = ACTIVE.get(p.getUUID());
        if (a != null) finish(p, a);
    }

    public static void title(ServerPlayer p, String title, String sub) {
        Net.send(p, new Net.Cutscene(1, java.util.List.of(), java.util.List.of(), title, sub, 6, 100, 120));
    }

    @SubscribeEvent
    public static void hurt(LivingAttackEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && busy(p)) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        ACTIVE.remove(e.getEntity().getUUID());
    }

    // ================================================================ helpers

    private static double groundAt(ServerLevel l, double x, double z) {
        return l.getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) Math.floor(x), (int) Math.floor(z));
    }

    private static Vec3 v(double x, double y, double z) {
        return new Vec3(x, y, z);
    }

    private static void sfx(ServerPlayer p, net.minecraft.sounds.SoundEvent s, float vol, float pitch) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundSource.PLAYERS, vol, pitch);
    }

    // ================================================================ the scripts

    /** the meteor and the title: plays once, the first time a player arrives */
    public static void intro(ServerPlayer p) {
        ServerLevel l = p.serverLevel();
        double cx = Sites.CRATER[0], cz = Sites.CRATER[1];
        double y0 = groundAt(l, cx + 24, cz);
        Vec3 target = v(cx, y0 - 6, cz);
        Vec3 start = v(cx - 90, y0 + 130, cz - 70);
        Cut c = new Cut()
                .at(v(cx + 40, y0 + 3, cz + 20), v(cx - 45, y0 + 95, cz - 35), 0, 70f)
                .at(v(cx + 38, y0 + 4, cz + 18), v(cx - 14, y0 + 50, cz - 12), 70, 68f)
                .at(v(cx + 31, y0 + 6, cz + 11), v(cx, y0 + 4, cz), 60, 62f)
                .hold(10)
                .at(v(cx + 46, y0 + 15, cz + 24), v(cx, y0 - 3, cz), 60, 66f)
                .at(v(cx + 24, y0 + 3.2, cz + 5), v(p.getX(), p.getY() + 1.2, p.getZ()), 70, 60f)
                .say("Somewhere above the sky, a door slammed shut.", 8, 70)
                .say("You never chose to fall.", 84, 60)
                .say("But the Frontier has been waiting for you.", 150, 80)
                .title("SAINT FRONTIER", "A star fell. A traveller woke.", 160, 90);
        play(p, c, null);
        // the meteor itself: a big glowing block that spins as it falls, with a fiery tail
        int t0 = 20, dur = 112;
        net.minecraft.world.entity.Entity ball = null;
        try {
            var tag = net.minecraft.nbt.TagParser.parseTag("{block_state:{Name:\"minecraft:magma_block\"},transformation:{left_rotation:[0f,0f,0f,1f],right_rotation:[0f,0f,0f,1f],scale:[9f,9f,9f],translation:[-4.5f,-4.5f,-4.5f]},view_range:8f,brightness:{sky:15,block:15}}");
            ball = net.minecraft.world.entity.EntityType.BLOCK_DISPLAY.create(l);
            ball.load(tag);
        } catch (Exception ex) {
            org.apache.logging.log4j.LogManager.getLogger().warn("meteor display failed", ex);
        }
        final net.minecraft.world.entity.Entity meteor = ball;
        if (meteor != null) {
            Combat.later(t0, () -> {
                meteor.setPos(start.x, start.y, start.z);
                l.addFreshEntity(meteor);
            });
        }
        for (int t = 0; t <= dur; t++) {
            final double k = t / (double) dur;
            final int tt = t;
            Combat.later(t0 + t, () -> {
                Vec3 pos = start.add(target.subtract(start).scale(k * k * 0.4 + k * 0.6));
                if (meteor != null) {
                    meteor.setPos(pos.x, pos.y, pos.z);
                    meteor.setYRot(tt * 11f);
                    meteor.setXRot(tt * 7f);
                }
                // overrideLimiter: the meteor is far away, normal particles only reach 32 blocks
                l.sendParticles(p, ParticleTypes.FLAME, true, pos.x, pos.y, pos.z, 50, 4.0, 4.0, 4.0, 0.1);
                l.sendParticles(p, ParticleTypes.LARGE_SMOKE, true, pos.x - 8, pos.y + 8, pos.z - 6, 24, 3.0, 3.0, 3.0, 0.03);
                l.sendParticles(p, ParticleTypes.LAVA, true, pos.x, pos.y, pos.z, 12, 3.0, 3.0, 3.0, 0.0);
                l.sendParticles(p, ParticleTypes.END_ROD, true, pos.x, pos.y, pos.z, 12, 2.5, 2.5, 2.5, 0.15);
            });
        }
        Combat.later(t0 + dur + 2, () -> {
            if (meteor != null) meteor.discard();
            for (int i = 0; i < 4; i++) l.sendParticles(ParticleTypes.EXPLOSION_EMITTER, cx + (i - 1.5) * 3, y0 - 4, cz, 1, 0, 0, 0, 0);
            l.sendParticles(ParticleTypes.FLAME, cx, y0 - 3, cz, 220, 6, 2, 6, 0.25);
            l.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, cx, y0 - 3, cz, 40, 5, 2, 5, 0.05);
            sfx(p, SoundEvents.GENERIC_EXPLODE, 3f, 0.55f);
            sfx(p, SoundEvents.LIGHTNING_BOLT_THUNDER, 2f, 0.7f);
        });
    }

    /** first time through a kingdom's gate: fly in over it and show its name */
    public static void kingdom(ServerPlayer p, Sites.Region r) {
        ServerLevel l = p.serverLevel();
        double cx = r == Sites.Region.PEAKS ? Sites.PEAK_CENTRE[0] : r.cx, cz = r.cz;
        Vec3 b = p.position();
        Vec3 in = v(cx - b.x, 0, cz - b.z);
        in = in.lengthSqr() < 1 ? v(0, 0, 1) : in.normalize();
        double gy = Math.max(b.y, groundAt(l, b.x, b.z));
        String line = switch (r) {
            case SAINT -> "Every race of the Frontier shares these streets.";
            case DOCKS -> "The tide brings food, gold and gossip to the docks.";
            case PEAKS -> "Above the snow line, the dragonkin keep their forges burning.";
            case FOREST -> "Elves and dark elves keep the old magic among the branches.";
            case HELL -> "The oni burn wood and coal so the others can survive winter.";
        };
        Cut c = new Cut()
                .at(b.subtract(in.scale(14)).add(0, 6, 0), b.add(in.scale(30)).add(0, 8, 0), 0, 70f)
                .at(b.add(in.scale(6)).add(0, 15, 0), b.add(in.scale(60)).add(0, 12, 0), 70, 72f)
                .at(b.add(in.scale(42)).add(0, 28, 0), v(cx, r.y + 12, cz), 80, 74f)
                .say(line, 10, 100)
                .title(r.title, r.subtitle, 30, 100);
        play(p, c, null);
    }

    /** the first time the star-walker steps into the Saint's throne hall */
    public static void saint(ServerPlayer p) {
        Vec3 throne = v(0.5, 77.5, -17.5);
        Cut c = new Cut()
                .at(v(0.5, 81, -3), throne.add(0, 1, 0), 0, 62f)
                .at(v(0.5, 79, -9), throne.add(0, 1.3, 0), 80, 52f)
                .hold(30)
                .at(v(3.2, 78.4, -12.5), throne.add(0, 1.6, 0), 50, 42f)
                .say("A hush falls over the hall.", 5, 60)
                .say("The Saint: Another star-walker. It has been a long time since the sky gave us one.", 70, 90)
                .say("The Saint: Speak with my people. They will tell you what the sky left out.", 165, 70)
                .title("The Saint", "Ruler of the Saint Capital Kingdom", 20, 80);
        play(p, c, null);
    }

    /** a boss has just appeared: circle it, show its name */
    public static void bossIntro(ServerPlayer p, LivingEntity boss, String title, String sub, String line, Runnable after) {
        Vec3 c = boss.position().add(0, boss.getBbHeight() * 0.55, 0);
        double r = 8 + boss.getBbWidth() * 2.2;
        Cut cut = new Cut().orbit(c, r, boss.getBbHeight() * 0.25, 200, 340, 100, 0, 66f)
                .at(c.add(Math.cos(Math.toRadians(340)) * r * 0.55, boss.getBbHeight() * 0.15, Math.sin(Math.toRadians(340)) * r * 0.55), c.add(0, boss.getBbHeight() * 0.2, 0), 26, 52f)
                .say(line, 6, 90)
                .title(title, sub, 36, 80);
        play(p, cut, after);
    }

    /** short banner after a boss falls */
    public static void victory(ServerPlayer p, String boss) {
        Vec3 c = p.position().add(0, 1.2, 0);
        Cut cut = new Cut().orbit(c, 4.5, 0.6, 250, 330, 70, 0.2, 60f)
                .say("The silence after the storm.", 6, 50)
                .title("VICTORY", boss + " is defeated", 6, 64);
        play(p, cut, null);
    }

    /** the Kraken coils around the ship and drags it down */
    public static void krakenDrag(ServerPlayer p, LivingEntity kraken, Runnable after) {
        Vec3 c = kraken.position().add(0, 3, 0);
        Cut cut = new Cut()
                .at(p.position().add(5, 3, 7), c.add(0, 4, 0), 0, 68f)
                .at(p.position().add(-3, 1.2, 6), p.position().add(0, 1, 0), 40, 58f)
                .at(p.position().add(0, 9, 3), p.position().add(0, -4, 0), 50, 70f)
                .hold(20)
                .say("The Kraken's arms close around the hull.", 5, 50)
                .say("The lake swallows the light.", 60, 50)
                .say("...and then the water is gone. Only stone, and the dark.", 105, 50)
                .title("DRAGGED UNDER", "The Kraken's domain", 30, 80);
        play(p, cut, after);
    }

    /** the first loss: the Kraken overwhelms you and you fall into somewhere very old */
    public static void krakenDefeat(ServerPlayer p, LivingEntity kraken, Runnable after) {
        Vec3 c = p.position().add(0, 1.2, 0);
        Cut cut = new Cut()
                .at(c.add(6, 2, 6), kraken.position().add(0, 5, 0), 0, 70f)
                .at(c.add(3, 1, 4), c.add(0, 0.5, 0), 40, 55f)
                .at(c.add(0, 5, 1), c.add(0, -2, 0), 40, 64f)
                .say("Too strong. Far too strong.", 5, 45)
                .say("The cavern floor gives way beneath you.", 55, 50)
                .say("You fall for a long time.", 100, 40);
        play(p, cut, after);
    }

    public static void cityArrive(ServerPlayer p) {
        double cx = Sites.ANCIENT_CITY[0], cz = Sites.ANCIENT_CITY[1];
        double y = Sites.CITY_FLOOR + 1;
        Cut cut = new Cut()
                .at(v(cx + 18, y + 22, cz + 18), v(cx, y, cz), 0, 70f)
                .at(v(cx + 10, y + 9, cz + 10), v(p.getX(), p.getY() + 1, p.getZ()), 80, 60f)
                .say("You wake among ruins older than any kingdom.", 8, 80)
                .say("Somewhere in this city is a way back.", 95, 70)
                .title("THE SUNKEN ARCHIVE", "An ancient city beneath the lake", 20, 100);
        play(p, cut, null);
    }

    public static void gauntlet(ServerPlayer p) {
        Vec3 c = p.position().add(0, 1.0, 0);
        Cut cut = new Cut().orbit(c, 3.2, 0.8, 90, 300, 90, 0.4, 56f)
                .say("The gauntlet is warm, and covered in scales.", 5, 60)
                .say("It remembers the sea. Press C and so will you.", 72, 60)
                .title("SEA BEAST", "A new form awakens", 10, 80);
        play(p, cut, null);
        Combat.later(30, () -> ((ServerLevel) p.level()).sendParticles(ParticleTypes.BUBBLE_POP, p.getX(), p.getY() + 1, p.getZ(), 60, 0.8, 1, 0.8, 0.2));
    }

    public static void ending(ServerPlayer p) {
        Cut cut = new Cut()
                .at(v(0.5, 80, -8), v(0.5, 78, -17), 0, 60f)
                .at(v(0.5, 120, -2), v(0.5, 78, -17), 100, 66f)
                .at(v(0.5, 260, 6), v(0.5, 0, 0), 120, 74f)
                .say("The gate stands open. The way home is yours.", 10, 100)
                .say("Or the Frontier, if you would rather stay.", 120, 80)
                .title("THE END", "...for now", 150, 120);
        play(p, cut, null);
    }

    // ================================================================ triggers

    /** called every second per player */
    public static void tick(ServerPlayer p) {
        if (busy(p)) return;
        if (!Journal.flag(p, "cut_saint") && Sites.dist(p.getX(), p.getZ(), 0.5, -17.5) < 13 && Math.abs(p.getY() - 77) < 6) {
            Journal.setFlag(p, "cut_saint");
            saint(p);
            return;
        }
        if (Journal.flag(p, "got_gauntlet") && !Journal.flag(p, "cut_gauntlet")) {
            Journal.setFlag(p, "cut_gauntlet");
            gauntlet(p);
            return;
        }
        if (Journal.flag(p, "story_complete") && !Journal.flag(p, "cut_ending")) {
            Journal.setFlag(p, "cut_ending");
            ending(p);
        }
    }

    public static void arrived(ServerPlayer p) {
        Combat.later(60, () -> {
            if (!p.isAlive() || p.isRemoved()) return;
            intro(p);
        });
    }
}
