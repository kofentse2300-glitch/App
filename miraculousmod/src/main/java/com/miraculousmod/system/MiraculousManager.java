package com.miraculousmod.system;

import com.miraculousmod.core.MiraculousType;
import com.miraculousmod.core.PlayerMiraculousState;
import com.miraculousmod.core.VfxType;
import com.miraculousmod.item.MiraculousJewelItem;
import com.miraculousmod.item.MiraculousSuitItem;
import com.miraculousmod.item.MiraculousWeaponItem;
import com.miraculousmod.network.ModNetwork;
import com.miraculousmod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class MiraculousManager {
    private static final String NBT_KEY = "miraculousmod_state";
    private static final UUID SPEED_MOD_UUID = UUID.fromString("6d3b2f88-9c44-4e1a-a921-1c0e4471b002");

    private static final Map<UUID, PlayerMiraculousState> STATES = new ConcurrentHashMap<>();
    private static final Map<UUID, FrozenVictim> VENOM_FROZEN = new ConcurrentHashMap<>();
    private static final List<ShelterDome> SHELTER_DOMES = new ArrayList<>();

    public static final class FrozenVictim {
        public final ResourceKey<Level> dim;
        public final Vec3 pos;
        public final float yRot;
        public final float xRot;
        public final boolean hadNoAi;
        public int ticksLeft;

        FrozenVictim(ResourceKey<Level> dim, Vec3 pos, float yRot, float xRot, boolean hadNoAi, int ticks) {
            this.dim = dim; this.pos = pos; this.yRot = yRot; this.xRot = xRot; this.hadNoAi = hadNoAi; this.ticksLeft = ticks;
        }
    }

    public static final class ShelterDome {
        public final ResourceKey<Level> dim;
        public final UUID ownerUuid;
        public final Vec3 center;
        public final double radius;
        public int ticksLeft;

        ShelterDome(ResourceKey<Level> dim, UUID ownerUuid, Vec3 center, double radius, int ticks) {
            this.dim = dim; this.ownerUuid = ownerUuid; this.center = center; this.radius = radius; this.ticksLeft = ticks;
        }
    }

    public static PlayerMiraculousState get(Player player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> {
            PlayerMiraculousState st = new PlayerMiraculousState();
            if (!player.level().isClientSide) {
                CompoundTag persisted = player.getPersistentData().getCompound(NBT_KEY);
                if (!persisted.isEmpty()) st.loadFromTag(persisted);
            }
            return st;
        });
    }

    public static void save(ServerPlayer sp) {
        PlayerMiraculousState st = STATES.get(sp.getUUID());
        if (st != null) {
            sp.getPersistentData().put(NBT_KEY, st.saveToTag());
        }
    }

    public static MiraculousType findJewelInInventory(Player player) {
        if (player.getMainHandItem().getItem() instanceof MiraculousJewelItem j) return j.getMiraculousType();
        if (player.getOffhandItem().getItem() instanceof MiraculousJewelItem j) return j.getMiraculousType();
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            ItemStack s = player.getInventory().getItem(i);
            if (s.getItem() instanceof MiraculousJewelItem j) return j.getMiraculousType();
        }
        return null;
    }

    public static void toggleTransform(ServerPlayer sp, MiraculousType explicitType) {
        PlayerMiraculousState st = get(sp);
        if (st.isInCutscene()) return;

        if (st.getActiveType() != null) {
            // Detransform!
            MiraculousType cur = st.getActiveType();
            st.setDetransforming(true);
            st.setCutsceneTicks(MiraculousType.DETRANSFORM_TICKS);
            st.clearCombatStates();
            ModNetwork.sendCutscene(sp, cur, MiraculousType.DETRANSFORM_TICKS, true, cur.getDetransformPhrase());
            if (sp.level() instanceof ServerLevel sl) {
                SoundChoreography.playDetransform(sl, sp.blockPosition());
                ModNetwork.broadcastVfx(sl, VfxType.HELIX_RIBBON, sp.position(), Vec3.ZERO, 1.8f, cur.getGlowColor(), cur.getPrimaryColor(), 20);
            }
            ModNetwork.syncState(sp, st);
            return;
        }

        MiraculousType chosen = explicitType != null ? explicitType : findJewelInInventory(sp);
        if (chosen == null) {
            sp.displayClientMessage(Component.literal("Hold or carry a Miraculous jewel in your inventory to transform.").withStyle(ChatFormatting.RED), true);
            return;
        }

        beginTransform(sp, chosen);
    }

    public static void beginTransform(ServerPlayer sp, MiraculousType type) {
        PlayerMiraculousState st = get(sp);
        backupArmor(sp, st);
        st.setPendingType(type);
        st.setDetransforming(false);
        st.setCutsceneTicks(MiraculousType.CUTSCENE_TICKS);
        st.clearCombatStates();
        st.getCooldowns().clearAll();

        ModNetwork.sendCutscene(sp, type, MiraculousType.CUTSCENE_TICKS, false, type.getTransformPhrase());
        ModNetwork.broadcastAnim(sp, type.getTransformAnim(), true, 3);
        if (sp.level() instanceof ServerLevel sl) {
            SoundChoreography.playTransformBeat(sl, sp.blockPosition(), type, 0);
            spawnTransformWave(sl, sp, type, 0);
        }
        ModNetwork.syncState(sp, st);
    }

    private static void backupArmor(ServerPlayer sp, PlayerMiraculousState st) {
        if (st.hasSavedArmor()) return;
        ListTag list = new ListTag();
        for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD}) {
            ItemStack s = sp.getItemBySlot(slot);
            CompoundTag ct = new CompoundTag();
            if (!(s.getItem() instanceof MiraculousSuitItem)) {
                s.save(ct);
            }
            list.add(ct);
        }
        st.setSavedArmor(list);
    }

    private static void restoreArmor(ServerPlayer sp, PlayerMiraculousState st) {
        if (!st.hasSavedArmor()) {
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD}) {
                if (sp.getItemBySlot(slot).getItem() instanceof MiraculousSuitItem) {
                    sp.setItemSlot(slot, ItemStack.EMPTY);
                }
            }
            return;
        }
        EquipmentSlot[] slots = {EquipmentSlot.FEET, EquipmentSlot.LEGS, EquipmentSlot.CHEST, EquipmentSlot.HEAD};
        ListTag list = st.getSavedArmor();
        for (int i = 0; i < slots.length && i < list.size(); i++) {
            ItemStack restored = ItemStack.of(list.getCompound(i));
            sp.setItemSlot(slots[i], restored);
        }
        st.clearSavedArmor();
    }

    private static void removeSuitWeapons(ServerPlayer sp) {
        for (int i = 0; i < sp.getInventory().getContainerSize(); i++) {
            if (sp.getInventory().getItem(i).getItem() instanceof MiraculousWeaponItem) {
                sp.getInventory().setItem(i, ItemStack.EMPTY);
            }
        }
    }

    private static void grantSignatureWeapon(ServerPlayer sp, MiraculousType type) {
        removeSuitWeapons(sp);
        ItemStack weapon = new ItemStack(ModItems.WEAPONS.get(type).get());
        ItemStack main = sp.getMainHandItem();
        if (main.isEmpty()) {
            sp.setItemSlot(EquipmentSlot.MAINHAND, weapon);
        } else if (main.getItem() instanceof MiraculousJewelItem) {
            ItemStack jewelCopy = main.copy();
            sp.setItemSlot(EquipmentSlot.MAINHAND, weapon);
            if (!sp.getInventory().add(jewelCopy)) sp.drop(jewelCopy, false);
        } else if (!sp.getInventory().add(weapon)) {
            sp.drop(weapon, false);
        }
    }

    public static void applySpeedModifier(ServerPlayer sp, MiraculousType type) {
        AttributeInstance inst = sp.getAttribute(Attributes.MOVEMENT_SPEED);
        if (inst == null) return;
        inst.removeModifier(SPEED_MOD_UUID);
        if (type != null) {
            double bonus = Math.max(0.0, type.getSprintSpeedMultiplier() - 1.0);
            inst.addTransientModifier(new AttributeModifier(SPEED_MOD_UUID, "Miraculous agility", bonus, AttributeModifier.Operation.MULTIPLY_TOTAL));
        }
    }

    private static void spawnTransformWave(ServerLevel sl, ServerPlayer sp, MiraculousType type, int wave) {
        Vec3 p = sp.position();
        int c1 = type.getGlowColor();
        int c2 = type.getPrimaryColor();
        ModNetwork.broadcastVfx(sl, VfxType.HELIX_RIBBON, p, new Vec3(wave * 1.1, 0, 0), 1.9f + wave * 0.25f, c1, c2, 24);
        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, p.add(0, 0.2 + wave * 0.4, 0), Vec3.ZERO, 2.2f + wave * 0.9f, c1, type.getAccentColor(), 18);
        switch (type) {
            case LADYBUG -> ModNetwork.broadcastVfx(sl, VfxType.SWARM_LADYBUG, p.add(0, 1.1, 0), Vec3.ZERO, 2.6f, 0xFF2E63, 0xFFD166, 26);
            case CAT -> ModNetwork.broadcastVfx(sl, VfxType.CLAW_GASH, p.add(0, 1.2, 0), new Vec3(sp.getYRot() + wave * 90, 0, 35), 2.8f, 0x39FF7A, 0x0A1F12, 18);
            case FOX -> ModNetwork.broadcastVfx(sl, VfxType.ENERGY_ORB, p.add(0, 1.2, 0), Vec3.ZERO, 1.8f, 0xFFB84D, 0xFFF2D6, 20);
            case TURTLE -> ModNetwork.broadcastVfx(sl, VfxType.HEX_DOME, p, Vec3.ZERO, 2.4f + wave * 0.4f, 0x4CFFA0, 0x228048, 22);
            case BEE -> ModNetwork.broadcastVfx(sl, VfxType.TORNADO_VORTEX, p, Vec3.ZERO, 2.0f, 0xFFE65C, 0x18161C, 22);
            case BUTTERFLY -> ModNetwork.broadcastVfx(sl, VfxType.SWARM_BUTTERFLY, p.add(0, 1.2, 0), Vec3.ZERO, 3.2f, 0xC96BFF, 0x2A0E42, 28);
            case PEACOCK -> ModNetwork.broadcastVfx(sl, VfxType.SWARM_FEATHER, p.add(0, 1.2, 0), Vec3.ZERO, 3.2f, 0x1CCAD8, 0xFF4FD8, 28);
            case DRAGON -> {
                ModNetwork.broadcastVfx(sl, VfxType.TORNADO_VORTEX, p, Vec3.ZERO, 2.5f, 0x5CE1E6, 0x38A3FF, 22);
                ModNetwork.broadcastVfx(sl, VfxType.LIGHTNING_BOLT, p.add(Math.cos(wave * 2.1) * 2.0, 5.5, Math.sin(wave * 2.1) * 2.0), p.add(0, 0.2, 0), 0.35f, 0xFFE866, 0xFFFFFF, 10);
            }
        }
    }

    public static void freezeWithVenom(ServerLevel sl, LivingEntity target, int ticks) {
        boolean hadNoAi = target instanceof Mob m && m.isNoAi();
        if (target instanceof Mob m) {
            m.setNoAi(true);
            m.setTarget(null);
        }
        VENOM_FROZEN.put(target.getUUID(), new FrozenVictim(sl.dimension(), target.position(), target.getYRot(), target.getXRot(), hadNoAi, ticks));
        ModNetwork.broadcastVfx(sl, VfxType.HEX_COCOON, target.position(), Vec3.ZERO, Math.max(1.2f, target.getBbHeight() * 0.72f), 0xFFE65C, 0xF2B705, ticks);
    }

    public static boolean isVenomFrozen(Entity e) {
        return VENOM_FROZEN.containsKey(e.getUUID());
    }

    public static void spawnShelter(ServerLevel sl, UUID owner, Vec3 center, double radius, int ticks) {
        SHELTER_DOMES.add(new ShelterDome(sl.dimension(), owner, center, radius, ticks));
        ModNetwork.broadcastVfx(sl, VfxType.HEX_DOME, center, Vec3.ZERO, (float) radius, 0x4CFFA0, 0x228048, ticks);
    }

    public static int getActiveShelterCount() { return SHELTER_DOMES.size(); }
    public static int getVenomFrozenCount() { return VENOM_FROZEN.size(); }

    public static void tickWorldEffects(MinecraftServer server) {
        // Venom paralysis lock
        Iterator<Map.Entry<UUID, FrozenVictim>> it = VENOM_FROZEN.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, FrozenVictim> entry = it.next();
            FrozenVictim fv = entry.getValue();
            ServerLevel sl = server.getLevel(fv.dim);
            Entity e = sl == null ? null : sl.getEntity(entry.getKey());
            fv.ticksLeft--;
            if (!(e instanceof LivingEntity le) || !le.isAlive() || fv.ticksLeft <= 0) {
                if (e instanceof Mob m) m.setNoAi(fv.hadNoAi);
                if (sl != null && e != null) {
                    ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, e.position().add(0, 1, 0), Vec3.ZERO, 2.2f, 0xFFE65C, 0x18161C, 14);
                    sl.playSound(null, e.blockPosition(), SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 0.75f, 1.5f);
                }
                it.remove();
                continue;
            }
            le.setDeltaMovement(Vec3.ZERO);
            le.teleportTo(fv.pos.x, fv.pos.y, fv.pos.z);
            le.setYRot(fv.yRot);
            le.setXRot(fv.xRot);
        }

        // Shelter geodesic domes
        Iterator<ShelterDome> dit = SHELTER_DOMES.iterator();
        while (dit.hasNext()) {
            ShelterDome d = dit.next();
            d.ticksLeft--;
            ServerLevel sl = server.getLevel(d.dim);
            if (sl == null || d.ticksLeft <= 0) {
                if (sl != null) {
                    ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, d.center.add(0, 0.5, 0), Vec3.ZERO, (float) d.radius + 1.5f, 0x4CFFA0, 0xA6E26B, 18);
                }
                dit.remove();
                continue;
            }
            AABB box = new AABB(d.center.subtract(d.radius + 1.5, d.radius + 1.5, d.radius + 1.5),
                                d.center.add(d.radius + 1.5, d.radius + 1.5, d.radius + 1.5));
            for (Entity e : sl.getEntities((Entity) null, box, Entity::isAlive)) {
                Vec3 diff = e.position().subtract(d.center);
                double dist = diff.length();
                if (e instanceof Player p) {
                    if (dist <= d.radius && d.ticksLeft % 20 == 0) {
                        p.heal(1.5f);
                        p.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, 30, 1, true, false));
                    }
                } else if (e instanceof Enemy || e instanceof Projectile) {
                    if (e instanceof Projectile proj && proj.getOwner() != null && proj.getOwner().getUUID().equals(d.ownerUuid)) {
                        continue;
                    }
                    if (dist < d.radius + 0.6) {
                        Vec3 out = dist < 0.05 ? new Vec3(1, 0.2, 0) : diff.normalize();
                        e.setDeltaMovement(out.scale(0.85).add(0, 0.18, 0));
                        e.hurtMarked = true;
                        if (d.ticksLeft % 8 == 0) {
                            ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, e.position().add(0, 0.8, 0), Vec3.ZERO, 1.5f, 0x4CFFA0, 0xFFFFFF, 10);
                        }
                    }
                }
            }
        }
    }

    @SubscribeEvent
    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer sp)) return;
        ServerLevel sl = sp.serverLevel();
        PlayerMiraculousState st = get(sp);

        // Handle active transformation / detransformation cutscene
        if (st.isInCutscene()) {
            int rem = st.getCutsceneTicks() - 1;
            st.setCutsceneTicks(rem);
            if (!st.isDetransforming()) {
                MiraculousType pt = st.getPendingType();
                int elapsed = MiraculousType.CUTSCENE_TICKS - rem;
                // Gentle invulnerability & zero fall damage during cutscene
                sp.fallDistance = 0f;
                sp.setDeltaMovement(sp.getDeltaMovement().multiply(0.45, 0.5, 0.45));
                sp.hurtMarked = true;
                if (pt != null) {
                    if (elapsed == 12) { SoundChoreography.playTransformBeat(sl, sp.blockPosition(), pt, 1); spawnTransformWave(sl, sp, pt, 1); }
                    if (elapsed == 18) { sp.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.getSuitPiece(pt, EquipmentSlot.FEET))); }
                    if (elapsed == 28) {
                        sp.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.getSuitPiece(pt, EquipmentSlot.LEGS)));
                        SoundChoreography.playTransformBeat(sl, sp.blockPosition(), pt, 2);
                        spawnTransformWave(sl, sp, pt, 2);
                    }
                    if (elapsed == 38) {
                        sp.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.getSuitPiece(pt, EquipmentSlot.CHEST)));
                        SoundChoreography.playTransformBeat(sl, sp.blockPosition(), pt, 3);
                    }
                    if (elapsed == 48) {
                        sp.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.getSuitPiece(pt, EquipmentSlot.HEAD)));
                        SoundChoreography.playTransformBeat(sl, sp.blockPosition(), pt, 4);
                        ModNetwork.sendShake(sp, 3.2f, 10, pt.getGlowColor());
                        ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 1.0, 0), Vec3.ZERO, 6.5f, pt.getGlowColor(), 0xFFFFFF, 22);
                    }
                    if (elapsed == 54) {
                        grantSignatureWeapon(sp, pt);
                    }
                    if (rem == 0) {
                        st.setActiveType(pt);
                        st.setPendingType(null);
                        applySpeedModifier(sp, pt);
                        save(sp);
                        ModNetwork.syncState(sp, st);
                    }
                }
            } else if (rem == 0) {
                st.setDetransforming(false);
                st.setActiveType(null);
                st.setPendingType(null);
                applySpeedModifier(sp, null);
                restoreArmor(sp, st);
                removeSuitWeapons(sp);
                save(sp);
                ModNetwork.syncState(sp, st);
            }
            return;
        }

        st.tickTimers();
        MiraculousType active = st.getActiveType();
        if (active == null) return;

        MovementSystem.tickTransformedMovement(sp, st, active);
        AbilitySystem.tickActiveAbilities(sp, st, active);

        // Ambient armed-power VFX
        if (sp.tickCount % 5 == 0) {
            Vec3 handPos = sp.getEyePosition().add(sp.getLookAngle().scale(0.65)).add(0, -0.25, 0);
            if (st.getCataclysmArmedTicks() > 0) {
                ModNetwork.broadcastVfx(sl, VfxType.ENERGY_ORB, handPos, Vec3.ZERO, 0.75f, 0x39FF7A, 0x050D08, 8);
            }
            if (st.getVenomArmedTicks() > 0) {
                ModNetwork.broadcastVfx(sl, VfxType.ENERGY_ORB, handPos, Vec3.ZERO, 0.65f, 0xFFE65C, 0x18161C, 8);
            }
            if (st.getYoyoShieldTicks() > 0) {
                ModNetwork.broadcastVfx(sl, VfxType.SPIN_DISC, sp.getEyePosition().add(sp.getLookAngle().scale(1.25)),
                    new Vec3(sp.getYRot(), sp.getXRot(), 0), 1.9f, 0xFF2E63, 0xFFFFFF, 7);
            }
            if (st.getAegisGuardTicks() > 0) {
                ModNetwork.broadcastVfx(sl, VfxType.SPIN_DISC, sp.getEyePosition().add(sp.getLookAngle().scale(1.2)),
                    new Vec3(sp.getYRot(), sp.getXRot(), 0), 2.1f, 0x4CFFA0, 0xA6E26B, 7);
            }
        }

        // Sync periodically so HUD cooldowns & combo bar stay crisp
        if (sp.tickCount % 2 == 0) {
            ModNetwork.syncState(sp, st);
        }
    }

    @SubscribeEvent
    public static void onLivingHurt(LivingHurtEvent event) {
        if (event.getEntity().level().isClientSide) return;
        // Venom paralysis amplifies damage by +50%!
        if (isVenomFrozen(event.getEntity())) {
            event.setAmount(event.getAmount() * 1.5f);
        }

        if (event.getEntity() instanceof ServerPlayer sp) {
            PlayerMiraculousState st = get(sp);
            if (st.isInCutscene()) {
                event.setCanceled(true);
                return;
            }
            if (st.getYoyoShieldTicks() > 0) {
                Entity direct = event.getSource().getDirectEntity();
                if (direct instanceof Projectile proj) {
                    proj.setDeltaMovement(sp.getLookAngle().scale(1.8));
                    proj.hurtMarked = true;
                    event.setCanceled(true);
                    sp.level().playSound(null, sp.blockPosition(), SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0f, 1.55f);
                    return;
                }
                event.setAmount(event.getAmount() * 0.25f);
            }
            if (st.getAegisGuardTicks() > 0) {
                event.setAmount(event.getAmount() * 0.15f);
                Entity attacker = event.getSource().getEntity();
                if (attacker instanceof LivingEntity le && le != sp) {
                    le.hurt(sp.damageSources().thorns(sp), 5.0f);
                    Vec3 push = le.position().subtract(sp.position()).normalize().scale(0.95).add(0, 0.35, 0);
                    le.push(push.x, push.y, push.z);
                }
            }
        }
    }

    @SubscribeEvent
    public static void onLivingFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        PlayerMiraculousState st = get(sp);
        MiraculousType active = st.getActiveType();
        if (active == null) return;
        float dist = event.getDistance();
        // Miraculous heroes land gracefully from Parisian rooftops!
        if (active == MiraculousType.TURTLE && dist > 5.0f) {
            ServerLevel sl = sp.serverLevel();
            ModNetwork.broadcastVfx(sl, VfxType.SHOCKWAVE_RING, sp.position().add(0, 0.2, 0), Vec3.ZERO, 4.5f, 0x4CFFA0, 0x228048, 16);
            for (LivingEntity le : sl.getEntitiesOfClass(LivingEntity.class, sp.getBoundingBox().inflate(4.5), e -> e != sp && e.isAlive())) {
                Vec3 out = le.position().subtract(sp.position()).normalize().scale(0.9).add(0, 0.4, 0);
                le.push(out.x, out.y, out.z);
                le.hurt(sp.damageSources().playerAttack(sp), 4.0f);
            }
            ModNetwork.sendShake(sp, 2.8f, 8, 0x4CFFA0);
        }
        event.setDamageMultiplier(0.0f);
    }

    @SubscribeEvent
    public static void onLeftClickBlock(PlayerInteractEvent.LeftClickBlock event) {
        if (event.getLevel().isClientSide || !(event.getEntity() instanceof ServerPlayer sp)) return;
        PlayerMiraculousState st = get(sp);
        if (st.getActiveType() == MiraculousType.CAT && st.getCataclysmArmedTicks() > 0) {
            AbilitySystem.detonateCataclysmBlock(sp, st, event.getPos());
        }
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            PlayerMiraculousState st = get(sp);
            applySpeedModifier(sp, st.getActiveType());
            ModNetwork.syncState(sp, st);
        }
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer sp) {
            save(sp);
            STATES.remove(sp.getUUID());
        }
    }

    @SubscribeEvent
    public static void onClone(PlayerEvent.Clone event) {
        CompoundTag tag = event.getOriginal().getPersistentData().getCompound(NBT_KEY);
        if (!tag.isEmpty()) {
            event.getEntity().getPersistentData().put(NBT_KEY, tag.copy());
        }
        if (event.getEntity() instanceof ServerPlayer sp) {
            STATES.remove(sp.getUUID());
            PlayerMiraculousState st = get(sp);
            if (event.isWasDeath()) {
                st.clearCombatStates();
                st.setActiveType(null);
            }
            applySpeedModifier(sp, st.getActiveType());
            ModNetwork.syncState(sp, st);
        }
    }
}
