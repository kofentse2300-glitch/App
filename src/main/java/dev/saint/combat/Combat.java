package dev.saint.combat;

import dev.saint.Reg;
import dev.saint.entity.SfNpc;
import dev.saint.entity.SpireEntity;
import dev.saint.net.Net;
import dev.saint.story.Journal;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.network.PacketDistributor;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

/** The Star Steel combat engine: combos, abilities, forms and the spires. Runs on the server. */
public final class Combat {
    public static final int NONE = 0, ONI = 1, SEA = 2, DRAGON = 3;
    public static final String[] FORM_NAMES = {"Human", "Oni Fury", "Sea Beast", "Dragon Born"};
    private static final String[] FORM_FLAGS = {"", "form_oni_fury", "form_sea_beast", "form_dragon_born"};

    // Act kinds (client to server)
    public static final int A_ATTACK = 0, A_RUSH = 1, A_STARFALL = 2, A_VOLLEY = 3, A_SPIRES = 4, A_FORM = 5, A_DASH = 6,
            A_CLIMB_ON = 7, A_CLIMB_OFF = 8, A_GLIDE_ON = 9, A_GLIDE_OFF = 10;
    // Anim kinds (server to client)
    public static final int N_SLASH = 1, N_RUSH = 5, N_STARFALL = 6, N_VOLLEY = 7, N_SPIRES = 8, N_DASH = 9, N_FORM = 10,
            N_FORMSET = 11, N_CLIMB_ON = 12, N_CLIMB_OFF = 13, N_GLIDE_ON = 14, N_GLIDE_OFF = 15;

    public static final int RESET = 22;
    private static final float[] BASE = {5f, 5f, 6.5f, 11f};
    private static final float[] ROLL = {0.7f, -0.2f, 2.3f, 1.57f};
    private static final int[] CD = {120, 200, 160, 500, 12};

    public static long now;
    private static final Map<UUID, PS> STATE = new HashMap<>();
    private static final List<Slash> SLASHES = new ArrayList<>();
    private record Task(long at, Runnable r) {
    }

    private static final List<Task> TASKS = new ArrayList<>();
    private static final Random RNG = new Random();

    private Combat() {
    }

    public static PS ps(Player p) {
        return STATE.computeIfAbsent(p.getUUID(), u -> new PS());
    }

    public static void later(int ticks, Runnable r) {
        TASKS.add(new Task(now + ticks, r));
    }

    // ---- who can be hit ----

    public static boolean foeOf(LivingEntity e, LivingEntity by) {
        return e != by && e.isAlive() && !(e instanceof Player) && !(e instanceof SfNpc) && e instanceof Enemy;
    }

    public static boolean unlocked(ServerPlayer p, int f) {
        if (f <= 0 || f > 3) return false;
        if (f == SEA && Journal.flag(p, "got_gauntlet")) return true;
        return Journal.flag(p, FORM_FLAGS[f]);
    }

    public static int unlockMask(ServerPlayer p) {
        int m = 0;
        for (int f = 1; f <= 3; f++) if (unlocked(p, f)) m |= 1 << f;
        return m;
    }

    public static boolean hasBlade(ServerPlayer p) {
        for (ItemStack st : p.getInventory().items) if (st.is(Reg.STAR_STEEL.get())) return true;
        return p.getOffhandItem().is(Reg.STAR_STEEL.get());
    }

    private static boolean holdingBlade(ServerPlayer p) {
        return p.getMainHandItem().is(Reg.STAR_STEEL.get());
    }

    static LivingEntity findTarget(ServerPlayer p, double range, double minCos) {
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        LivingEntity best = null;
        double bestScore = 1e9;
        for (LivingEntity e : p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range, range, range), x -> foeOf(x, p))) {
            Vec3 to = e.getBoundingBox().getCenter().subtract(eye);
            double d = to.length();
            if (d > range || d < 0.01) continue;
            double cos = to.scale(1 / d).dot(look);
            if (cos < minCos && d > 4) continue;
            double score = d * (1.7 - cos);
            if (score < bestScore) {
                bestScore = score;
                best = e;
            }
        }
        return best;
    }

    private static Vec3 aim(ServerPlayer p, LivingEntity t) {
        if (t != null) return t.getBoundingBox().getCenter().subtract(p.getEyePosition().add(0, -0.2, 0)).normalize();
        return p.getLookAngle();
    }

    // ---- numbers ----

    private static void bump(PS s) {
        if (now > s.chainEnd) s.chain = 0;
        s.chain++;
        s.chainEnd = now + 38;
    }

    static float mult(ServerPlayer p, PS s) {
        float m = switch (s.form) {
            case ONI -> 1.7f;
            case SEA -> p.isInWaterOrBubble() ? 2.0f : 1.3f;
            case DRAGON -> 1.45f;
            default -> 1f;
        };
        m *= s.chain >= 10 ? 1.5f : s.chain >= 6 ? 1.3f : s.chain >= 3 ? 1.15f : 1f;
        return m;
    }

    static void hit(ServerPlayer p, LivingEntity e, float dmg, PS s, boolean bleed) {
        e.invulnerableTime = 0;
        e.hurt(p.damageSources().playerAttack(p), dmg);
        e.knockback(0.45, p.getX() - e.getX(), p.getZ() - e.getZ());
        switch (s.form) {
            case ONI -> {
                e.setSecondsOnFire(3);
                bleed = true;
            }
            case SEA -> e.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 50, 1));
            default -> {
            }
        }
        if (bleed) e.addEffect(new MobEffectInstance(Reg.BLEED.get(), 120, 0));
        if (p.level() instanceof ServerLevel l) {
            l.sendParticles(ParticleTypes.CRIT, e.getX(), e.getY() + e.getBbHeight() * 0.6, e.getZ(), 6, 0.25, 0.3, 0.25, 0.25);
            l.sendParticles(ParticleTypes.DAMAGE_INDICATOR, e.getX(), e.getY() + e.getBbHeight() * 0.6, e.getZ(), 2, 0.2, 0.2, 0.2, 0.1);
        }
    }

    private static void anim(ServerPlayer p, int kind, int arg) {
        Net.CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new Net.Anim(p.getId(), kind, arg));
    }

    private static void sound(ServerPlayer p, net.minecraft.sounds.SoundEvent s, float vol, float pitch) {
        p.level().playSound(null, p.getX(), p.getY(), p.getZ(), s, SoundSource.PLAYERS, vol, pitch);
    }

    private static void spawnSlash(ServerPlayer p, Vec3 from, Vec3 dir, LivingEntity t, float dmg, float roll, float homing, float size, PS s, boolean pierce) {
        SLASHES.add(new Slash((ServerLevel) p.level(), p, from, dir, t, dmg, roll, homing, size, s.form, pierce || s.form == DRAGON));
    }

    // ---- entry point from the network ----

    public static void act(ServerPlayer p, int kind) {
        if (dev.saint.cut.Cuts.busy(p)) return;
        PS s = ps(p);
        switch (kind) {
            case A_ATTACK -> attack(p, s);
            case A_RUSH -> rush(p, s);
            case A_STARFALL -> starfall(p, s);
            case A_VOLLEY -> volley(p, s);
            case A_SPIRES -> spires(p, s);
            case A_FORM -> cycleForm(p, s);
            case A_DASH -> dash(p, s);
            case A_CLIMB_ON -> {
                s.climbUntil = now + 25;
                s.noFallUntil = now + 30;
                if (!s.climbing) {
                    s.climbing = true;
                    anim(p, N_CLIMB_ON, 0);
                }
            }
            case A_CLIMB_OFF -> {
                s.noFallUntil = now + 30;
                if (s.climbing) {
                    s.climbing = false;
                    anim(p, N_CLIMB_OFF, 0);
                }
            }
            case A_GLIDE_ON -> {
                s.glideUntil = now + 25;
                s.noFallUntil = now + 30;
                if (!s.gliding) {
                    s.gliding = true;
                    anim(p, N_GLIDE_ON, 0);
                }
            }
            case A_GLIDE_OFF -> {
                s.noFallUntil = now + 30;
                if (s.gliding) {
                    s.gliding = false;
                    anim(p, N_GLIDE_OFF, 0);
                }
            }
            default -> {
            }
        }
    }

    // ---- the sword ----

    public static void attack(ServerPlayer p, PS s) {
        if (now < s.nextAtk || !holdingBlade(p)) return;
        if (now - s.lastHit > RESET) s.combo = 0;
        int step = s.combo;
        s.combo = (step + 1) % 4;
        s.lastHit = now;
        s.nextAtk = now + (step == 3 ? 12 : 6);
        bump(s);
        LivingEntity t = findTarget(p, 14, 0.25);
        Vec3 dir = aim(p, t);
        if (t != null) {
            double d = p.distanceTo(t);
            if (d > 2.4 && d < 9) {
                Vec3 flat = new Vec3(t.getX() - p.getX(), 0, t.getZ() - p.getZ()).normalize();
                p.setDeltaMovement(flat.x * 0.6, 0.12, flat.z * 0.6);
                p.hurtMarked = true;
            }
        }
        Vec3 from = p.getEyePosition().add(dir.scale(0.9)).add(0, -0.25, 0);
        spawnSlash(p, from, dir, t, BASE[step] * mult(p, s), ROLL[step], 0.35f, step == 3 ? 1.9f : 1.3f, s, step == 3);
        anim(p, N_SLASH + step, step);
        sound(p, step == 3 ? SoundEvents.PLAYER_ATTACK_STRONG : SoundEvents.PLAYER_ATTACK_SWEEP, 0.9f, 1.1f + step * 0.1f);
        if (step == 3 && p.level() instanceof ServerLevel l) {
            l.sendParticles(ParticleTypes.SWEEP_ATTACK, p.getX() + dir.x * 1.5, p.getY() + 1.1, p.getZ() + dir.z * 1.5, 1, 0, 0, 0, 0);
        }
    }

    private static boolean ready(ServerPlayer p, PS s, int i, String name) {
        if (!hasBlade(p)) return false;
        if (now < s.cd[i]) return false;
        s.cd[i] = now + CD[i];
        bump(s);
        return true;
    }

    private static void rush(ServerPlayer p, PS s) {
        if (!ready(p, s, 0, "Comet Rush")) return;
        LivingEntity t = findTarget(p, 18, 0.2);
        Vec3 dir = t != null ? new Vec3(t.getX() - p.getX(), 0, t.getZ() - p.getZ()) : new Vec3(p.getLookAngle().x, 0, p.getLookAngle().z);
        if (dir.lengthSqr() < 1e-4) dir = new Vec3(0, 0, 1);
        s.rushDir = dir.normalize();
        s.rushEnd = now + 7;
        s.rushHit.clear();
        s.invulUntil = Math.max(s.invulUntil, now + 9);
        s.noFallUntil = now + 40;
        anim(p, N_RUSH, 0);
        sound(p, SoundEvents.TRIDENT_RIPTIDE_1, 1f, 1.2f);
    }

    private static void rushTick(ServerPlayer p, PS s) {
        if (now >= s.rushEnd) return;
        p.setDeltaMovement(s.rushDir.x * 1.35, 0.08, s.rushDir.z * 1.35);
        p.hurtMarked = true;
        ServerLevel l = (ServerLevel) p.level();
        var col = new DustParticleOptions(Slash.color(s.form), 1.6f);
        for (int i = 0; i < 6; i++) l.sendParticles(col, p.getX() + RNG.nextGaussian() * 0.3, p.getY() + RNG.nextDouble() * 1.7, p.getZ() + RNG.nextGaussian() * 0.3, 1, 0, 0, 0, 0);
        l.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.2, p.getZ(), 2, 0.2, 0.05, 0.2, 0.02);
        for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(1.6), x -> foeOf(x, p))) {
            if (s.rushHit.add(e.getId())) hit(p, e, 9f * mult(p, s), s, true);
        }
        if (now == s.rushEnd - 1) {
            l.sendParticles(ParticleTypes.EXPLOSION, p.getX(), p.getY() + 1, p.getZ(), 1, 0, 0, 0, 0);
            p.setDeltaMovement(p.getDeltaMovement().scale(0.2));
        }
    }

    private static void starfall(ServerPlayer p, PS s) {
        if (!ready(p, s, 1, "Starfall Burst")) return;
        anim(p, N_STARFALL, 0);
        sound(p, SoundEvents.BEACON_ACTIVATE, 1f, 1.6f);
        ServerLevel l = (ServerLevel) p.level();
        final Vec3 c = p.position();
        var col = new DustParticleOptions(Slash.color(s.form), 1.7f);
        for (int k = 1; k <= 6; k++) {
            final int kk = k;
            later(k, () -> {
                double r = kk * 1.2;
                for (int i = 0; i < 40; i++) {
                    double a = i / 40.0 * Math.PI * 2;
                    l.sendParticles(col, c.x + Math.cos(a) * r, c.y + 0.15, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
                }
            });
        }
        for (int i = 0; i < 22; i++) {
            final double ox = (RNG.nextDouble() - 0.5) * 12, oz = (RNG.nextDouble() - 0.5) * 12;
            later(2 + RNG.nextInt(9), () -> {
                for (int h = 0; h < 8; h++) l.sendParticles(ParticleTypes.END_ROD, c.x + ox, c.y + 8 - h, c.z + oz, 1, 0.02, 0.02, 0.02, 0);
                l.sendParticles(ParticleTypes.FIREWORK, c.x + ox, c.y + 0.3, c.z + oz, 6, 0.2, 0.1, 0.2, 0.1);
            });
        }
        later(5, () -> {
            for (LivingEntity e : l.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(7, 4, 7), x -> foeOf(x, p))) {
                hit(p, e, 8f * mult(p, s), s, true);
                e.setDeltaMovement(e.getDeltaMovement().add(0, 0.85, 0));
                e.hurtMarked = true;
            }
            l.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 0.5, c.z, 1, 0, 0, 0, 0);
            sound(p, SoundEvents.GENERIC_EXPLODE, 0.8f, 1.4f);
        });
    }

    private static void volley(ServerPlayer p, PS s) {
        if (!ready(p, s, 2, "Crescent Volley")) return;
        anim(p, N_VOLLEY, 0);
        List<LivingEntity> foes = new ArrayList<>(p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(22), x -> foeOf(x, p)));
        foes.sort((a, b) -> Double.compare(a.distanceToSqr(p), b.distanceToSqr(p)));
        Vec3 look = p.getLookAngle();
        for (int i = 0; i < 5; i++) {
            final int ii = i;
            final LivingEntity t = foes.isEmpty() ? null : foes.get(i % foes.size());
            later(i * 2, () -> {
                double spread = (ii - 2) * 0.28;
                Vec3 side = new Vec3(-look.z, 0, look.x).normalize();
                Vec3 d = look.add(side.scale(spread)).add(0, 0.05 * (ii % 2 == 0 ? 1 : -1), 0).normalize();
                spawnSlash(p, p.getEyePosition().add(d.scale(0.8)).add(0, -0.3, 0), d, t, 5.5f * mult(p, s), (float) (ii * 0.9), 0.5f, 1.1f, s, false);
                sound(p, SoundEvents.PLAYER_ATTACK_SWEEP, 0.6f, 1.5f + ii * 0.05f);
            });
        }
    }

    // ---- the ultimate ----

    private static int groundY(ServerLevel l, double x, double y, double z) {
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos(Mth.floor(x), Mth.floor(y), Mth.floor(z));
        int min = l.getMinBuildHeight();
        for (; m.getY() > min; m.move(0, -1, 0)) {
            if (!l.getBlockState(m).getCollisionShape(l, m).isEmpty()) return m.getY() + 1;
        }
        return Mth.floor(y);
    }

    private static void spires(ServerPlayer p, PS s) {
        if (!ready(p, s, 3, "Diamond Spires")) return;
        anim(p, N_SPIRES, 0);
        ServerLevel l = (ServerLevel) p.level();
        final Vec3 c = p.position();
        sound(p, SoundEvents.BEACON_POWER_SELECT, 1.2f, 0.6f);
        var col = new DustParticleOptions(new Vector3f(0.35f, 0.9f, 1f), 1.8f);
        for (int k = 0; k < 10; k++) {
            final int kk = k;
            later(k * 2, () -> {
                double r = 3 + kk * 0.9;
                for (int i = 0; i < 44; i++) {
                    double a = i / 44.0 * Math.PI * 2 + kk * 0.2;
                    l.sendParticles(col, c.x + Math.cos(a) * r, c.y + 0.12, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0);
                }
            });
        }
        later(22, () -> {
            List<Vec3> used = new ArrayList<>();
            List<LivingEntity> foes = l.getEntitiesOfClass(LivingEntity.class, new AABB(c, c).inflate(16, 40, 16), x -> foeOf(x, p));
            float dmg = 22f * mult(p, s);
            for (LivingEntity e : foes) {
                int gy = groundY(l, e.getX(), e.getY(), e.getZ());
                final double ex = e.getX(), ez = e.getZ();
                final double y0 = e.getY();
                SpireEntity.make(l, ex, gy, ez, 4.6f + RNG.nextFloat() * 1.4f, 1.2f, 80, dmg, p);
                used.add(new Vec3(ex, gy, ez));
                if (y0 - gy > 3) {
                    for (int t = 1; t <= 10; t++) {
                        final int tt = t;
                        later(t, () -> {
                            if (!e.isAlive()) return;
                            double y = Mth.lerp(tt / 10.0, y0, gy + 1.5);
                            e.teleportTo(ex, y, ez);
                            e.setDeltaMovement(0, 0, 0);
                            e.fallDistance = 0;
                            l.sendParticles(ParticleTypes.END_ROD, ex, y + 1, ez, 5, 0.2, 1.2, 0.2, 0.05);
                        });
                    }
                }
            }
            for (int i = 0; i < 9; i++) {
                double a = RNG.nextDouble() * Math.PI * 2, r = 3.5 + RNG.nextDouble() * 6;
                double x = c.x + Math.cos(a) * r, z = c.z + Math.sin(a) * r;
                boolean near = false;
                for (Vec3 u : used) if (Math.abs(u.x - x) < 2 && Math.abs(u.z - z) < 2) near = true;
                if (near) continue;
                int gy = groundY(l, x, c.y + 4, z);
                if (Math.abs(gy - c.y) > 6) continue;
                SpireEntity.make(l, x, gy, z, 3.2f + RNG.nextFloat() * 2.2f, 0.9f, 80, dmg, p);
                used.add(new Vec3(x, gy, z));
            }
            sound(p, SoundEvents.AMETHYST_CLUSTER_BREAK, 1.5f, 0.5f);
            sound(p, SoundEvents.GENERIC_EXPLODE, 1f, 0.7f);
            l.sendParticles(ParticleTypes.EXPLOSION_EMITTER, c.x, c.y + 0.3, c.z, 1, 0, 0, 0, 0);
        });
    }

    // ---- dash and forms ----

    private static void dash(ServerPlayer p, PS s) {
        if (now < s.cd[4]) return;
        s.cd[4] = now + CD[4];
        s.invulUntil = Math.max(s.invulUntil, now + 7);
        s.noFallUntil = now + 20;
        anim(p, N_DASH, 0);
        ServerLevel l = (ServerLevel) p.level();
        l.sendParticles(ParticleTypes.CLOUD, p.getX(), p.getY() + 0.1, p.getZ(), 10, 0.3, 0.05, 0.3, 0.05);
        sound(p, SoundEvents.ENDER_DRAGON_FLAP, 0.5f, 1.8f);
    }

    public static void cycleForm(ServerPlayer p, PS s) {
        int next = s.form;
        boolean found = false;
        for (int i = 1; i <= 4; i++) {
            next = (s.form + i) % 4;
            if (next == 0 || unlocked(p, next)) {
                found = true;
                break;
            }
        }
        if (!found || (next == 0 && s.form == 0)) {
            p.displayClientMessage(Component.literal("You have not learned a transformation yet."), true);
            return;
        }
        if (next != 0 && now < s.formCd) {
            p.displayClientMessage(Component.literal("Your body is still recovering."), true);
            return;
        }
        setForm(p, s, next);
    }

    public static void setForm(ServerPlayer p, PS s, int f) {
        int old = s.form;
        s.form = f;
        if (f == NONE) {
            if (old != NONE) s.formCd = now + 400;
            s.formEnd = 0;
            if (!p.isCreative() && !p.isSpectator() && p.getAbilities().mayfly) {
                p.getAbilities().mayfly = false;
                p.getAbilities().flying = false;
                p.onUpdateAbilities();
            }
        } else {
            s.formEnd = now + 2400;
            p.displayClientMessage(Component.literal(FORM_NAMES[f]), true);
        }
        anim(p, N_FORM, f);
        sound(p, f == NONE ? SoundEvents.BEACON_DEACTIVATE : SoundEvents.WITHER_SPAWN, 0.7f, f == DRAGON ? 1.2f : 0.8f);
        ServerLevel l = (ServerLevel) p.level();
        var col = new DustParticleOptions(Slash.color(f), 1.0f);
        for (int k = 0; k < 12; k++) {
            final int kk = k;
            later(k, () -> {
                double r = 0.8 + kk * 0.18;
                for (int i = 0; i < 24; i++) {
                    double a = i / 24.0 * Math.PI * 2;
                    l.sendParticles(col, p.getX() + Math.cos(a) * r, p.getY() + kk * 0.16, p.getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
                }
            });
        }
        l.sendParticles(f == ONI ? ParticleTypes.FLAME : f == SEA ? ParticleTypes.BUBBLE_POP : ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 40, 0.5, 0.8, 0.5, 0.15);
    }

    private static void formTick(ServerPlayer p, PS s) {
        if (s.form == NONE) return;
        if (now >= s.formEnd) {
            setForm(p, s, NONE);
            return;
        }
        if (now % 10 == 0) {
            switch (s.form) {
                case ONI -> {
                    p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 40, 1, true, false));
                    p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 40, 0, true, false));
                }
                case SEA -> {
                    p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 40, 0, true, false));
                    p.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 40, 0, true, false));
                    p.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false));
                }
                case DRAGON -> {
                    p.addEffect(new MobEffectInstance(MobEffects.FIRE_RESISTANCE, 40, 0, true, false));
                    if (!p.getAbilities().mayfly) {
                        p.getAbilities().mayfly = true;
                        p.onUpdateAbilities();
                    }
                    s.noFallUntil = now + 40;
                }
                default -> {
                }
            }
        }
        if (now % 3 == 0) {
            ParticleOptions o = s.form == ONI ? ParticleTypes.FLAME : s.form == SEA ? ParticleTypes.BUBBLE : ParticleTypes.END_ROD;
            ((ServerLevel) p.level()).sendParticles(o, p.getX(), p.getY() + 1, p.getZ(), 1, 0.35, 0.7, 0.35, 0.01);
        }
        if (now - s.lastFormSync > 100) {
            s.lastFormSync = now;
            anim(p, N_FORMSET, s.form);
        }
    }

    // ---- the tick loop ----

    @SubscribeEvent
    public static void serverTick(TickEvent.ServerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        now++;
        if (!TASKS.isEmpty()) {
            List<Task> due = new ArrayList<>();
            for (Task t : TASKS) if (t.at <= now) due.add(t);
            TASKS.removeAll(due);
            for (Task t : due) {
                try {
                    t.r.run();
                } catch (RuntimeException ex) {
                    org.apache.logging.log4j.LogManager.getLogger().warn("combat task failed", ex);
                }
            }
        }
        SLASHES.removeIf(sl -> !sl.tick());
    }

    @SubscribeEvent
    public static void playerTick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END || !(e.player instanceof ServerPlayer p)) return;
        PS s = ps(p);
        rushTick(p, s);
        formTick(p, s);
        if (s.climbing && now > s.climbUntil) {
            s.climbing = false;
            anim(p, N_CLIMB_OFF, 0);
        }
        if (s.gliding && now > s.glideUntil) {
            s.gliding = false;
            anim(p, N_GLIDE_OFF, 0);
        }
        if (now - s.lastSync >= 4) {
            s.lastSync = now;
            int[] cds = new int[5];
            for (int i = 0; i < 5; i++) cds[i] = (int) Math.max(0, s.cd[i] - now);
            boolean live = now - s.lastHit <= RESET;
            Net.send(p, new Net.HudSync(cds, s.form, (int) Math.max(0, s.formEnd - now), (int) Math.max(0, s.formCd - now),
                    now > s.chainEnd ? 0 : s.chain, unlockMask(p), live ? s.combo : 0, hasBlade(p)));
        }
    }

    @SubscribeEvent
    public static void attacked(LivingAttackEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && now < ps(p).invulUntil) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            PS s = ps(p);
            if (now < s.noFallUntil || s.climbing || s.gliding || s.form == DRAGON) e.setDistance(0);
        }
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        STATE.remove(e.getEntity().getUUID());
    }
}
