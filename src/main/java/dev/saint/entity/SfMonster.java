package dev.saint.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;

public class SfMonster extends Monster {
    private Kind kind;
    public dev.saint.boss.Bosses.State boss;

    public SfMonster(EntityType<? extends SfMonster> type, Level level) {
        super(type, level);
        if (kind().flying) {
            moveControl = new FlyingMoveControl(this, 10, true);
            setNoGravity(true);
        }
        setMaxUpStep(1.0f);
        xpReward = 6;
    }

    public Kind kind() {
        if (kind == null) {
            ResourceLocation key = ForgeRegistries.ENTITY_TYPES.getKey(getType());
            kind = key == null ? Kind.EMBER_IMP : Kind.byId(key.getPath());
            if (kind == null) kind = Kind.EMBER_IMP;
        }
        return kind;
    }

    public static AttributeSupplier.Builder attributes(Kind k) {
        return Monster.createMonsterAttributes().add(Attributes.MAX_HEALTH, k.health).add(Attributes.ATTACK_DAMAGE, k.damage)
                .add(Attributes.MOVEMENT_SPEED, k.speed).add(Attributes.FOLLOW_RANGE, k.isBoss() ? 64 : 32).add(Attributes.KNOCKBACK_RESISTANCE, k.isBoss() ? 1.0 : k.scale > 1.2f ? 0.6 : 0.0)
                .add(Attributes.FLYING_SPEED, k.speed);
    }

    @Override
    protected PathNavigation createNavigation(Level level) {
        if (kind().flying) {
            FlyingPathNavigation n = new FlyingPathNavigation(this, level);
            n.setCanOpenDoors(false);
            n.setCanFloat(true);
            n.setCanPassDoors(true);
            return n;
        }
        return super.createNavigation(level);
    }

    @Override
    protected void registerGoals() {
        if (kind() == Kind.KRAKEN) {
            goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 40f));
            targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
            return;
        }
        goalSelector.addGoal(0, new FloatGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.1, false));
        if (kind().flying) goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 1.0));
        else goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 10f));
        goalSelector.addGoal(7, new RandomLookAroundGoal(this));
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
    }

    @Override
    public boolean causeFallDamage(float f, float m, DamageSource s) {
        return !kind().flying && super.causeFallDamage(f, m, s);
    }

    @Override
    protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
        if (!kind().flying) super.checkFallDamage(y, onGround, state, pos);
    }

    @Override
    public boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean doHurtTarget(net.minecraft.world.entity.Entity target) {
        boolean hit = super.doHurtTarget(target);
        if (hit && target instanceof LivingEntity le) {
            if (kind() == Kind.EMBER_IMP || kind() == Kind.BONE_ONI) le.setSecondsOnFire(3);
            if (kind() == Kind.FROST_WOLF || kind() == Kind.SNOW_WYRMLING)
                le.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.MOVEMENT_SLOWDOWN, 60, 0));
        }
        return hit;
    }

    @Override
    public void remove(RemovalReason reason) {
        if (boss != null) boss.bar.removeAllPlayers();
        super.remove(reason);
    }

    @Override
    public boolean removeWhenFarAway(double d) {
        return !kind().isBoss() && super.removeWhenFarAway(d);
    }

    @Override
    public void aiStep() {
        super.aiStep();
        if (level().isClientSide) return;
        Kind k = kind();
        if (k.isBoss()) dev.saint.boss.Bosses.tick(this);
        if ((k == Kind.EMBER_IMP || k == Kind.BONE_ONI) && tickCount % 4 == 0)
            ((ServerLevel) level()).sendParticles(ParticleTypes.SMALL_FLAME, getX(), getY() + getBbHeight() * 0.5, getZ(), 1, 0.2, 0.3, 0.2, 0.0);
        if ((k == Kind.HAUNT || k == Kind.ELDRITCH_EYE) && tickCount % 5 == 0)
            ((ServerLevel) level()).sendParticles(k == Kind.HAUNT ? ParticleTypes.SOUL : ParticleTypes.WITCH, getX(), getY() + getBbHeight() * 0.5, getZ(), 1, 0.25, 0.3, 0.25, 0.0);
        if (k == Kind.THORN_SPRITE && tickCount % 6 == 0)
            ((ServerLevel) level()).sendParticles(ParticleTypes.HAPPY_VILLAGER, getX(), getY() + 0.4, getZ(), 1, 0.2, 0.2, 0.2, 0.0);
    }

    @Override
    protected void dropCustomDeathLoot(DamageSource src, int looting, boolean recentlyHit) {
        super.dropCustomDeathLoot(src, looting, recentlyHit);
        int coins = kind().isBoss() ? 30 + random.nextInt(20) : random.nextInt(3 + looting);
        if (coins > 0) spawnAtLocation(new ItemStack(dev.saint.Reg.GOLD_COIN.get(), coins));
        Kind k = kind();
        if (k.drop != null && random.nextFloat() < k.dropChance + looting * 0.1f) {
            var item = ForgeRegistries.ITEMS.getValue(new ResourceLocation(k.drop));
            if (item != null) spawnAtLocation(new ItemStack(item, (k.isBoss() ? 3 : 1) + random.nextInt(2)));
        }
    }
}
