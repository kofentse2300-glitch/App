package com.blockbody.server;

import com.blockbody.body.BodyAccess;
import com.blockbody.body.BodySlot;
import com.blockbody.body.BodyState;
import com.blockbody.eval.BlockEvaluationSummary;
import com.blockbody.eval.BlockEvaluator;
import com.blockbody.eval.BlockTrait;
import com.blockbody.network.ModNetwork;
import com.blockbody.network.SyncBodyStateS2CPacket;
import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.ForgeMod;
import net.minecraftforge.common.TierSortingRegistry;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityEvent;
import net.minecraftforge.event.entity.living.LivingChangeTargetEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.living.LivingFallEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import java.util.List;
import java.util.UUID;

public final class BodyGameplayHandler {
    private static final UUID HEALTH_MOD_UUID = UUID.fromString("3b2c4e1a-8a91-4d10-91f2-100000000001");
    private static final UUID ARMOR_MOD_UUID = UUID.fromString("3b2c4e1a-8a91-4d10-91f2-100000000002");
    private static final UUID TOUGHNESS_MOD_UUID = UUID.fromString("3b2c4e1a-8a91-4d10-91f2-100000000003");
    private static final UUID DAMAGE_MOD_UUID = UUID.fromString("3b2c4e1a-8a91-4d10-91f2-100000000004");
    private static final UUID ATTACK_SPEED_MOD_UUID = UUID.fromString("3b2c4e1a-8a91-4d10-91f2-100000000005");
    private static final UUID MOVE_SPEED_MOD_UUID = UUID.fromString("3b2c4e1a-8a91-4d10-91f2-100000000006");
    private static final UUID KB_RESIST_MOD_UUID = UUID.fromString("3b2c4e1a-8a91-4d10-91f2-100000000007");
    private static final UUID STEP_HEIGHT_MOD_UUID = UUID.fromString("3b2c4e1a-8a91-4d10-91f2-100000000008");
    private static final UUID LUCK_MOD_UUID = UUID.fromString("3b2c4e1a-8a91-4d10-91f2-100000000009");

    private static final String TAG_INITIALIZED = "blockbody_initialized_v1";
    private static final String TAG_BLAST_CD = "blockbody_blast_cd";

    public static void onBodyChanged(ServerPlayer player) {
        applyBodyAttributes(player);
        player.refreshDimensions();
        ModNetwork.syncToTrackingAndSelf(player, new SyncBodyStateS2CPacket(player.getId(), BodyAccess.get(player).save()));
    }

    public static void applyBodyAttributes(ServerPlayer player) {
        BodyState state = BodyAccess.get(player);
        BlockEvaluationSummary summary = BlockEvaluator.summarize(state);

        setModifier(player, Attributes.MAX_HEALTH, HEALTH_MOD_UUID, "blockbody_health", summary.maxHealth() - 20.0);
        setModifier(player, Attributes.ARMOR, ARMOR_MOD_UUID, "blockbody_armor", summary.armor());
        setModifier(player, Attributes.ARMOR_TOUGHNESS, TOUGHNESS_MOD_UUID, "blockbody_toughness", summary.toughness());
        setModifier(player, Attributes.ATTACK_DAMAGE, DAMAGE_MOD_UUID, "blockbody_damage", summary.attackDamage());
        setModifier(player, Attributes.ATTACK_SPEED, ATTACK_SPEED_MOD_UUID, "blockbody_atk_speed", summary.attackSpeedBonus());
        setModifier(player, Attributes.MOVEMENT_SPEED, MOVE_SPEED_MOD_UUID, "blockbody_move_speed", summary.moveSpeedBonus());
        setModifier(player, Attributes.KNOCKBACK_RESISTANCE, KB_RESIST_MOD_UUID, "blockbody_kb_resist", summary.knockbackResistance());
        setModifier(player, ForgeMod.STEP_HEIGHT_ADDITION.get(), STEP_HEIGHT_MOD_UUID, "blockbody_step_height", summary.stepHeightBonus());
        setModifier(player, Attributes.LUCK, LUCK_MOD_UUID, "blockbody_luck", summary.hasTrait(BlockTrait.LOOT_FORTUNE) ? 2.0 : 0.0);

        if (player.getHealth() > player.getMaxHealth()) {
            player.setHealth(player.getMaxHealth());
        }
    }

    private static void setModifier(ServerPlayer player, Attribute attr, UUID id, String name, double amount) {
        AttributeInstance inst = player.getAttribute(attr);
        if (inst == null) return;
        inst.removeModifier(id);
        if (Math.abs(amount) > 1e-6) {
            inst.addPermanentModifier(new AttributeModifier(id, name, amount, AttributeModifier.Operation.ADDITION));
        }
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        applyBodyAttributes(sp);
        if (!sp.getPersistentData().getBoolean(TAG_INITIALIZED)) {
            sp.getPersistentData().putBoolean(TAG_INITIALIZED, true);
            sp.setHealth(sp.getMaxHealth());
            sp.displayClientMessage(Component.literal("You spawned as a Rolling Head! Open Inventory [E] or press [B] to build YOUR BODY from any block.")
                    .withStyle(ChatFormatting.GOLD), false);
        }
        sp.refreshDimensions();
        ModNetwork.syncToTrackingAndSelf(sp, new SyncBodyStateS2CPacket(sp.getId(), BodyAccess.get(sp).save()));
    }

    @SubscribeEvent
    public void onStartTracking(PlayerEvent.StartTracking event) {
        if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer observer) {
            ModNetwork.syncToPlayer(observer, new SyncBodyStateS2CPacket(target.getId(), BodyAccess.get(target).save()));
        }
    }

    @SubscribeEvent
    public void onLivingDeath(LivingDeathEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer sp)) return;
        if (!sp.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
            BodyState state = BodyAccess.get(sp);
            for (BodySlot slot : BodySlot.values()) {
                ItemStack stack = state.getStack(slot);
                if (!stack.isEmpty()) {
                    sp.drop(stack.copy(), true, false);
                }
            }
            state.clear();
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        if (!(event.getEntity() instanceof ServerPlayer newPlayer)) return;
        Player oldPlayer = event.getOriginal();
        boolean keep = !event.isWasDeath() || newPlayer.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY);
        if (keep) {
            BodyAccess.get(newPlayer).copyFrom(BodyAccess.get(oldPlayer));
        } else {
            BodyAccess.get(newPlayer).clear();
        }
        newPlayer.getPersistentData().putBoolean(TAG_INITIALIZED, true);
        applyBodyAttributes(newPlayer);
        if (event.isWasDeath()) {
            newPlayer.setHealth(newPlayer.getMaxHealth());
        }
        newPlayer.refreshDimensions();
        ModNetwork.syncToTrackingAndSelf(newPlayer, new SyncBodyStateS2CPacket(newPlayer.getId(), BodyAccess.get(newPlayer).save()));
    }

    @SubscribeEvent
    public void onEntitySize(EntityEvent.Size event) {
        if (!(event.getEntity() instanceof Player player)) return;
        BodyState state = BodyAccess.get(player);
        Pose pose = event.getPose();
        if (pose == Pose.SWIMMING || pose == Pose.FALL_FLYING || pose == Pose.SLEEPING || pose == Pose.DYING) {
            return;
        }
        if (state.isJustRollingHead()) {
            event.setNewSize(EntityDimensions.scalable(0.55F, 0.55F));
            event.setNewEyeHeight(0.32F);
        } else if (state.hasTorso() && !state.hasAnyLeg()) {
            event.setNewSize(EntityDimensions.scalable(0.60F, 1.15F));
            event.setNewEyeHeight(0.95F);
        } else if (!state.hasTorso() && state.hasAnyLeg()) {
            event.setNewSize(EntityDimensions.scalable(0.60F, 1.25F));
            event.setNewEyeHeight(1.05F);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END) return;
        Player player = event.player;
        BodyState state = BodyAccess.get(player);
        BlockEvaluationSummary summary = BlockEvaluator.summarize(state);

        // Client & server movement feel: wall climb and jump boost
        if (summary.hasTrait(BlockTrait.WALL_CLIMB) && player.horizontalCollision && !player.isShiftKeyDown()) {
            Vec3 vel = player.getDeltaMovement();
            if (vel.y < 0.22) {
                player.setDeltaMovement(vel.x, 0.22, vel.z);
                player.fallDistance = 0.0f;
            }
        }
        if (summary.jumpBoost() > 0.05f && !player.onGround() && player.getDeltaMovement().y > 0.25 && player.getDeltaMovement().y < 0.45 && player.tickCount % 3 == 0) {
            // Subtle upward assist when jumping with elastic legs
            if (player.getJumpBoostPower() <= 0) {
                player.setDeltaMovement(player.getDeltaMovement().add(0, summary.jumpBoost() * 0.14, 0));
            }
        }

        if (!(player instanceof ServerPlayer sp)) return;

        int blastCd = sp.getPersistentData().getInt(TAG_BLAST_CD);
        if (blastCd > 0) {
            sp.getPersistentData().putInt(TAG_BLAST_CD, blastCd - 1);
        }

        // Throttled periodic aura effects (every 20 ticks = 1s)
        if (sp.tickCount % 20 == 0) {
            if (summary.hasTrait(BlockTrait.LUMINOUS)) {
                sp.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 260, 0, true, false, false));
            }
            if (summary.hasTrait(BlockTrait.AQUATIC)) {
                sp.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, true, false, false));
                if (sp.isInWaterOrRain()) {
                    sp.addEffect(new MobEffectInstance(MobEffects.DOLPHINS_GRACE, 60, 0, true, false, false));
                }
            }
            if (summary.hasTrait(BlockTrait.HASTE_ENERGY)) {
                sp.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 60, 0, true, false, false));
            }
            if (summary.hasTrait(BlockTrait.FIRE_IMMUNITY) && sp.isOnFire()) {
                sp.clearFire();
            }
            if (summary.hasTrait(BlockTrait.SOUL_STRIDE) && sp.hasEffect(MobEffects.WITHER)) {
                sp.removeEffect(MobEffects.WITHER);
            }
        }

        // Gentle regeneration every 80 ticks (4s)
        if (summary.hasTrait(BlockTrait.REGEN_NATURE) && sp.tickCount % 80 == 0) {
            if (sp.getHealth() < sp.getMaxHealth()) {
                sp.heal(1.0f);
            }
        }

        // Shield ward periodic absorption every 300 ticks (15s)
        if (summary.hasTrait(BlockTrait.SHIELD_WARD) && sp.tickCount % 300 == 0) {
            if (sp.getAbsorptionAmount() < 4.0f) {
                sp.addEffect(new MobEffectInstance(MobEffects.ABSORPTION, 320, 0, true, false, true));
            }
        }
    }

    @SubscribeEvent
    public void onBreakSpeed(PlayerEvent.BreakSpeed event) {
        Player player = event.getEntity();
        if (!player.getMainHandItem().isEmpty()) return;
        BodyState state = BodyAccess.get(player);
        BlockEvaluationSummary summary = BlockEvaluator.summarize(state);
        event.setNewSpeed(event.getOriginalSpeed() * summary.miningSpeedMultiplier());
    }

    @SubscribeEvent
    public void onHarvestCheck(PlayerEvent.HarvestCheck event) {
        Player player = event.getEntity();
        if (!player.getMainHandItem().isEmpty()) return;
        BodyState state = BodyAccess.get(player);
        if (!state.hasMainArm()) return;
        BlockEvaluationSummary summary = BlockEvaluator.summarize(state);
        int tierIdx = summary.miningHarvestTier();
        if (tierIdx <= 0) return;

        Tier tier = switch (tierIdx) {
            case 1 -> Tiers.STONE;
            case 2 -> Tiers.IRON;
            case 3 -> Tiers.DIAMOND;
            default -> Tiers.NETHERITE;
        };
        if (TierSortingRegistry.isCorrectTierForDrops(tier, event.getTargetBlock())) {
            event.setCanHarvest(true);
        }
    }

    @SubscribeEvent
    public void onLivingHurt(LivingHurtEvent event) {
        // 1. Player dealing melee damage with evaluated arm traits
        if (event.getSource().getEntity() instanceof ServerPlayer attacker) {
            BodyState state = BodyAccess.get(attacker);
            BlockEvaluationSummary summary = BlockEvaluator.summarize(state);
            LivingEntity target = event.getEntity();
            ServerLevel level = attacker.serverLevel();

            if (summary.hasTrait(BlockTrait.IGNITE_ON_HIT)) {
                target.setSecondsOnFire(4);
                level.sendParticles(ParticleTypes.FLAME, target.getX(), target.getY(0.5), target.getZ(), 8, 0.25, 0.25, 0.25, 0.03);
            }
            if (summary.hasTrait(BlockTrait.FREEZE_ON_HIT)) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 70, 1));
                target.setTicksFrozen(Math.min(200, target.getTicksFrozen() + 100));
                level.sendParticles(ParticleTypes.SNOWFLAKE, target.getX(), target.getY(0.5), target.getZ(), 10, 0.25, 0.25, 0.25, 0.03);
            }
            if (summary.hasTrait(BlockTrait.BOUNCE_SLIME)) {
                Vec3 dir = target.position().subtract(attacker.position()).normalize();
                target.push(dir.x * 1.1, 0.45, dir.z * 1.1);
                level.sendParticles(ParticleTypes.ITEM_SLIME, target.getX(), target.getY(0.5), target.getZ(), 10, 0.25, 0.25, 0.25, 0.05);
            }
            if (summary.hasTrait(BlockTrait.STICKY_HONEY)) {
                target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 90, 2));
            }
            if (summary.hasTrait(BlockTrait.WITHER_TOUCH)) {
                target.addEffect(new MobEffectInstance(MobEffects.WITHER, 60, 0));
            }
            if (summary.hasTrait(BlockTrait.LUMINOUS)) {
                target.addEffect(new MobEffectInstance(MobEffects.GLOWING, 100, 0));
            }
            if (summary.hasTrait(BlockTrait.THORNS)) {
                event.setAmount(event.getAmount() + 1.5f);
            }
            if (summary.hasTrait(BlockTrait.EXPLOSIVE_CORE) && attacker.getPersistentData().getInt(TAG_BLAST_CD) <= 0) {
                attacker.getPersistentData().putInt(TAG_BLAST_CD, 60);
                triggerKineticBlast(level, attacker, target.position(), 3.2, 4.0f);
            }
        }

        // 2. Player receiving damage with defensive body/heart traits
        if (event.getEntity() instanceof ServerPlayer victim) {
            BodyState state = BodyAccess.get(victim);
            BlockEvaluationSummary summary = BlockEvaluator.summarize(state);

            if (summary.hasTrait(BlockTrait.FIRE_IMMUNITY) && event.getSource().is(DamageTypeTags.IS_FIRE)) {
                victim.clearFire();
                event.setCanceled(true);
                return;
            }
            if (summary.hasTrait(BlockTrait.THORNS) && event.getSource().getEntity() instanceof LivingEntity mob && mob != victim) {
                mob.hurt(victim.damageSources().thorns(victim), 2.5f);
            }
            if (summary.hasTrait(BlockTrait.EXPLOSIVE_CORE)
                    && victim.getHealth() - event.getAmount() <= victim.getMaxHealth() * 0.35f
                    && victim.getPersistentData().getInt(TAG_BLAST_CD) <= 0) {
                victim.getPersistentData().putInt(TAG_BLAST_CD, 160);
                triggerKineticBlast(victim.serverLevel(), victim, victim.position(), 4.5, 5.5f);
            }
        }
    }

    private static void triggerKineticBlast(ServerLevel level, ServerPlayer owner, Vec3 center, double radius, float dmg) {
        level.playSound(null, center.x, center.y, center.z, SoundEvents.GENERIC_EXPLODE, SoundSource.PLAYERS, 0.7f, 1.3f);
        level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y + 0.5, center.z, 4, 0.3, 0.3, 0.3, 0.0);
        AABB box = new AABB(center, center).inflate(radius);
        List<LivingEntity> nearby = level.getEntitiesOfClass(LivingEntity.class, box, e -> e != owner && e.isAlive());
        for (LivingEntity e : nearby) {
            Vec3 away = e.position().subtract(center).normalize();
            e.hurt(owner.damageSources().playerAttack(owner), dmg);
            e.push(away.x * 0.9, 0.35, away.z * 0.9);
        }
    }

    @SubscribeEvent
    public void onLivingFall(LivingFallEvent event) {
        if (!(event.getEntity() instanceof Player player)) return;
        BodyState state = BodyAccess.get(player);
        BlockEvaluationSummary summary = BlockEvaluator.summarize(state);

        if (summary.hasTrait(BlockTrait.BOUNCE_SLIME) && !player.isShiftKeyDown() && event.getDistance() > 2.2f) {
            event.setDamageMultiplier(0.0f);
            Vec3 vel = player.getDeltaMovement();
            double bounceY = Math.min(1.15, 0.38 + event.getDistance() * 0.055);
            player.setDeltaMovement(vel.x, bounceY, vel.z);
            player.hurtMarked = true;
            if (!player.level().isClientSide) {
                player.level().playSound(null, player.blockPosition(), SoundEvents.SLIME_BLOCK_FALL, SoundSource.PLAYERS, 0.9f, 1.15f);
            }
            return;
        }

        if (summary.fallDamageReduction() > 0.0f) {
            event.setDamageMultiplier(Math.max(0.0f, event.getDamageMultiplier() * (1.0f - summary.fallDamageReduction())));
        }
    }

    @SubscribeEvent
    public void onChangeTarget(LivingChangeTargetEvent event) {
        if (!(event.getNewTarget() instanceof ServerPlayer sp)) return;
        BodyState state = BodyAccess.get(sp);
        if (!state.hasTorso()) return;
        BlockEvaluationSummary summary = BlockEvaluator.summarize(state);
        if (summary.hasTrait(BlockTrait.STEALTH_GLASS) && event.getEntity().distanceToSqr(sp) > 36.0) {
            event.setCanceled(true);
        }
    }
}
