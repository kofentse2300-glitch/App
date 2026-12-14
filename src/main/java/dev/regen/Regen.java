package dev.regen;

import dev.regen.entity.Mech;
import dev.regen.entity.SeveredPart;
import dev.regen.net.Net;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.event.entity.living.LivingDamageEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.AttackEntityEvent;
import net.minecraftforge.event.entity.player.EntityItemPickupEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** Damage, losing parts, regrowing them, and what a missing part stops you doing. */
public final class Regen {
    private static final Map<UUID, Body> BODIES = new HashMap<>();
    private static final Map<UUID, Integer> LAST_HURT = new HashMap<>();
    private static final String KEY = "regenesis_body";
    private static final UUID SPEED = UUID.fromString("7c1a0d0e-5b1f-4c3a-9d53-1f4a2b6c9e01");
    private static final UUID STRENGTH = UUID.fromString("7c1a0d0e-5b1f-4c3a-9d53-1f4a2b6c9e02");
    private static final UUID STEP = UUID.fromString("7c1a0d0e-5b1f-4c3a-9d53-1f4a2b6c9e03");

    /** Set by the client so that both sides agree on how big a worn body is. */
    public static java.util.function.Function<Player, Body> clientBody = p -> null;

    public static Body known(Player p) {
        return p instanceof ServerPlayer ? BODIES.get(p.getUUID()) : clientBody.apply(p);
    }

    public static Body body(Player p) {
        return BODIES.computeIfAbsent(p.getUUID(), k -> {
            Body b = new Body();
            b.load(p.getPersistentData().getCompound(KEY));
            return b;
        });
    }

    private static void save(Player p) {
        Body b = BODIES.get(p.getUUID());
        if (b != null) p.getPersistentData().put(KEY, b.save());
    }

    private static int mainArm(Player p) {
        return p.getMainArm() == HumanoidArm.RIGHT ? Body.RARM : Body.LARM;
    }

    public static int armFor(Player p, InteractionHand hand) {
        int main = mainArm(p);
        return hand == InteractionHand.MAIN_HAND ? main : main == Body.RARM ? Body.LARM : Body.RARM;
    }

    public static void blood(ServerLevel level, double x, double y, double z, int count, double spread, double speed) {
        level.sendParticles(Regenesis.BLOOD.get(), x, y, z, count, spread, spread, spread, speed);
    }

    private static double partHeight(int part) {
        return part == Body.HEAD ? 1.6 : part == Body.TORSO ? 1.1 : part <= Body.LARM ? 1.15 : 0.5;
    }

    /** Takes a part off. drop = it falls to the floor in one piece. */
    public static void sever(ServerPlayer p, int part, boolean drop) {
        sever(p, part, drop, false);
    }

    /** bait = you let it go on purpose: it lasts far longer and monsters come for it. */
    public static void sever(ServerPlayer p, int part, boolean drop, boolean bait) {
        Body b = body(p);
        if (b.gone[part]) return;
        b.gone[part] = true;
        b.grow[part] = 0;
        b.hp[part] = 0;
        ServerLevel level = p.serverLevel();
        double y = p.getY() + (b.crawling() ? 0.3 : partHeight(part));
        blood(level, p.getX(), y, p.getZ(), 45, 0.18, 0.22);
        level.playSound(null, p.blockPosition(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.4f, 0.6f);
        level.playSound(null, p.blockPosition(), SoundEvents.TURTLE_EGG_CRACK, SoundSource.PLAYERS, 1.2f, 0.5f);
        if (drop) SeveredPart.spawn(p, part, y, bait);
        dropHeld(p, b);
        p.displayClientMessage(Component.literal("Your " + Body.NAMES[part] + " was torn off!"), true);
        if (part <= Body.TORSO || part >= Body.RLEG) b.skating = false;
    }

    /** A hand that is no longer there lets go of what it held. */
    private static void dropHeld(ServerPlayer p, Body b) {
        if (b.stump || b.hosting()) return;
        for (InteractionHand hand : InteractionHand.values()) {
            if (!b.gone[armFor(p, hand)]) continue;
            ItemStack s = p.getItemInHand(hand);
            if (s.isEmpty()) continue;
            p.setItemInHand(hand, ItemStack.EMPTY);
            var item = p.drop(s, true, false);
            if (item != null) item.setPickUpDelay(60);
        }
    }

    public static void restore(ServerPlayer p, int part) {
        Body b = body(p);
        if (!b.gone[part]) return;
        b.gone[part] = false;
        b.grow[part] = 0;
        b.hp[part] = Body.MAX[part];
        b.scars[part] = Math.min(6, b.scars[part] + 1);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.HONEY_BLOCK_PLACE, SoundSource.PLAYERS, 1, 0.8f);
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.3f, 1.6f);
    }

    /** Wounds one part, passing damage on if it is already missing. */
    public static void wound(ServerPlayer p, int part, float amount, boolean drop) {
        Body b = body(p);
        if (b.gone[part]) {
            part = -1;
            for (int i : new int[]{Body.TORSO, Body.RLEG, Body.LLEG, Body.RARM, Body.LARM, Body.HEAD})
                if (!b.gone[i]) {
                    part = i;
                    break;
                }
            if (part < 0) return;
        }
        float before = b.hp[part];
        b.hp[part] -= amount;
        if (b.hp[part] <= 0) sever(p, part, drop);
        else if (amount > 6 && before - amount < Body.MAX[part] * 0.45f) b.scars[part] = Math.min(6, b.scars[part] + 1);
    }

    private static int pick(RandomSource r, int... weights) {
        int total = 0;
        for (int w : weights) total += w;
        int roll = r.nextInt(total);
        for (int i = 0; i < weights.length; i++) if ((roll -= weights[i]) < 0) return i;
        return Body.TORSO;
    }

    /** Decides where a hit lands. */
    public static void distribute(ServerPlayer p, DamageSource source, float amount) {
        RandomSource r = p.getRandom();
        if (source.is(DamageTypeTags.IS_EXPLOSION)) {
            for (int i = 0; i < Body.PARTS; i++) wound(p, i, amount * (0.45f + r.nextFloat() * 0.6f), true);
        } else if (source.is(DamageTypeTags.IS_FALL)) {
            wound(p, Body.RLEG, amount * (0.7f + r.nextFloat() * 0.5f), true);
            wound(p, Body.LLEG, amount * (0.7f + r.nextFloat() * 0.5f), true);
        } else if (source.is(DamageTypeTags.IS_FIRE)) {
            wound(p, pick(r, 1, 2, 3, 3, 5, 5), amount * 0.8f, false);
        } else if (source.getDirectEntity() == null) {
            wound(p, Body.TORSO, amount * 0.5f, false);
        } else if (source.is(DamageTypeTags.IS_PROJECTILE)) {
            double h = source.getDirectEntity().getY() - p.getY();
            int part = h > 1.45 ? Body.HEAD : h < 0.75 ? Body.RLEG + r.nextInt(2)
                    : r.nextInt(3) == 0 ? Body.RARM + r.nextInt(2) : Body.TORSO;
            wound(p, part, amount * 1.2f, true);
        } else {
            // mobs go for the limbs and try to rip them off
            wound(p, pick(r, 6, 16, 21, 21, 18, 18), amount * 1.5f, true);
        }
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void attacked(LivingAttackEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        if (body(p).hosting() && (e.getSource().is(DamageTypeTags.IS_FIRE) && p.fireImmune()
                || e.getSource().is(DamageTypeTags.IS_FIRE) && HostPowers.fireProof(body(p))
                || e.getSource().is(DamageTypeTags.IS_DROWNING) && HostPowers.aquatic(body(p)))) {
            e.setCanceled(true);
            return;
        }
        if (p.getVehicle() instanceof Mech mech) {
            if (e.getSource().getEntity() != p) mech.hurt(e.getSource(), e.getAmount());
            e.setCanceled(true);
        } else if (body(p).sinking > 0 || body(p).hug != 0) {
            e.setCanceled(true);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void damaged(LivingDamageEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p) || e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) return;
        Body b = body(p);
        float amount = e.getAmount();
        if (amount <= 0) return;
        LAST_HURT.put(p.getUUID(), p.tickCount);
        if (b.hosting()) {   // the borrowed body takes it, not you
            e.setAmount(0);
            HostPowers.wound(p, amount);
            return;
        }
        distribute(p, e.getSource(), amount);
        if (e.getSource().getDirectEntity() != null)
            blood(p.serverLevel(), p.getX(), p.getY() + 1, p.getZ(), 6 + (int) amount * 2, 0.2, 0.12);
        if (b.destroyed()) {
            e.setAmount(100000);
        } else {
            // hearts are only a warning light: they can never run out while some of you is left
            e.setAmount(Math.max(0, Math.min(amount, p.getHealth() - 1)));
        }
        Net.sync(p, b);
    }

    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void death(LivingDeathEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (!e.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY) && !body(p).destroyed()) {
            p.setHealth(1);
            e.setCanceled(true);
            return;
        }
        if (body(p).hosting()) HostPowers.release(p);
        body(p).reset();
        p.setForcedPose(null);
        save(p);
        Net.sync(p, body(p));
    }

    @SubscribeEvent
    public static void tick(TickEvent.PlayerTickEvent e) {
        if (e.phase != TickEvent.Phase.END) return;
        if (e.player instanceof ServerPlayer p) {
            if (p.isAlive() && !p.isSpectator()) serverTick(p);
        }
    }

    public static void serverTick(ServerPlayer p) {
        Body b = body(p);
        ServerLevel level = p.serverLevel();
        p.getFoodData().setFoodLevel(20);
        p.getFoodData().setSaturation(5);

        b.burning = p.isOnFire() || p.isInLava();
        float rate = b.burning ? 0.3f : 1;
        boolean calm = p.tickCount - LAST_HURT.getOrDefault(p.getUUID(), -1000) > 40;
        if (p.getHealth() < p.getMaxHealth() && p.tickCount % (b.burning ? 20 : 6) == 0) p.heal(1);

        boolean changed = b.hosting();
        for (int i = 0; i < Body.PARTS; i++) {
            if (b.gone[i]) {
                // after a blood hug the body rebuilds from the hips upward
                if (b.stump && ((i != Body.TORSO && b.gone[Body.TORSO]) || (i == Body.HEAD && (b.gone[Body.RARM] || b.gone[Body.LARM]))))
                    continue;
                b.grow[i] += rate / Body.GROW[i];
                changed = true;
                if (p.tickCount % 7 == i) {
                    double y = p.getY() + (b.crawling() ? 0.3 : partHeight(i));
                    blood(level, p.getX(), y, p.getZ(), b.grow[i] < 0.4f ? 5 : 1, 0.12, 0.02);
                }
                if (p.tickCount % 24 == i * 4)
                    level.playSound(null, p.blockPosition(), b.grow[i] < 0.45f ? SoundEvents.BONE_BLOCK_PLACE : SoundEvents.HONEY_BLOCK_SLIDE,
                            SoundSource.PLAYERS, 0.5f, 0.7f + b.grow[i] * 0.6f);
                if (b.grow[i] >= 1) restore(p, i);
            } else if (calm && b.hp[i] < Body.MAX[i] && !(b.skating && i >= Body.RLEG)) {
                b.hp[i] = Math.min(Body.MAX[i], b.hp[i] + 0.05f * rate);
                changed = true;
            }
        }
        if (b.stump && (b.anchor >= 0 ? !b.anyGone() : !b.gone[Body.TORSO] && !b.gone[Body.HEAD])) {
            b.stump = false;
            b.anchor = -1;
        }
        for (int i = 0; i < Body.COOLDOWNS; i++)
            if (b.cd[i] > 0) {
                b.cd[i]--;
                changed = true;
            }

        dropHeld(p, b);
        Abilities.tick(p, b);
        HostPowers.tick(p, b);
        if (p.tickCount % 10 == 3) b.jump = Abilities.jumpKind(p, b);
        penalties(p, b);
        if (p.tickCount % 10 == 0) hunt(p);
        if (changed && p.tickCount % 2 == 0 || p.tickCount % 20 == 0) Net.sync(p, b);
        if (p.tickCount % 100 == 0) save(p);
    }

    private static void modifier(ServerPlayer p, Attribute attribute, UUID id, double value, AttributeModifier.Operation op) {
        AttributeInstance a = p.getAttribute(attribute);
        if (a == null) return;
        AttributeModifier old = a.getModifier(id);
        if (old != null && old.getAmount() == value) return;
        if (old != null) a.removeModifier(id);
        if (value != 0) a.addTransientModifier(new AttributeModifier(id, "regenesis", value, op));
    }

    private static void penalties(ServerPlayer p, Body b) {
        double speed = b.hosting() ? HostPowers.speed(b) : b.frozen() ? -1 : b.legsGone() == 2 ? -0.35 : b.legsGone() == 1 ? -0.4 : b.gone[Body.TORSO] ? -0.6 : 0;
        modifier(p, Attributes.MOVEMENT_SPEED, SPEED, speed, AttributeModifier.Operation.MULTIPLY_TOTAL);
        // every scar makes you hit a little harder
        modifier(p, Attributes.ATTACK_DAMAGE, STRENGTH, Math.min(6, b.totalScars() * 0.35), AttributeModifier.Operation.ADDITION);
        modifier(p, ForgeMod.STEP_HEIGHT_ADDITION.get(), STEP, b.skating ? 0.6 : 0, AttributeModifier.Operation.ADDITION);
        p.setForcedPose(b.crawling() ? Pose.SWIMMING : null);
    }

    /** Nearby monsters smell the blood, come for you and lunge to grab a limb. */
    private static void hunt(ServerPlayer p) {
        if (p.isCreative()) return;
        for (Monster m : p.level().getEntitiesOfClass(Monster.class, p.getBoundingBox().inflate(28, 10, 28))) {
            if (body(p).hosting() && m.distanceTo(p) > HostPowers.SENSE) continue;
            if (m.getTarget() == null && m.hasLineOfSight(p)) m.setTarget(p);
            if (m.getTarget() != p || !m.onGround() || m.getRandom().nextInt(5) != 0) continue;
            double d = m.distanceTo(p);
            if (d > 2.5 && d < 7) {
                var v = p.position().subtract(m.position()).normalize();
                m.setDeltaMovement(v.x * 0.65, 0.35, v.z * 0.65);
                m.hurtMarked = true;
            }
        }
    }

    // ---- what a missing part stops you from doing ----

    public static boolean blocked(Player p, InteractionHand hand) {
        Body b = p instanceof ServerPlayer s ? body(s) : null;
        if (b == null) return false;
        return b.hosting() || b.gone[armFor(p, hand)] || b.frozen() || p.getVehicle() instanceof Mech;
    }

    @SubscribeEvent
    public static void attack(AttackEntityEvent e) {
        if (blocked(e.getEntity(), InteractionHand.MAIN_HAND)) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void mine(PlayerInteractEvent.LeftClickBlock e) {
        if (blocked(e.getEntity(), InteractionHand.MAIN_HAND)) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void broke(BlockEvent.BreakEvent e) {
        if (blocked(e.getPlayer(), InteractionHand.MAIN_HAND)) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void useBlock(PlayerInteractEvent.RightClickBlock e) {
        if (blocked(e.getEntity(), e.getHand())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void useItem(PlayerInteractEvent.RightClickItem e) {
        if (blocked(e.getEntity(), e.getHand())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void useEntity(PlayerInteractEvent.EntityInteract e) {
        if (blocked(e.getEntity(), e.getHand())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void pickup(EntityItemPickupEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) {
            Body b = body(p);
            if (!b.hosting() && b.gone[Body.RARM] && b.gone[Body.LARM]) e.setCanceled(true);
        }
    }

    // ---- joining, leaving, coming back ----

    @SubscribeEvent
    public static void login(PlayerEvent.PlayerLoggedInEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Net.sync(p, body(p));
    }

    @SubscribeEvent
    public static void logout(PlayerEvent.PlayerLoggedOutEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (p.getVehicle() instanceof Mech mech) {
            p.stopRiding();
            mech.crumble();
        }
        if (body(p).hosting()) HostPowers.release(p);
        save(p);
        BODIES.remove(p.getUUID());
        LAST_HURT.remove(p.getUUID());
    }

    @SubscribeEvent
    public static void clone(PlayerEvent.Clone e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        if (e.isWasDeath()) body(p).reset();
        save(p);
    }

    @SubscribeEvent
    public static void respawn(PlayerEvent.PlayerRespawnEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Net.sync(p, body(p));
    }

    @SubscribeEvent
    public static void dimension(PlayerEvent.PlayerChangedDimensionEvent e) {
        if (e.getEntity() instanceof ServerPlayer p) Net.sync(p, body(p));
    }

    @SubscribeEvent
    public static void tracking(PlayerEvent.StartTracking e) {
        if (e.getTarget() instanceof ServerPlayer other && e.getEntity() instanceof ServerPlayer me)
            Net.CHANNEL.send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> me), new Net.Sync(other.getId(), body(other)));
    }

    /** /regen heal, or /regen lose <0-5> (head, torso, right arm, left arm, right leg, left leg) */
    @SubscribeEvent
    public static void commands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("regen").requires(s -> s.hasPermission(2))
                .then(Commands.literal("heal").executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    body(p).reset();
                    p.setHealth(p.getMaxHealth());
                    Net.sync(p, body(p));
                    return 1;
                }))
                .then(Commands.literal("lose").then(Commands.argument("part", com.mojang.brigadier.arguments.IntegerArgumentType.integer(0, 5)).executes(c -> {
                    ServerPlayer p = c.getSource().getPlayerOrException();
                    sever(p, com.mojang.brigadier.arguments.IntegerArgumentType.getInteger(c, "part"), true);
                    Net.sync(p, body(p));
                    return 1;
                }))));
    }
}
