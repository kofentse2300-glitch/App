package com.ninjagomod.entity;

import com.ninjagomod.config.NinjagoConfig;
import com.ninjagomod.data.NinjagoCapability;
import com.ninjagomod.data.NinjagoElement;
import com.ninjagomod.data.PlayerNinjagoData;
import com.ninjagomod.data.QuestStage;
import com.ninjagomod.network.ModNetwork;
import com.ninjagomod.network.S2CStartCutscenePacket;
import com.ninjagomod.registry.ModEntities;
import com.ninjagomod.registry.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerBossEvent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.PacketDistributor;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class LordGarmadonEntity extends Monster implements GeoEntity {
    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("idle");
    private static final RawAnimation WALK_ANIM = RawAnimation.begin().thenLoop("walk");
    private static final RawAnimation ATTACK_ANIM = RawAnimation.begin().thenPlay("attack");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private final ServerBossEvent bossBar = new ServerBossEvent(
            Component.literal("Lord Garmadon — Wielder of the Dark Mega-Weapon").withStyle(ChatFormatting.DARK_PURPLE),
            BossEvent.BossBarColor.PURPLE,
            BossEvent.BossBarOverlay.PROGRESS
    );

    private BlockPos homePos = BlockPos.ZERO;
    private int skillCooldown = 60;
    private boolean phaseTwoTriggered = false;
    private boolean introCutscenePlayed = false;

    public LordGarmadonEntity(EntityType<? extends Monster> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
        double maxHp = NinjagoConfig.SERVER.garmadonMaxHealth.get();
        if (this.getAttribute(Attributes.MAX_HEALTH) != null) {
            this.getAttribute(Attributes.MAX_HEALTH).setBaseValue(maxHp);
            this.setHealth((float) maxHp);
        }
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 420.0D)
                .add(Attributes.MOVEMENT_SPEED, 0.30D)
                .add(Attributes.ATTACK_DAMAGE, 11.0D)
                .add(Attributes.ARMOR, 8.0D)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.85D)
                .add(Attributes.FOLLOW_RANGE, 36.0D);
    }

    public void setHomePos(BlockPos pos) {
        this.homePos = pos;
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.15D, true));
        this.goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 16.0F));
        this.targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        this.bossBar.addPlayer(player);
        if (!introCutscenePlayed) {
            introCutscenePlayed = true;
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                    new S2CStartCutscenePacket(getId(), "Lord Garmadon (4-Armed Oni)",
                            "Foolish Ninja! With the Dark Mega-Weapon forged from shadow, no realm can stand against me! Face the Dark Tornado of Destruction!",
                            "Draw Your Weapons!", "close", "", "", 140, 0xFF9333EA));
        }
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        this.bossBar.removePlayer(player);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;

        this.bossBar.setProgress(this.getHealth() / this.getMaxHealth());

        if (!phaseTwoTriggered && this.getHealth() <= this.getMaxHealth() * 0.5F) {
            phaseTwoTriggered = true;
            triggerPhaseTwo();
        }

        LivingEntity target = this.getTarget();
        if (target != null && --skillCooldown <= 0) {
            skillCooldown = phaseTwoTriggered ? 65 : 95;
            castDarkMegaWeaponAbility(target);
        }
    }

    private void triggerPhaseTwo() {
        if (!(level() instanceof ServerLevel sl)) return;
        sl.playSound(null, blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.0F, 0.85F);
        SpinjitzuTornadoEntity darkVortex = ModEntities.SPINJITZU_TORNADO.get().create(sl);
        if (darkVortex != null) {
            darkVortex.configure(this, NinjagoElement.NONE, true, 100, 6.0F, 4.2F);
            sl.addFreshEntity(darkVortex);
        }
        for (int i = -1; i <= 1; i += 2) {
            WitherSkeleton guard = EntityType.WITHER_SKELETON.create(sl);
            if (guard != null) {
                guard.moveTo(getX() + i * 3.0, getY(), getZ() + 2.0);
                guard.setCustomName(Component.literal("Shadow Oni Warrior"));
                sl.addFreshEntity(guard);
            }
        }
        for (ServerPlayer sp : this.bossBar.getPlayers()) {
            sp.sendSystemMessage(Component.literal("Lord Garmadon enters Phase 2: Dark Spinjitzu Unleashed!").withStyle(ChatFormatting.DARK_PURPLE));
        }
    }

    private void castDarkMegaWeaponAbility(LivingEntity target) {
        if (!(level() instanceof ServerLevel sl)) return;
        this.triggerAnim("garmadon_ctrl", "attack");
        Vec3 dir = target.position().add(0, 1.0, 0).subtract(this.position().add(0, 1.4, 0)).normalize();
        ElementalProjectileEntity bolt = ModEntities.ELEMENTAL_PROJECTILE.get().create(sl);
        if (bolt != null) {
            bolt.configure(this, NinjagoElement.NONE, true, 12.0F, dir.scale(1.15D));
            sl.addFreshEntity(bolt);
        }
        sl.playSound(null, blockPosition(), SoundEvents.BLAZE_SHOOT, SoundSource.HOSTILE, 0.9F, 0.65F);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (level().isClientSide) return;

        this.spawnAtLocation(new ItemStack(ModItems.DARK_MEGA_WEAPON.get()));
        this.spawnAtLocation(new ItemStack(ModItems.GOLDEN_MASTER_HELMET.get()));
        this.spawnAtLocation(new ItemStack(ModItems.GOLDEN_MASTER_CHESTPLATE.get()));
        this.spawnAtLocation(new ItemStack(ModItems.GOLDEN_MASTER_LEGGINGS.get()));
        this.spawnAtLocation(new ItemStack(ModItems.GOLDEN_MASTER_BOOTS.get()));

        for (ServerPlayer sp : this.bossBar.getPlayers()) {
            PlayerNinjagoData data = NinjagoCapability.get(sp);
            data.setGarmadonDefeated(true);
            data.advanceQuestTo(QuestStage.VICTORY);
            data.addMasteryPoints(4);
            ModNetwork.syncPlayerData(sp);
            ModNetwork.CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                    new S2CStartCutscenePacket(getId(), "Victory — Master of Spinjitzu",
                            "Lord Garmadon's Dark Mega-Weapon shatters! You have rescued all four Ninjas and restored peace across Ninjago. The Golden Master Gi is yours!",
                            "Return to Ninjago City", "victory_return",
                            "Stay on Dark Island", "close",
                            200, 0xFFFACC15));
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("PhaseTwo", phaseTwoTriggered);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        phaseTwoTriggered = tag.getBoolean("PhaseTwo");
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "garmadon_ctrl", 4, state -> {
            if (state.isMoving()) {
                state.getController().setAnimation(WALK_ANIM);
            } else {
                state.getController().setAnimation(IDLE_ANIM);
            }
            return PlayState.CONTINUE;
        }).triggerableAnim("attack", ATTACK_ANIM));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return cache;
    }
}
