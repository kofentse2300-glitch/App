package com.tidalwave.surfmod.entity;

import com.tidalwave.surfmod.physics.BizarreBlockWaveEngine;
import com.tidalwave.surfmod.registry.ModItems;
import com.tidalwave.surfmod.physics.OceanSurface;
import com.tidalwave.surfmod.physics.SurfPhysics;
import com.tidalwave.surfmod.physics.WaveSpectrumConfig;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * The Bizarre Surfboard: converts solid blocks (stone, sand, grass, deepslate) into
 * travelling wave swells, allowing the player to carve, pump, and launch off terrain waves.
 */
public class BizarreSurfboardEntity extends AbstractSurfboardEntity implements GeoEntity {

    private static final RawAnimation PULSE_ANIM = RawAnimation.begin().thenLoop("animation.bizarre_surfboard.pulse");
    private static final RawAnimation TRICK_360_ANIM = RawAnimation.begin().thenPlay("animation.surfboard.trick_360");
    private static final RawAnimation KICKFLIP_ANIM = RawAnimation.begin().thenPlay("animation.surfboard.kickflip");
    private static final RawAnimation WIPEOUT_ANIM = RawAnimation.begin().thenPlay("animation.surfboard.wipeout");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public BizarreSurfboardEntity(EntityType<? extends BizarreSurfboardEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected boolean isBizarreBoard() {
        return true;
    }

    private int launchCooldown;

    @Override
    protected SurfPhysics.Params physicsParams() {
        return SurfPhysics.Params.terrain();
    }

    @Override
    protected void stepSurfPhysics(Player rider) {
        double t = OceanSurface.timeSeconds(this.level(), 0.0f);
        double base = BizarreBlockWaveEngine.findSupportSurfaceY(this.level(), this.getX(), this.getY(), this.getZ());

        SurfPhysics.Surface surface = SurfPhysics.Surface.NONE;
        BizarreBlockWaveEngine.BlockWaveSample wave = null;
        if (!Double.isNaN(base)) {
            wave = BizarreBlockWaveEngine.sampleWithBase(base, this.getX(), this.getZ(), t);
            BizarreBlockWaveEngine.BlockWaveSample next = BizarreBlockWaveEngine.sampleWithBase(
                    base, this.getX(), this.getZ(), t + WaveSpectrumConfig.TICK_SECONDS);
            surface = new SurfPhysics.Surface(wave.surfaceY(), next.surfaceY() - wave.surfaceY(),
                    wave.normalX(), wave.normalY(), wave.normalZ(), 0.0, 0.0, wave.energy(), false);
        }

        SurfPhysics.Params params = physicsParams();
        if (rider == null) {
            params.slopePush *= 0.35;
        }
        boolean wasColliding = this.horizontalCollision;
        double speedBefore = this.getDeltaMovement().horizontalDistance();
        SurfPhysics.Outcome out = runPhysics(surface, params, rider);

        // Launch off steep crests when pumping (with a cooldown so it isn't one chime per tick)
        if (this.launchCooldown > 0) this.launchCooldown--;
        if (rider != null && this.inputPump && wave != null && wave.energy() > 0.62
                && out.contact > 0.5 && this.launchCooldown == 0) {
            Vec3 v = this.getDeltaMovement();
            this.setDeltaMovement(v.x, Math.max(v.y, 0.0) + 0.26, v.z);
            this.launchCooldown = 12;
            this.level().playSound(null, this.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.2f);
        }

        // Slamming into a wall at speed throws the rider
        if (rider != null && wasColliding && speedBefore > 0.58) {
            triggerWipeout(rider);
        }
        chooseAnimState(rider, out.speed, true);
    }

    @Override
    protected void spawnSurfaceSpray() {
        super.spawnSurfaceSpray();
        if (this.getDeltaMovement().horizontalDistance() > 0.12) {
            this.level().addParticle(
                    ParticleTypes.END_ROD,
                    this.getX(),
                    this.getY() + 0.08,
                    this.getZ(),
                    0.0, 0.04, 0.0
            );
        }
    }

    @Override
    protected ItemStack createDropStack() {
        return new ItemStack(ModItems.BIZARRE_SURFBOARD.get());
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "bizarre_controller", 2, state -> {
            return switch (getAnimState()) {
                case WIPEOUT -> state.setAndContinue(WIPEOUT_ANIM);
                case TRICK_360 -> state.setAndContinue(TRICK_360_ANIM);
                case KICKFLIP -> state.setAndContinue(KICKFLIP_ANIM);
                default -> state.setAndContinue(PULSE_ANIM);
            };
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
