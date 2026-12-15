package com.tidalwave.surfmod.entity;

import com.tidalwave.surfmod.registry.ModItems;
import com.tidalwave.surfmod.physics.OceanSurface;
import com.tidalwave.surfmod.physics.SurfPhysics;
import com.tidalwave.surfmod.physics.WaveSimulationEngine;
import com.tidalwave.surfmod.physics.WaveSpectrumConfig;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.core.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;
import software.bernie.geckolib.core.object.PlayState;
import software.bernie.geckolib.util.GeckoLibUtil;

public class SurfboardEntity extends AbstractSurfboardEntity implements GeoEntity {

    private static final RawAnimation IDLE_ANIM = RawAnimation.begin().thenLoop("animation.surfboard.idle");
    private static final RawAnimation CARVE_ANIM = RawAnimation.begin().thenLoop("animation.surfboard.carve");
    private static final RawAnimation TRICK_360_ANIM = RawAnimation.begin().thenPlay("animation.surfboard.trick_360");
    private static final RawAnimation KICKFLIP_ANIM = RawAnimation.begin().thenPlay("animation.surfboard.kickflip");
    private static final RawAnimation WIPEOUT_ANIM = RawAnimation.begin().thenPlay("animation.surfboard.wipeout");

    private final AnimatableInstanceCache cache = GeckoLibUtil.createInstanceCache(this);

    public SurfboardEntity(EntityType<? extends SurfboardEntity> type, Level level) {
        super(type, level);
    }

    @Override
    protected SurfPhysics.Params physicsParams() {
        return isProShortboard() ? SurfPhysics.Params.pro() : SurfPhysics.Params.classic();
    }

    @Override
    protected void stepSurfPhysics(Player rider) {
        SurfPhysics.Surface surface = SurfPhysics.Surface.NONE;
        double waterTop = OceanSurface.findWaterTopY(this.level(), this.getX(), this.getY(), this.getZ());
        if (!Double.isNaN(waterTop)) {
            int refY = Mth.floor(waterTop - 0.01);
            double shoal = OceanSurface.shoalAt(this.level(), this.getX(), this.getZ(), refY);
            double t = OceanSurface.timeSeconds(this.level(), 0.0f);
            WaveSimulationEngine.WaveSample now = WaveSimulationEngine.sampleWave(this.getX(), this.getZ(), t, shoal);
            WaveSimulationEngine.WaveSample next = WaveSimulationEngine.sampleWave(this.getX(), this.getZ(),
                    t + WaveSpectrumConfig.TICK_SECONDS, shoal);
            surface = new SurfPhysics.Surface(
                    waterTop + now.dispY(), next.dispY() - now.dispY(),
                    now.normalX(), now.normalY(), now.normalZ(),
                    now.orbitalVx() * WaveSpectrumConfig.TICK_SECONDS, now.orbitalVz() * WaveSpectrumConfig.TICK_SECONDS,
                    now.foamFactor(), now.inBarrelZone());
        }
        SurfPhysics.Params params = physicsParams();
        if (rider == null) {
            params.slopePush *= 0.35; // a loose board drifts instead of racing off
        }
        SurfPhysics.Outcome out = runPhysics(surface, params, rider);
        chooseAnimState(rider, out.speed, false);
    }

    @Override
    protected ItemStack createDropStack() {
        return new ItemStack(isProShortboard() ? ModItems.PRO_SHORTBOARD.get() : ModItems.SURFBOARD.get());
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "board_controller", 2, state -> {
            return switch (getAnimState()) {
                case WIPEOUT -> state.setAndContinue(WIPEOUT_ANIM);
                case TRICK_360 -> state.setAndContinue(TRICK_360_ANIM);
                case KICKFLIP -> state.setAndContinue(KICKFLIP_ANIM);
                case CARVE_LEFT, CARVE_RIGHT, BARREL_TUCK -> state.setAndContinue(CARVE_ANIM);
                default -> {
                    state.setAndContinue(IDLE_ANIM);
                    yield PlayState.CONTINUE;
                }
            };
        }));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return this.cache;
    }
}
