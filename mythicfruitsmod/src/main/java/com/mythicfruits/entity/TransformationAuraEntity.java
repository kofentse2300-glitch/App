package com.mythicfruits.entity;

import com.mythicfruits.registry.ModEntities;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraftforge.network.NetworkHooks;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class TransformationAuraEntity extends Entity implements GeoEntity {
    private static final RawAnimation ACTIVE_ANIM = RawAnimation.begin().thenLoop("active");
    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);
    private int life = 28;

    public TransformationAuraEntity(EntityType<? extends TransformationAuraEntity> type, Level level) {
        super(type, level);
        this.noPhysics = true;
    }

    public static void spawnAt(Level level, Player player) {
        TransformationAuraEntity e = new TransformationAuraEntity(ModEntities.TRANSFORM_AURA.get(), level);
        e.setPos(player.getX(), player.getY(), player.getZ());
        level.addFreshEntity(e);
    }

    @Override public void tick() {
        super.tick();
        if (!this.level().isClientSide() && this.tickCount >= life) {
            this.discard();
        }
    }

    @Override protected void defineSynchedData() {}
    @Override protected void readAdditionalSaveData(CompoundTag tag) {}
    @Override protected void addAdditionalSaveData(CompoundTag tag) {}
    @Override public Packet<ClientGamePacketListener> getAddEntityPacket() { return NetworkHooks.getEntitySpawningPacket(this); }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "aura_controller", 0, state -> {
            state.getController().setAnimation(ACTIVE_ANIM);
            return PlayState.CONTINUE;
        }));
    }

    @Override public AnimatableInstanceCache getAnimatableInstanceCache() { return cache; }
}
