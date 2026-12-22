package com.abyssalvoyage.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import software.bernie.geckolib.core.animatable.GeoAnimatable;
import software.bernie.geckolib.core.animation.AnimatableManager;
import software.bernie.geckolib.core.animation.AnimationController;
import software.bernie.geckolib.core.animation.RawAnimation;

/** Peaceful giant manta that glides through the deep. A gentle, harmless sight (and a capture target). */
public class AbyssalMantaEntity extends AbyssalSwimmer {
    private static final RawAnimation ANIM_GLIDE = RawAnimation.begin().thenLoop("animation.abyssal_manta.glide");

    public AbyssalMantaEntity(EntityType<? extends AbyssalMantaEntity> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return Mob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 50.0)
                .add(Attributes.MOVEMENT_SPEED, 0.30);
    }

    @Override public float getMaxSedation() { return 70.0f; }
    @Override public String getSpeciesDisplayName() { return "Abyssal Manta"; }
    @Override public String getSpeciesId() { return "abyssal_manta"; }

    @Override
    protected void behave() {
        roam(0.13 * speedScale);
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<GeoAnimatable>(this, "main", 6, state -> state.setAndContinue(ANIM_GLIDE)));
    }
}
