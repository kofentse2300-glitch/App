package dev.regen;

import dev.regen.entity.Corpse;
import dev.regen.entity.Mech;
import dev.regen.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.entity.monster.warden.Warden;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.*;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionUtils;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.List;
import java.util.Set;

/** Wearing another creature: getting in, getting out, and what it lets you do. */
public final class HostPowers {
    /** Monsters only notice a disguised player this close. */
    public static final double SENSE = 5;

    private static final Set<String> FLYERS = Set.of("ender_dragon", "wither", "ghast", "blaze", "phantom", "vex", "bee", "parrot", "bat", "allay");
    private static final Set<String> FIREPROOF = Set.of("blaze", "ghast", "wither", "ender_dragon", "warden", "magma_cube", "strider",
            "wither_skeleton", "zombified_piglin", "zoglin");
    private static final Set<String> AQUATIC = Set.of("cod", "salmon", "tropical_fish", "pufferfish", "squid", "glow_squid", "dolphin",
            "guardian", "elder_guardian", "axolotl", "turtle", "drowned", "frog", "tadpole");

    public static String name(Body b) {
        return b.host.substring(b.host.indexOf(':') + 1);
    }

    public static boolean flies(Body b) {
        return FLYERS.contains(name(b));
    }

    static boolean fireProof(Body b) {
        return FIREPROOF.contains(name(b));
    }

    static boolean aquatic(Body b) {
        return AQUATIC.contains(name(b));
    }

    public static EntityType<?> type(String id) {
        return ForgeRegistries.ENTITY_TYPES.getValue(new ResourceLocation(id));
    }

    public static double speed(Body b) {
        return switch (name(b)) {
            case "spider", "cave_spider", "horse", "wolf", "fox", "ocelot", "cat", "enderman", "ravager", "piglin_brute" -> 0.35;
            case "zombie", "husk", "slime", "magma_cube", "shulker", "turtle", "sniffer", "iron_golem" -> -0.15;
            case "warden" -> 0.15;
            default -> 0;
        };
    }

    private static void say(ServerPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), true);
    }

    /** Strips the bulky parts of a mob's save data that do not change how it looks. */
    private static CompoundTag look(CompoundTag data) {
        CompoundTag t = data.copy();
        for (String k : new String[]{"Offers", "Items", "Inventory", "Brain", "Gossips", "Attributes", "Passengers", "Leash",
                "CustomName", "ForgeCaps", "ForgeData", "UUID", "ActiveEffects"}) t.remove(k);
        return t;
    }

    public static void possess(ServerPlayer p, Mob m) {
        Body b = Regen.body(p);
        CompoundTag data = new CompoundTag();
        m.ejectPassengers();
        m.stopRiding();
        m.saveWithoutId(data);
        b.host = ForgeRegistries.ENTITY_TYPES.getKey(m.getType()).toString();
        b.hostData = data;
        b.look = look(data);
        b.hostHp = m.getHealth();
        b.hostMax = m.getMaxHealth();
        b.hostAge = 0;
        b.skating = false;
        Vec3 at = m.position();
        m.discard();
        p.setForcedPose(null);
        p.teleportTo(at.x, at.y, at.z);
        p.refreshDimensions();
        flight(p, flies(b));
        p.serverLevel().playSound(null, p.blockPosition(), SoundEvents.ZOMBIE_VILLAGER_CONVERTED, SoundSource.PLAYERS, 1, 0.6f);
        Regen.blood(p.serverLevel(), at.x, at.y + 1, at.z, 60, 0.5, 0.15);
        Net.sync(p, b);
    }

    private static void flight(ServerPlayer p, boolean on) {
        if (p.isCreative() || p.isSpectator()) return;
        var a = p.getAbilities();
        a.mayfly = on;
        a.flying = on;
        p.onUpdateAbilities();
    }

    /** Puts the worn creature back into the world where you stand, and you back into your own skin. */
    public static Entity release(ServerPlayer p) {
        Body b = Regen.body(p);
        if (!b.hosting()) return null;
        ServerLevel level = p.serverLevel();
        Entity e = type(b.host).create(level);
        if (e != null) {
            e.load(b.hostData);
            e.moveTo(p.getX(), p.getY(), p.getZ(), p.getYRot(), 0);
            if (e instanceof Mob m) {
                m.setHealth(Math.max(1, b.hostHp));
                m.setTarget(null);
                m.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 80, 6));
            }
            level.addFreshEntity(e);
        }
        clear(p, b);
        return e;
    }

    private static void clear(ServerPlayer p, Body b) {
        b.host = "";
        b.hostData = null;
        b.look = new CompoundTag();
        p.fallDistance = 0;
        p.refreshDimensions();
        flight(p, false);
        Net.sync(p, b);
    }

    /** The borrowed body gives out. */
    static void wound(ServerPlayer p, float amount) {
        Body b = Regen.body(p);
        b.hostHp -= amount;
        Regen.blood(p.serverLevel(), p.getX(), p.getY() + p.getBbHeight() / 2, p.getZ(), 10, p.getBbWidth() / 3, 0.1);
        if (b.hostHp <= 0) kill(p, false);
        else Net.sync(p, b);
    }

    /** Kills the body you are in and steps out of it, leaving a limp corpse. */
    private static void kill(ServerPlayer p, boolean snapped) {
        Body b = Regen.body(p);
        ServerLevel level = p.serverLevel();
        String kind = b.host;
        CompoundTag look = b.look.copy();
        Vec3 at = p.position();
        float yaw = p.getYRot();
        Entity e = release(p);
        if (e instanceof EnderDragon dragon) {
            dragon.kill();
        } else if (e instanceof Mob m) {
            m.setHealth(0);
            m.die(level.damageSources().playerAttack(p));
            m.discard();
        }
        Corpse.ofMob(level, kind, look, at, yaw, snapped);
        if (snapped) {
            level.playSound(null, BlockPos.containing(at), SoundEvents.TURTLE_EGG_CRACK, SoundSource.PLAYERS, 3, 0.4f);
            level.playSound(null, BlockPos.containing(at), SoundEvents.SKELETON_HURT, SoundSource.PLAYERS, 2, 0.5f);
        }
        Vec3 back = Vec3.directionFromRotation(0, yaw).scale(-0.25);
        p.setDeltaMovement(back.x, 0.35, back.z);
        p.hurtMarked = true;
    }

    static void use(ServerPlayer p, int id) {
        Body b = Regen.body(p);
        if (p.getVehicle() instanceof Mech || b.stump) return;
        if (id == Abilities.HOST) {
            if (b.hosting()) release(p);
            else {
                LivingEntity t = Abilities.target(p, 16);
                if (t instanceof Mob m && !(t instanceof Mech)) possess(p, m);
                else say(p, "Look at a creature to hijack it");
            }
        } else if (!b.hosting()) {
            if (id == Abilities.SNAP) say(p, "Hijack a body first (V)");
        } else if (id == Abilities.SNAP) {
            kill(p, true);
        } else if (id == Abilities.PRIMARY && b.cd[4] == 0) {
            b.cd[4] = primary(p, b);
        } else if (id == Abilities.SPECIAL && b.cd[5] == 0) {
            b.cd[5] = special(p, b);
        }
    }

    private static float strength(Body b, ServerLevel level) {
        var supplier = net.minecraft.world.entity.ai.attributes.DefaultAttributes.getSupplier(living(b.host));
        return supplier != null && supplier.hasAttribute(Attributes.ATTACK_DAMAGE)
                ? (float) Math.max(3, supplier.getBaseValue(Attributes.ATTACK_DAMAGE)) : 3;
    }

    @SuppressWarnings("unchecked")
    private static EntityType<? extends LivingEntity> living(String id) {
        return (EntityType<? extends LivingEntity>) type(id);
    }

    /** Everything in a cone ahead of you. */
    private static List<LivingEntity> ahead(ServerPlayer p, double range, double dot) {
        Vec3 look = p.getLookAngle(), eye = p.getEyePosition();
        return p.level().getEntitiesOfClass(LivingEntity.class, p.getBoundingBox().inflate(range), e -> {
            if (!Abilities.canHurt(p, e)) return false;
            Vec3 to = e.position().add(0, e.getBbHeight() / 2, 0).subtract(eye);
            double d = to.length() - e.getBbWidth() / 2;
            return d < range && (d < 1.5 || to.normalize().dot(look) > dot);
        });
    }

    private static void strike(ServerPlayer p, LivingEntity t, float damage, double knock, double lift) {
        t.invulnerableTime = 0;
        t.hurt(p.damageSources().playerAttack(p), damage);
        Vec3 push = t.position().subtract(p.position()).multiply(1, 0, 1).normalize();
        t.setDeltaMovement(push.x * knock, lift, push.z * knock);
        t.hurtMarked = true;
    }

    /** The attack button: bite, claw, punch or shoot, as the creature would. */
    private static int primary(ServerPlayer p, Body b) {
        ServerLevel level = p.serverLevel();
        switch (name(b)) {
            case "wither" -> {
                skull(p, 0, false);
                return 8;
            }
            case "ender_dragon" -> {
                Vec3 v = p.getLookAngle();
                place(p, new DragonFireball(level, p, v.x, v.y, v.z));
                sound(p, SoundEvents.ENDER_DRAGON_SHOOT);
                return 14;
            }
            case "ghast" -> {
                Vec3 v = p.getLookAngle();
                place(p, new LargeFireball(level, p, v.x, v.y, v.z, 1));
                sound(p, SoundEvents.GHAST_SHOOT);
                return 16;
            }
            case "blaze" -> {
                Vec3 v = p.getLookAngle();
                place(p, new SmallFireball(level, p, v.x, v.y, v.z));
                sound(p, SoundEvents.BLAZE_SHOOT);
                return 5;
            }
            case "skeleton", "stray", "pillager", "illusioner" -> {
                Arrow a = new Arrow(level, p);
                if (name(b).equals("stray")) a.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 200));
                a.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, 2.6f, 1);
                a.pickup = AbstractArrow.Pickup.DISALLOWED;
                level.addFreshEntity(a);
                sound(p, SoundEvents.SKELETON_SHOOT);
                return 12;
            }
            case "snow_golem" -> {
                Snowball s = new Snowball(level, p);
                s.shootFromRotation(p, p.getXRot(), p.getYRot(), 0, 1.8f, 1);
                level.addFreshEntity(s);
                sound(p, SoundEvents.SNOW_GOLEM_SHOOT);
                return 5;
            }
            default -> {
                float damage = strength(b, level);
                double reach = 3 + p.getBbWidth() / 2;
                for (LivingEntity t : ahead(p, reach, 0.6)) {
                    boolean golem = name(b).equals("iron_golem");
                    strike(p, t, damage, golem ? 0.3 : 0.6, golem ? 0.9 : 0.35);
                    if (name(b).equals("cave_spider") || name(b).equals("bee")) t.addEffect(new MobEffectInstance(MobEffects.POISON, 140));
                    if (name(b).equals("wither_skeleton")) t.addEffect(new MobEffectInstance(MobEffects.WITHER, 140));
                    if (name(b).equals("husk")) t.addEffect(new MobEffectInstance(MobEffects.HUNGER, 140));
                    Regen.blood(level, t.getX(), t.getY() + t.getBbHeight() / 2, t.getZ(), 12, 0.2, 0.12);
                }
                sound(p, SoundEvents.PLAYER_ATTACK_SWEEP);
                return 10;
            }
        }
    }

    /** The use button: the creature's signature trick. */
    private static int special(ServerPlayer p, Body b) {
        ServerLevel level = p.serverLevel();
        Vec3 look = p.getLookAngle(), eye = p.getEyePosition();
        switch (name(b)) {
            case "warden" -> {
                for (int i = 1; i < 20; i++) {
                    Vec3 at = eye.add(look.scale(i));
                    level.sendParticles(ParticleTypes.SONIC_BOOM, at.x, at.y - 0.3, at.z, 1, 0, 0, 0, 0);
                }
                for (LivingEntity t : ahead(p, 20, 0.95)) {
                    t.invulnerableTime = 0;
                    t.hurt(level.damageSources().sonicBoom(p), 30);
                    t.setDeltaMovement(look.x * 2, 0.5, look.z * 2);
                    t.hurtMarked = true;
                }
                sound(p, SoundEvents.WARDEN_SONIC_BOOM);
                return 60;
            }
            case "wither" -> {
                for (int i = -1; i <= 1; i++) skull(p, i * 14, i == 0);
                return 40;
            }
            case "ender_dragon" -> {
                for (int i = 2; i < 18; i++) {
                    Vec3 at = eye.add(look.scale(i));
                    level.sendParticles(ParticleTypes.DRAGON_BREATH, at.x, at.y - 0.5, at.z, 10, i * 0.09, i * 0.09, i * 0.09, 0.02);
                }
                for (LivingEntity t : ahead(p, 18, 0.85)) strike(p, t, 14, 0.8, 0.4);
                sound(p, SoundEvents.ENDER_DRAGON_GROWL);
                return 80;
            }
            case "creeper" -> {
                level.explode(p, p.getX(), p.getY() + 1, p.getZ(), 4, Level.ExplosionInteraction.MOB);
                return 80;
            }
            case "enderman", "shulker" -> {
                if (name(b).equals("shulker")) {
                    LivingEntity t = Abilities.target(p, 24);
                    if (t != null) level.addFreshEntity(new ShulkerBullet(level, p, t, Direction.Axis.Y));
                    sound(p, SoundEvents.SHULKER_SHOOT);
                    return 20;
                }
                var hit = p.pick(40, 1, false);
                Vec3 to = hit.getLocation().subtract(look.scale(1));
                p.teleportTo(to.x, to.y, to.z);
                sound(p, SoundEvents.ENDERMAN_TELEPORT);
                return 25;
            }
            case "evoker" -> {
                Vec3 flat = Vec3.directionFromRotation(0, p.getYRot());
                for (int i = 1; i <= 12; i++)
                    level.addFreshEntity(new EvokerFangs(level, p.getX() + flat.x * i * 1.25, p.getY(), p.getZ() + flat.z * i * 1.25,
                            (float) Math.atan2(flat.z, flat.x), i, p));
                sound(p, SoundEvents.EVOKER_CAST_SPELL);
                return 50;
            }
            case "witch" -> {
                ThrownPotion potion = new ThrownPotion(level, p);
                potion.setItem(PotionUtils.setPotion(new ItemStack(Items.SPLASH_POTION), Potions.STRONG_HARMING));
                potion.shootFromRotation(p, p.getXRot(), p.getYRot(), -10, 1.1f, 1);
                level.addFreshEntity(potion);
                sound(p, SoundEvents.WITCH_THROW);
                return 40;
            }
            case "guardian", "elder_guardian" -> {
                LivingEntity t = Abilities.target(p, 28);
                if (t == null) return 0;
                Vec3 to = t.position().add(0, t.getBbHeight() / 2, 0);
                for (int i = 0; i <= 30; i++) {
                    Vec3 at = eye.lerp(to, i / 30.0);
                    level.sendParticles(ParticleTypes.BUBBLE_POP, at.x, at.y - 0.2, at.z, 3, 0.03, 0.03, 0.03, 0);
                    level.sendParticles(ParticleTypes.END_ROD, at.x, at.y - 0.2, at.z, 1, 0, 0, 0, 0);
                }
                t.hurt(level.damageSources().indirectMagic(p, p), name(b).equals("elder_guardian") ? 16 : 10);
                if (name(b).equals("elder_guardian")) t.addEffect(new MobEffectInstance(MobEffects.DIG_SLOWDOWN, 600, 2));
                sound(p, SoundEvents.GUARDIAN_ATTACK);
                return 30;
            }
            case "ravager", "hoglin", "zoglin", "goat", "iron_golem" -> {
                for (LivingEntity t : ahead(p, 7, -1)) strike(p, t, strength(b, level), 1.5, 0.7);
                level.sendParticles(ParticleTypes.EXPLOSION, p.getX(), p.getY() + 0.4, p.getZ(), 8, 2, 0.2, 2, 0);
                sound(p, SoundEvents.RAVAGER_ROAR);
                return 60;
            }
            default -> {
                // everything else pounces
                double power = name(b).equals("slime") || name(b).equals("magma_cube") || name(b).equals("rabbit") || name(b).equals("frog") ? 1.1 : 0.55;
                p.setDeltaMovement(look.x * 1.3, Math.max(power, look.y), look.z * 1.3);
                p.hurtMarked = true;
                for (LivingEntity t : ahead(p, 3 + p.getBbWidth() / 2, 0.3)) strike(p, t, strength(b, level), 1, 0.5);
                Mob voice = (Mob) type(b.host).create(level);
                if (voice != null) voice.playAmbientSound();
                sound(p, SoundEvents.GOAT_LONG_JUMP);
                return 25;
            }
        }
    }

    private static void sound(ServerPlayer p, SoundEvent s) {
        p.serverLevel().playSound(null, p.blockPosition(), s, SoundSource.PLAYERS, 1.5f, 1);
    }

    private static void place(ServerPlayer p, Entity projectile) {
        Vec3 at = p.getEyePosition().add(p.getLookAngle().scale(p.getBbWidth() / 2 + 1.2));
        projectile.setPos(at.x, at.y - 0.3, at.z);
        p.level().addFreshEntity(projectile);
    }

    private static void skull(ServerPlayer p, float turn, boolean charged) {
        Vec3 v = Vec3.directionFromRotation(p.getXRot(), p.getYRot() + turn);
        WitherSkull s = new WitherSkull(p.level(), p, v.x, v.y, v.z);
        s.setDangerous(charged);
        place(p, s);
        sound(p, SoundEvents.WITHER_SHOOT);
    }

    static void tick(ServerPlayer p, Body b) {
        if (!b.hosting()) return;
        b.hostAge++;
        p.fallDistance = 0;
        if (aquatic(b)) p.setAirSupply(p.getMaxAirSupply());
        if (fireProof(b)) p.clearFire();
        if (b.hostAge < 40) Regen.blood(p.serverLevel(), p.getX(), p.getY() + p.getBbHeight() * b.hostAge / 40, p.getZ(), 3, p.getBbWidth() / 2, 0.02);
        if (flies(b) && !p.getAbilities().mayfly) flight(p, true);
        if (p.tickCount % 5 != 0) return;
        // anything further off than a few steps loses track of you
        for (Mob m : p.level().getEntitiesOfClass(Mob.class, p.getBoundingBox().inflate(64, 32, 64))) {
            if (m.distanceTo(p) <= SENSE + p.getBbWidth() / 2) continue;
            if (m.getTarget() == p) m.setTarget(null);
            if (m instanceof Warden w) w.clearAnger(p);
            if (m.getBrain().hasMemoryValue(MemoryModuleType.ATTACK_TARGET)
                    && m.getBrain().getMemory(MemoryModuleType.ATTACK_TARGET).orElse(null) == p)
                m.getBrain().eraseMemory(MemoryModuleType.ATTACK_TARGET);
        }
    }

    private static boolean hidden(Player p, Entity from) {
        Body b = Regen.known(p);
        return b != null && b.hosting() && from != null && from.distanceTo(p) > SENSE + p.getBbWidth() / 2;
    }

    @SubscribeEvent
    public static void target(LivingChangeTargetEvent e) {
        if (e.getNewTarget() != null && e.getEntity().getPersistentData().getLong(dev.regen.entity.SeveredPart.LURE) > e.getEntity().level().getGameTime())
            e.setCanceled(true);
        if (e.getNewTarget() instanceof ServerPlayer p && hidden(p, e.getEntity())) e.setCanceled(true);
    }

    @SubscribeEvent
    public static void visibility(LivingEvent.LivingVisibilityEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && hidden(p, e.getLookingEntity())) e.modifyVisibility(0);
    }

    @SubscribeEvent
    public static void fall(LivingFallEvent e) {
        if (e.getEntity() instanceof ServerPlayer p && Regen.body(p).hosting()) e.setCanceled(true);
    }

    /** A worn body is as big as the creature, within reason. */
    @SubscribeEvent
    public static void size(EntityEvent.Size e) {
        if (!(e.getEntity() instanceof Player p) || p.getGameProfile() == null || !p.isAddedToWorld()) return;
        Body b = Regen.known(p);
        if (b == null || !b.hosting()) return;
        EntityDimensions d = type(b.host).getDimensions();
        float w = Math.max(0.4f, Math.min(2.5f, d.width)), h = Math.max(0.4f, Math.min(4.5f, d.height));
        e.setNewSize(EntityDimensions.scalable(w, h));
        e.setNewEyeHeight(h * 0.85f);
    }
}
