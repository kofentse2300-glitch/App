package dev.saint.boss;

import dev.saint.combat.Combat;
import dev.saint.cut.Cuts;
import dev.saint.entity.Ents;
import dev.saint.entity.Kind;
import dev.saint.entity.SfMonster;
import dev.saint.entity.SpireEntity;
import dev.saint.story.Journal;
import dev.saint.story.Quests;
import dev.saint.story.Story;
import dev.saint.world.Sites;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.BossEvent;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Vector3f;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

/** The six bosses: arenas, phases, telegraphed attacks, and the Kraken's three-stage story. */
public final class Bosses {
    private Bosses() {
    }

    public enum A {
        SLAM(1), SWEEP(1), SPOUT(1), TIDAL(2), INK(2), FRENZY(3),
        BREATH(1), ICE_LINE(1), LEAP(1), BLIZZARD(2),
        ROOT_LINE(1), SPORE(1), SPRITES(1), BRAMBLE(2),
        SHOCKWAVE(1), CHARGE(1), PILLARS(1), ONI(2),
        BEAM(1), ORBS(1), PULL(2), EYES(2),
        RIFTS(1), TELE_STRIKE(1), BURST(1), CRAWLERS(2);
        final int minPhase;

        A(int p) {
            minPhase = p;
        }
    }

    private static final Map<Kind, A[]> SETS = new EnumMap<>(Kind.class);

    static {
        SETS.put(Kind.KRAKEN, new A[]{A.SLAM, A.SWEEP, A.SPOUT, A.TIDAL, A.INK, A.FRENZY});
        SETS.put(Kind.GLACIERFANG, new A[]{A.BREATH, A.ICE_LINE, A.LEAP, A.BLIZZARD});
        SETS.put(Kind.HEARTWOOD_WRAITH, new A[]{A.ROOT_LINE, A.SPORE, A.SPRITES, A.BRAMBLE});
        SETS.put(Kind.OLD_ONI_WARLORD, new A[]{A.SHOCKWAVE, A.CHARGE, A.PILLARS, A.ONI});
        SETS.put(Kind.ELDRITCH_WATCHER, new A[]{A.BEAM, A.ORBS, A.PULL, A.EYES});
        SETS.put(Kind.VOID_HERALD, new A[]{A.RIFTS, A.TELE_STRIKE, A.BURST, A.CRAWLERS});
    }

    public static final class State {
        public final ServerBossEvent bar;
        public Vec3 home;
        int cd = 50, busy, phase = 1;
        A last;
        boolean enraged;
        boolean transition;

        State(SfMonster m) {
            bar = new ServerBossEvent(m.getDisplayName(), BossEvent.BossBarColor.RED, BossEvent.BossBarOverlay.NOTCHED_10);
            home = m.position();
        }
    }

    // ================================================================ spawning and arenas

    private record Arena(String flag, Kind kind, int stage, double x, double z, double y, double radius, boolean anyY, double hp) {
    }

    private static final int D = Sites.D;
    private static final Arena[] ARENAS = {
            new Arena("boss_kraken_1", Kind.KRAKEN, 1, 0.5, D + 230.5, Sites.SEA + 4, 80, true, 1.0),
            new Arena("boss_kraken_2", Kind.KRAKEN, 2, Sites.KRAKEN_DOMAIN[0] + 0.5, Sites.KRAKEN_DOMAIN[1] + 0.5, Sites.DOMAIN_FLOOR + 7, 60, true, 0.66),
            new Arena("boss_kraken_3", Kind.KRAKEN, 3, 0.5, D + 230.5, Sites.SEA + 4, 80, true, 0.55),
            new Arena("boss_glacierfang", Kind.GLACIERFANG, 1, Sites.PEAK_CENTRE[0] + 0.5, Sites.PEAK_CENTRE[1] + 0.5, Double.NaN, 55, true, 1.0),
            new Arena("boss_heartwood", Kind.HEARTWOOD_WRAITH, 1, -D + 0.5, 0.5, Double.NaN, 55, true, 1.0),
            new Arena("boss_warlord", Kind.OLD_ONI_WARLORD, 1, Sites.OLD_HELL[0] + 0.5, Sites.OLD_HELL[1] + 0.5, Double.NaN, 55, true, 1.0),
            new Arena("boss_watcher", Kind.ELDRITCH_WATCHER, 1, Sites.OBSERVATORY[0] + 0.5, Sites.OBSERVATORY[1] + 0.5, Sites.OBS_Y + 8, 55, true, 1.0),
            new Arena("boss_herald", Kind.VOID_HERALD, 1, Sites.ABYSS[0] + 0.5, Sites.ABYSS[1] + 0.5, Sites.ABYSS_FLOOR + 2, 55, true, 1.0),
    };

    private static final Map<String, Long> SPAWNED_AT = new HashMap<>();

    /** every second per player: if the quest asks for a boss and the player has walked into its arena, it appears */
    public static void arenas(ServerPlayer p) {
        if (Cuts.busy(p)) return;
        for (Arena a : ARENAS) {
            if (!currentFlagIs(p, a.flag)) continue;
            double d = Sites.dist(p.getX(), p.getZ(), a.x, a.z);
            if (d > a.radius) continue;
            if (a.kind == Kind.KRAKEN && a.stage == 2 && p.getY() > 45) continue;
            if (a.kind == Kind.KRAKEN && a.stage != 2 && p.getY() < 45) continue;
            ServerLevel l = p.serverLevel();
            long last = SPAWNED_AT.getOrDefault(p.getUUID() + a.flag, -100000L);
            if (Combat.now - last < 600) continue;
            if (!l.getEntitiesOfClass(SfMonster.class, new AABB(a.x - 150, -64, a.z - 150, a.x + 150, 400, a.z + 150), m -> m.kind() == a.kind).isEmpty()) continue;
            SPAWNED_AT.put(p.getUUID() + a.flag, Combat.now);
            double y = Double.isNaN(a.y) ? l.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, (int) a.x, (int) a.z) + 1 : a.y;
            spawn(l, a.kind, new Vec3(a.x, y, a.z), a.stage, a.hp);
        }
    }

    private static boolean currentFlagIs(ServerPlayer p, String flag) {
        for (Quests.Quest q : Quests.ALL.values()) {
            var st = Story.current(p, q);
            if (st != null && st.type() == Quests.Type.FLAG && flag.equals(st.arg())) return true;
        }
        return false;
    }

    private static String[] intro(Kind k, int stage) {
        return switch (k) {
            case KRAKEN -> new String[]{"THE KRAKEN", stage == 1 ? "Terror of the Salt Sea" : stage == 2 ? "Master of the Hollow Deep" : "The Deep Returns",
                    stage == 1 ? "The water goes still. Then the whole lake rises." : stage == 2 ? "In its own dark, the Kraken is far worse." : "You are not the same traveller who fell."};
            case GLACIERFANG -> new String[]{"GLACIERFANG", "The Frost Wyrm of Didan Peaks", "Frost pours from the summit like breath from a sleeping god."};
            case HEARTWOOD_WRAITH -> new String[]{"THE HEARTWOOD WRAITH", "Corrupted Guardian of the Elder Grove", "The oldest tree in the forest has learned to walk."};
            case OLD_ONI_WARLORD -> new String[]{"HOLLOW ONI WARLORD", "Last Lord of the Haunted Kingdom", "The throne is empty. The lord is not."};
            case ELDRITCH_WATCHER -> new String[]{"THE ELDRITCH WATCHER", "It sees every star at once", "Something up there has noticed you back."};
            default -> new String[]{"THE VOID HERALD", "Keeper of the Gate", "The gate hums. Its keeper steps out of the dark."};
        };
    }

    public static SfMonster spawn(ServerLevel l, Kind k, Vec3 at, int stage, double hpFrac) {
        SfMonster m = Ents.MON.get(k).get().create(l);
        if (m == null) return null;
        m.moveTo(at.x, at.y, at.z, l.random.nextFloat() * 360f, 0);
        m.getPersistentData().putInt("ks", stage);
        m.setPersistenceRequired();
        m.finalizeSpawn(l, l.getCurrentDifficultyAt(m.blockPosition()), MobSpawnType.EVENT, null, null);
        m.setHealth((float) (m.getMaxHealth() * hpFrac));
        m.setInvulnerable(true);
        m.setNoAi(true);
        l.addFreshEntity(m);
        String[] t = intro(k, stage);
        Runnable go = () -> {
            if (m.isAlive()) {
                m.setInvulnerable(false);
                m.setNoAi(false);
            }
        };
        boolean any = false;
        for (ServerPlayer p : l.players()) {
            if (p.distanceToSqr(m) > 70 * 70 || p.isSpectator()) continue;
            any = true;
            Cuts.bossIntro(p, m, t[0], t[1], t[2], go);
        }
        Combat.later(any ? 400 : 5, go);
        return m;
    }

    // ================================================================ the brain

    private static ServerPlayer target(SfMonster m) {
        if (m.getTarget() instanceof ServerPlayer p && p.isAlive() && !p.isSpectator() && !p.isCreative()) return p;
        var near = m.level().getNearestPlayer(m.getX(), m.getY(), m.getZ(), 64, e -> e instanceof ServerPlayer sp && !sp.isCreative() && !sp.isSpectator() && sp.isAlive());
        return near instanceof ServerPlayer sp ? sp : null;
    }

    private static int stage(SfMonster m) {
        return Math.max(1, m.getPersistentData().getInt("ks"));
    }

    public static void tick(SfMonster m) {
        if (!(m.level() instanceof ServerLevel l)) return;
        if (m.getPersistentData().getBoolean("gone")) {
            // a stage that already handed the fight on; it may have been saved and reloaded since
            m.discard();
            return;
        }
        State s = m.boss;
        if (s == null) {
            s = m.boss = new State(m);
            m.restrictTo(m.blockPosition(), 60);
        }
        s.bar.setProgress(Mth.clamp(m.getHealth() / m.getMaxHealth(), 0f, 1f));
        if (m.tickCount % 10 == 0) syncBar(l, m, s);
        if (m.isNoAi() || m.isInvulnerable() || s.transition) return;
        ServerPlayer p = target(m);
        if (p == null) return;
        if (m.getTarget() != p) m.setTarget(p);
        Kind k = m.kind();
        float f = m.getHealth() / m.getMaxHealth();
        // phases count down from the health the fight started with
        int ph = f > 0.66f ? 1 : f > 0.33f ? 2 : 3;
        if (k == Kind.KRAKEN) {
            int st = stage(m);
            ph = Math.max(ph, st);
            if (krakenFlow(m, s, l, st, f)) return;
        }
        if (ph > s.phase) phaseUp(m, s, l, ph);
        if (k == Kind.KRAKEN) hover(m, s, p);
        if (s.busy > 0) {
            s.busy--;
            if (!k.flying && k != Kind.GLACIERFANG) {
                m.getNavigation().stop();
                m.setDeltaMovement(0, m.getDeltaMovement().y, 0);
            }
            return;
        }
        if (--s.cd > 0) return;
        A a = pick(m, s);
        s.last = a;
        int dur = run(m, s, p, a);
        s.busy = dur;
        s.cd = (s.phase == 1 ? 70 : s.phase == 2 ? 52 : 38) + l.random.nextInt(14);
    }

    private static void syncBar(ServerLevel l, SfMonster m, State s) {
        for (ServerPlayer p : l.players()) {
            boolean near = p.distanceToSqr(m) < 110 * 110;
            if (near) s.bar.addPlayer(p);
            else s.bar.removePlayer(p);
        }
    }

    private static A pick(SfMonster m, State s) {
        A[] set = SETS.get(m.kind());
        for (int i = 0; i < 12; i++) {
            A a = set[m.getRandom().nextInt(set.length)];
            if (a.minPhase <= s.phase && a != s.last) return a;
        }
        return set[0];
    }

    private static void phaseUp(SfMonster m, State s, ServerLevel l, int ph) {
        s.phase = ph;
        s.bar.setColor(ph == 2 ? BossEvent.BossBarColor.YELLOW : BossEvent.BossBarColor.PURPLE);
        l.playSound(null, m.getX(), m.getY(), m.getZ(), SoundEvents.ENDER_DRAGON_GROWL, SoundSource.HOSTILE, 4f, 0.7f);
        l.sendParticles(ParticleTypes.EXPLOSION_EMITTER, m.getX(), m.getY() + m.getBbHeight() * 0.5, m.getZ(), 1, 0, 0, 0, 0);
        l.sendParticles(ParticleTypes.END_ROD, m.getX(), m.getY() + m.getBbHeight() * 0.5, m.getZ(), 60, 1.5, 1.5, 1.5, 0.2);
        s.cd = Math.max(s.cd, 40);
        for (ServerPlayer p : l.players())
            if (p.distanceToSqr(m) < 80 * 80) p.displayClientMessage(Component.literal(ph == 2 ? "The " + m.getDisplayName().getString() + " is growing angry..." : "The " + m.getDisplayName().getString() + " is desperate!"), true);
        if (m.kind() == Kind.OLD_ONI_WARLORD && ph == 3 && !s.enraged) {
            s.enraged = true;
            m.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MOVEMENT_SPEED).setBaseValue(m.kind().speed * 1.35);
        }
    }

    private static void hover(SfMonster m, State s, ServerPlayer p) {
        double t = m.tickCount;
        Vec3 want = s.home.add(Math.cos(t / 70.0) * 7, 1.5 + Math.sin(t / 45.0) * 1.5, Math.sin(t / 70.0) * 7);
        Vec3 d = want.subtract(m.position());
        m.setPos(m.position().add(d.scale(0.06)));
        m.setDeltaMovement(Vec3.ZERO);
        Vec3 look = p.position().subtract(m.position());
        float yaw = (float) (Mth.atan2(look.z, look.x) * Mth.RAD_TO_DEG) - 90f;
        m.setYRot(yaw);
        m.yBodyRot = yaw;
        m.yHeadRot = yaw;
    }

    // ================================================================ the Kraken's story

    /** returns true when it is taking over the boss for this tick */
    private static boolean krakenFlow(SfMonster m, State s, ServerLevel l, int st, float f) {
        if (st == 1 && f <= 0.66f) {
            s.transition = true;
            m.setInvulnerable(true);
            m.getPersistentData().putBoolean("gone", true);
            var around = l.players().stream().filter(p -> p.distanceToSqr(m) < 90 * 90 && !p.isSpectator()).toList();
            if (around.isEmpty()) {
                s.transition = false;
                m.setInvulnerable(false);
                return false;
            }
            for (ServerPlayer p : around) {
                Cuts.krakenDrag(p, m, () -> {
                    double x = Sites.KRAKEN_DOMAIN[0] + 0.5, z = Sites.KRAKEN_DOMAIN[1] + 0.5;
                    p.teleportTo(l, x, Sites.DOMAIN_FLOOR + 1, z, 0, 0);
                    p.fallDistance = 0;
                    p.setHealth(p.getMaxHealth());
                    Story.setFlag(p, "boss_kraken_1");
                    m.discard();
                });
            }
            Combat.later(260, m::discard);
            return true;
        }
        if (st == 2 && f <= 0.12f) {
            s.transition = true;
            m.setInvulnerable(true);
            m.getPersistentData().putBoolean("gone", true);
            var around = l.players().stream().filter(p -> p.distanceToSqr(m) < 90 * 90 && !p.isSpectator()).toList();
            for (ServerPlayer p : around) {
                Cuts.krakenDefeat(p, m, () -> {
                    p.teleportTo(l, Sites.ANCIENT_CITY[0] + 0.5, Sites.CITY_FLOOR + 1, Sites.ANCIENT_CITY[1] + 0.5, 0, 0);
                    p.fallDistance = 0;
                    p.setHealth(p.getMaxHealth());
                    Story.setFlag(p, "boss_kraken_2");
                    Cuts.cityArrive(p);
                    m.discard();
                });
            }
            Combat.later(230, m::discard);
            if (around.isEmpty()) m.discard();
            return true;
        }
        return false;
    }

    /** a kraken in its first two stages cannot be killed by a single big hit */
    @SubscribeEvent
    public static void hurt(LivingHurtEvent e) {
        if (e.getEntity() instanceof SfMonster m && m.kind() == Kind.KRAKEN && stage(m) < 3 && e.getAmount() >= m.getHealth())
            e.setAmount(Math.max(0, m.getHealth() - 1));
    }

    @SubscribeEvent
    public static void died(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof SfMonster m) || !m.kind().isBoss() || !(m.level() instanceof ServerLevel l)) return;
        String flag = switch (m.kind()) {
            case KRAKEN -> "boss_kraken_3";
            case GLACIERFANG -> "boss_glacierfang";
            case HEARTWOOD_WRAITH -> "boss_heartwood";
            case OLD_ONI_WARLORD -> "boss_warlord";
            case ELDRITCH_WATCHER -> "boss_watcher";
            default -> "boss_herald";
        };
        String name = m.getDisplayName().getString();
        org.apache.logging.log4j.LogManager.getLogger().info("BOSS died {} -> {}", m.kind().id(), flag);
        for (ServerPlayer p : l.players()) {
            if (p.distanceToSqr(m) > 100 * 100 || p.isSpectator()) continue;
            Story.setFlag(p, flag);
            Journal.setFlag(p, "killed_" + m.kind().id());
            Cuts.victory(p, name);
        }
        l.sendParticles(ParticleTypes.EXPLOSION_EMITTER, m.getX(), m.getY() + m.getBbHeight() * 0.5, m.getZ(), 3, 1.5, 1.5, 1.5, 0);
    }

    /** tests: how many attacks have been fired */
    public static int ran;

    /** tests: fires every attack of this boss once, one after another, at the nearest player */
    public static void debugAll(SfMonster m) {
        A[] set = SETS.get(m.kind());
        if (set == null) return;
        Combat.later(5, () -> {
            if (m.boss != null) m.boss.cd = 100000;
        });
        for (int i = 0; i < set.length; i++) {
            final A a = set[i];
            Combat.later(15 + i * 50, () -> {
                ServerPlayer p = target(m);
                if (p == null || !m.isAlive() || m.boss == null) return;
                m.boss.phase = 3;
                m.boss.cd = 100000;
                ran++;
                m.boss.busy = run(m, m.boss, p, a);
            });
        }
    }

    // ================================================================ primitives

    private static final DustParticleOptions RED = new DustParticleOptions(new Vector3f(1f, 0.15f, 0.1f), 1.3f);

    private static void hurtP(SfMonster m, ServerPlayer p, float dmg, Vec3 from) {
        if (Cuts.busy(p) || p.isCreative() || p.isSpectator()) return;
        p.invulnerableTime = 0;
        p.hurt(m.damageSources().mobAttack(m), dmg);
        Vec3 d = p.position().subtract(from);
        double len = Math.max(0.1, Math.sqrt(d.x * d.x + d.z * d.z));
        p.setDeltaMovement(p.getDeltaMovement().add(d.x / len * 0.7, 0.45, d.z / len * 0.7));
        p.hurtMarked = true;
    }

    private static void dustRing(ServerLevel l, Vec3 c, double r, int n) {
        for (int i = 0; i < n; i++) {
            double a = i * Math.PI * 2 / n;
            l.sendParticles(RED, c.x + Math.cos(a) * r, c.y + 0.15, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
    }

    /** telegraphs a ground circle, then hurts everyone still standing in it */
    private static void ring(SfMonster m, Vec3 c, double r, int windup, float dmg, ParticleOptions fire, Consumer<ServerPlayer> fx, boolean jumpDodge) {
        ServerLevel l = (ServerLevel) m.level();
        for (int t = 0; t < windup; t += 3) {
            final double k = (t + 3.0) / windup;
            Combat.later(t, () -> {
                if (!m.isAlive()) return;
                dustRing(l, c, r, (int) Math.max(14, r * 5));
                dustRing(l, c, r * Mth.clamp(k, 0.1, 1), (int) Math.max(10, r * 3));
            });
        }
        Combat.later(windup, () -> {
            if (!m.isAlive()) return;
            l.sendParticles(fire, c.x, c.y + 0.4, c.z, (int) (r * 14), r * 0.5, 0.4, r * 0.5, 0.12);
            l.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y + 0.4, c.z, 2, r * 0.3, 0.2, r * 0.3, 0);
            l.playSound(null, c.x, c.y, c.z, SoundEvents.GENERIC_EXPLODE, SoundSource.HOSTILE, 1.6f, 0.8f);
            for (ServerPlayer p : l.players()) {
                double dx = p.getX() - c.x, dz = p.getZ() - c.z;
                if (dx * dx + dz * dz > r * r || Math.abs(p.getY() - c.y) > 4) continue;
                if (jumpDodge && !p.onGround() && p.getVehicle() == null && p.getY() - c.y > 0.6) continue;
                hurtP(m, p, dmg, c);
                if (fx != null) fx.accept(p);
            }
        });
    }

    private static void line(SfMonster m, Vec3 from, Vec3 dir, double len, double width, int windup, float dmg, ParticleOptions fire, Consumer<ServerPlayer> fx) {
        ServerLevel l = (ServerLevel) m.level();
        Vec3 d = new Vec3(dir.x, 0, dir.z).normalize();
        for (int t = 0; t < windup; t += 3)
            Combat.later(t, () -> {
                if (!m.isAlive()) return;
                for (double u = 1; u < len; u += 1.5) {
                    Vec3 q = from.add(d.scale(u));
                    l.sendParticles(RED, q.x + (m.getRandom().nextDouble() - 0.5) * width, q.y + 0.2, q.z + (m.getRandom().nextDouble() - 0.5) * width, 1, 0, 0, 0, 0);
                }
            });
        Combat.later(windup, () -> {
            if (!m.isAlive()) return;
            for (double u = 1; u < len; u += 1.2) {
                Vec3 q = from.add(d.scale(u));
                l.sendParticles(fire, q.x, q.y + 0.5, q.z, 3, width * 0.3, 0.4, width * 0.3, 0.05);
            }
            for (ServerPlayer p : l.players()) {
                Vec3 rel = p.position().subtract(from);
                double along = rel.x * d.x + rel.z * d.z;
                double side = Math.abs(rel.x * d.z - rel.z * d.x);
                if (along < 0 || along > len || side > width / 2 + 0.4 || Math.abs(rel.y) > 4) continue;
                hurtP(m, p, dmg, from);
                if (fx != null) fx.accept(p);
            }
        });
    }

    private static void cone(SfMonster m, Vec3 from, Vec3 dir, double len, double halfDeg, int windup, float dmg, ParticleOptions fire, Consumer<ServerPlayer> fx) {
        ServerLevel l = (ServerLevel) m.level();
        Vec3 d = new Vec3(dir.x, 0, dir.z).normalize();
        for (int t = 0; t < windup; t += 3)
            Combat.later(t, () -> {
                if (!m.isAlive()) return;
                for (int i = -4; i <= 4; i++) {
                    Vec3 e = rot(d, halfDeg * i / 4.0);
                    for (double u = 2; u <= len; u += 3) l.sendParticles(RED, from.x + e.x * u, from.y + 0.2, from.z + e.z * u, 1, 0, 0, 0, 0);
                }
            });
        Combat.later(windup, () -> {
            if (!m.isAlive()) return;
            for (int i = -4; i <= 4; i++) {
                Vec3 e = rot(d, halfDeg * i / 4.0);
                for (double u = 2; u <= len; u += 2) l.sendParticles(fire, from.x + e.x * u, from.y + 0.8, from.z + e.z * u, 2, 0.3, 0.3, 0.3, 0.05);
            }
            for (ServerPlayer p : l.players()) {
                Vec3 rel = p.position().subtract(from);
                double dist = Math.sqrt(rel.x * rel.x + rel.z * rel.z);
                if (dist > len || dist < 0.1 || Math.abs(rel.y) > 5) continue;
                double ang = Math.toDegrees(Math.acos(Mth.clamp((rel.x * d.x + rel.z * d.z) / dist, -1, 1)));
                if (ang > halfDeg) continue;
                hurtP(m, p, dmg, from);
                if (fx != null) fx.accept(p);
            }
        });
    }

    private static Vec3 rot(Vec3 v, double deg) {
        double a = Math.toRadians(deg), c = Math.cos(a), s = Math.sin(a);
        return new Vec3(v.x * c - v.z * s, v.y, v.x * s + v.z * c);
    }

    /** spikes erupt along a line toward `dir`, one after another */
    private static void spireLine(SfMonster m, Vec3 from, Vec3 dir, int count, double gap, int windup, float dmg) {
        ServerLevel l = (ServerLevel) m.level();
        Vec3 d = new Vec3(dir.x, 0, dir.z).normalize();
        line(m, from, d, count * gap + 1, 1.6, windup, 0f, ParticleTypes.SNOWFLAKE, null);
        for (int i = 1; i <= count; i++) {
            final int n = i;
            Combat.later(windup + i * 2, () -> {
                if (!m.isAlive()) return;
                Vec3 q = from.add(d.scale(n * gap));
                var sp = SpireEntity.make(l, q.x, q.y - 0.2, q.z, 3.2f, 0.7f, 34, dmg, null);
                sp.vsPlayers = true;
            });
        }
    }

    private static void spireRing(SfMonster m, Vec3 c, double r, int n, int windup, float dmg) {
        ServerLevel l = (ServerLevel) m.level();
        for (int t = 0; t < windup; t += 3) Combat.later(t, () -> {
            if (m.isAlive()) dustRing(l, c, r, 24);
        });
        for (int i = 0; i < n; i++) {
            final double a = i * Math.PI * 2 / n;
            Combat.later(windup + i, () -> {
                if (!m.isAlive()) return;
                var sp = SpireEntity.make(l, c.x + Math.cos(a) * r, c.y - 0.2, c.z + Math.sin(a) * r, 3.4f, 0.75f, 34, dmg, null);
                sp.vsPlayers = true;
            });
        }
    }

    private static void summon(SfMonster m, Kind k, int n, Vec3 around) {
        ServerLevel l = (ServerLevel) m.level();
        int have = l.getEntitiesOfClass(SfMonster.class, m.getBoundingBox().inflate(40), x -> !x.kind().isBoss()).size();
        for (int i = 0; i < n && have < 8; i++, have++) {
            double a = l.random.nextDouble() * Math.PI * 2, d = 3 + l.random.nextDouble() * 4;
            SfMonster s = Ents.MON.get(k).get().create(l);
            if (s == null) continue;
            double y = k.flying ? around.y + 1.5 : around.y;
            s.moveTo(around.x + Math.cos(a) * d, y, around.z + Math.sin(a) * d, l.random.nextFloat() * 360f, 0);
            s.finalizeSpawn(l, l.getCurrentDifficultyAt(s.blockPosition()), MobSpawnType.EVENT, null, null);
            l.addFreshEntity(s);
            l.sendParticles(ParticleTypes.POOF, s.getX(), s.getY() + 1, s.getZ(), 12, 0.4, 0.6, 0.4, 0.05);
            if (m.getTarget() != null) s.setTarget(m.getTarget());
        }
    }

    private static void warn(ServerPlayer p, String s) {
        p.displayClientMessage(Component.literal(s), true);
    }

    private static Consumer<ServerPlayer> slow(int ticks) {
        return p -> p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, ticks, 1));
    }

    // ================================================================ the attacks

    /** starts the attack; returns how long the boss stays put */
    private static int run(SfMonster m, State s, ServerPlayer p, A a) {
        ServerLevel l = (ServerLevel) m.level();
        float dm = m.kind().damage;
        Vec3 me = m.position(), you = p.position();
        Vec3 toYou = you.subtract(me);
        Vec3 dir = toYou.lengthSqr() < 0.01 ? new Vec3(0, 0, 1) : toYou.normalize();
        Vec3 mouth = me.add(dir.x * m.getBbWidth() * 0.5, 0, dir.z * m.getBbWidth() * 0.5);
        int ph = s.phase;
        switch (a) {
            // ---- Kraken ----
            case SLAM -> {
                ring(m, you, 5, 28, dm * 0.7f, ParticleTypes.SPLASH, null, false);
                if (ph >= 2) ring(m, you.add(dir.scale(4)), 4, 34, dm * 0.7f, ParticleTypes.SPLASH, null, false);
                return 36;
            }
            case SWEEP -> {
                cone(m, me.with(net.minecraft.core.Direction.Axis.Y, you.y), dir, 20, 42, 30, dm * 0.65f, ParticleTypes.BUBBLE_POP, slow(50));
                return 34;
            }
            case SPOUT -> {
                summon(m, stage(m) == 1 ? Kind.DROWNED_FISHMAN : Kind.DEEP_HUSK, ph >= 2 ? 3 : 2, you);
                return 20;
            }
            case TIDAL -> {
                warn(p, "A tidal wave! Jump!");
                ring(m, me.with(net.minecraft.core.Direction.Axis.Y, you.y), 17, 46, dm * 0.8f, ParticleTypes.SPLASH, slow(40), true);
                return 50;
            }
            case INK -> {
                l.sendParticles(ParticleTypes.SQUID_INK, me.x, me.y + 2, me.z, 140, 6, 3, 6, 0.1);
                for (ServerPlayer q : l.players())
                    if (q.distanceToSqr(m) < 26 * 26) {
                        q.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 80, 0));
                        q.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 0));
                    }
                ring(m, you, 4, 30, dm * 0.6f, ParticleTypes.SQUID_INK, null, false);
                return 34;
            }
            case FRENZY -> {
                for (int i = 0; i < 4; i++) {
                    final int n = i;
                    Combat.later(i * 14, () -> {
                        if (!m.isAlive()) return;
                        Vec3 at = p.position().add((l.random.nextDouble() - 0.5) * 6, 0, (l.random.nextDouble() - 0.5) * 6);
                        ring(m, at, 4, 20, dm * 0.6f, ParticleTypes.SPLASH, null, false);
                    });
                }
                return 80;
            }
            // ---- Glacierfang ----
            case BREATH -> {
                cone(m, mouth, dir, 17, 28, 28, dm * 0.7f, ParticleTypes.SNOWFLAKE, slow(80));
                return 34;
            }
            case ICE_LINE -> {
                spireLine(m, mouth, dir, 8, 2.0, 24, dm * 0.6f);
                if (ph >= 3) {
                    spireLine(m, mouth, rot(dir, 25), 8, 2.0, 24, dm * 0.6f);
                    spireLine(m, mouth, rot(dir, -25), 8, 2.0, 24, dm * 0.6f);
                }
                return 46;
            }
            case LEAP -> {
                Vec3 land = you;
                ring(m, land, 6, 26, dm * 0.8f, ParticleTypes.CLOUD, slow(40), false);
                Combat.later(12, () -> {
                    if (!m.isAlive()) return;
                    Vec3 v = land.subtract(m.position());
                    m.setDeltaMovement(v.x * 0.075, 0.85, v.z * 0.075);
                    m.hurtMarked = true;
                });
                return 30;
            }
            case BLIZZARD -> {
                int bolts = ph >= 3 ? 9 : 6;
                for (int i = 0; i < bolts; i++)
                    Combat.later(i * 9, () -> {
                        if (!m.isAlive()) return;
                        Vec3 at = p.position().add((l.random.nextDouble() - 0.5) * 12, 0, (l.random.nextDouble() - 0.5) * 12);
                        ring(m, at, 3, 20, dm * 0.5f, ParticleTypes.SNOWFLAKE, slow(40), false);
                    });
                l.sendParticles(ParticleTypes.SNOWFLAKE, you.x, you.y + 4, you.z, 200, 9, 3, 9, 0.05);
                return bolts * 9 + 20;
            }
            // ---- Heartwood Wraith ----
            case ROOT_LINE -> {
                spireLine(m, mouth, dir, 9, 2.0, 26, dm * 0.6f);
                if (ph >= 2) spireLine(m, mouth, rot(dir, 22), 9, 2.0, 26, dm * 0.6f);
                if (ph >= 2) spireLine(m, mouth, rot(dir, -22), 9, 2.0, 26, dm * 0.6f);
                return 48;
            }
            case SPORE -> {
                ring(m, you, 6, 30, dm * 0.4f, ParticleTypes.SPORE_BLOSSOM_AIR, q -> q.addEffect(new MobEffectInstance(MobEffects.POISON, 100, 0)), false);
                return 34;
            }
            case SPRITES -> {
                summon(m, Kind.THORN_SPRITE, ph >= 2 ? 4 : 3, me);
                return 24;
            }
            case BRAMBLE -> {
                warn(p, "Get away from its roots!");
                ring(m, me, 9, 40, dm * 0.9f, ParticleTypes.HAPPY_VILLAGER, null, false);
                spireRing(m, me, 9, 14, 40, dm * 0.4f);
                return 46;
            }
            // ---- Hollow Oni Warlord ----
            case SHOCKWAVE -> {
                ring(m, me, 10, 34, dm * 0.8f, ParticleTypes.FLAME, q -> q.setSecondsOnFire(3), false);
                return 40;
            }
            case CHARGE -> {
                double len = Math.min(34, Math.sqrt(toYou.x * toYou.x + toYou.z * toYou.z) + 5);
                Vec3 from = me;
                line(m, from, dir, len, 3.2, 28, dm * 0.9f, ParticleTypes.FLAME, q -> q.setSecondsOnFire(2));
                for (int i = 0; i < 6; i++) Combat.later(28 + i, () -> {
                    if (!m.isAlive()) return;
                    m.setDeltaMovement(dir.x * 1.5, m.getDeltaMovement().y, dir.z * 1.5);
                    m.hurtMarked = true;
                });
                return 40;
            }
            case PILLARS -> {
                int n = ph >= 3 ? 7 : 5;
                for (int i = 0; i < n; i++) {
                    Vec3 at = i == 0 ? you : you.add((l.random.nextDouble() - 0.5) * 12, 0, (l.random.nextDouble() - 0.5) * 12);
                    ring(m, at, 2.6, 28 + i * 3, dm * 0.7f, ParticleTypes.LAVA, q -> q.setSecondsOnFire(3), false);
                }
                return 44;
            }
            case ONI -> {
                summon(m, Kind.BONE_ONI, 2, you);
                summon(m, Kind.EMBER_IMP, 2, you);
                return 24;
            }
            // ---- Eldritch Watcher ----
            case BEAM -> {
                cone(m, me.with(net.minecraft.core.Direction.Axis.Y, you.y), dir, 40, 32, 22, 0f, ParticleTypes.WITCH, null);
                for (int i = 0; i < 9; i++) {
                    final double ang = -30 + i * 7.5;
                    Combat.later(24 + i * 4, () -> {
                        if (!m.isAlive()) return;
                        Vec3 o = m.position().with(net.minecraft.core.Direction.Axis.Y, you.y);
                        Vec3 e = rot(dir, ang);
                        for (double u = 2; u < 40; u += 2) l.sendParticles(ParticleTypes.END_ROD, o.x + e.x * u, o.y + 1, o.z + e.z * u, 1, 0, 0, 0, 0);
                        for (ServerPlayer q : l.players()) {
                            Vec3 rel = q.position().subtract(o);
                            double along = rel.x * e.x + rel.z * e.z, side = Math.abs(rel.x * e.z - rel.z * e.x);
                            if (along > 0 && along < 40 && side < 1.8 && Math.abs(rel.y) < 4) hurtP(m, q, dm * 0.35f, o);
                        }
                    });
                }
                return 70;
            }
            case ORBS -> {
                int n = ph >= 3 ? 7 : 5;
                for (int i = 0; i < n; i++)
                    Combat.later(i * 12, () -> {
                        if (!m.isAlive()) return;
                        ring(m, p.position(), 3, 16, dm * 0.55f, ParticleTypes.WITCH, null, false);
                    });
                return n * 12 + 16;
            }
            case PULL -> {
                warn(p, "Gravity pull! Break away!");
                for (int i = 0; i < 36; i++)
                    Combat.later(i, () -> {
                        if (!m.isAlive()) return;
                        for (ServerPlayer q : l.players()) {
                            if (q.distanceToSqr(m) > 28 * 28 || q.isCreative() || q.isSpectator() || Cuts.busy(q)) continue;
                            Vec3 v = m.position().subtract(q.position()).normalize().scale(0.11);
                            q.setDeltaMovement(q.getDeltaMovement().add(v.x, 0.02, v.z));
                            q.hurtMarked = true;
                        }
                        l.sendParticles(ParticleTypes.PORTAL, m.getX(), m.getY() + 1.5, m.getZ(), 12, 4, 2, 4, 0.5);
                    });
                ring(m, me, 7, 40, dm * 1.0f, ParticleTypes.REVERSE_PORTAL, null, false);
                return 46;
            }
            case EYES -> {
                summon(m, Kind.ELDRITCH_EYE, 2, you.add(0, 2, 0));
                return 22;
            }
            // ---- Void Herald ----
            case RIFTS -> {
                int n = ph >= 3 ? 7 : 5;
                for (int i = 0; i < n; i++) {
                    Vec3 at = i == 0 ? you : you.add((l.random.nextDouble() - 0.5) * 13, 0, (l.random.nextDouble() - 0.5) * 13);
                    ring(m, at, 3, 26 + i * 4, dm * 0.65f, ParticleTypes.REVERSE_PORTAL, q -> q.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 60, 0)), false);
                }
                return 48;
            }
            case TELE_STRIKE -> {
                l.sendParticles(ParticleTypes.PORTAL, me.x, me.y + 2, me.z, 80, 0.6, 1.5, 0.6, 0.6);
                Combat.later(18, () -> {
                    if (!m.isAlive() || !p.isAlive()) return;
                    Vec3 back = p.position().subtract(rot(p.getLookAngle().with(net.minecraft.core.Direction.Axis.Y, 0).normalize(), 0).scale(3.5));
                    m.teleportTo(back.x, p.getY(), back.z);
                    l.sendParticles(ParticleTypes.PORTAL, back.x, back.y + 2, back.z, 80, 0.6, 1.5, 0.6, 0.6);
                    ring(m, m.position(), 5.5, 16, dm * 0.85f, ParticleTypes.REVERSE_PORTAL, null, false);
                });
                return 40;
            }
            case BURST -> {
                spireRing(m, you, 4, 8, 30, dm * 0.6f);
                ring(m, you, 4.5, 30, dm * 0.5f, ParticleTypes.PORTAL, null, false);
                if (ph >= 3) spireRing(m, you, 8, 14, 38, dm * 0.5f);
                return 44;
            }
            case CRAWLERS -> {
                summon(m, Kind.VOID_CRAWLER, 3, you);
                return 24;
            }
        }
        return 20;
    }
}
