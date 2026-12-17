package com.rigstudio.mixin.client;

import net.minecraft.client.model.QuadrupedModel;
import net.minecraft.client.model.geom.ModelPart;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(QuadrupedModel.class)
public interface QuadrupedModelAccessor {
    @Accessor("head")
    ModelPart rigstudio$getHead();

    @Accessor("body")
    ModelPart rigstudio$getBody();

    @Accessor("rightHindLeg")
    ModelPart rigstudio$getRightHindLeg();

    @Accessor("leftHindLeg")
    ModelPart rigstudio$getLeftHindLeg();

    @Accessor("rightFrontLeg")
    ModelPart rigstudio$getRightFrontLeg();

    @Accessor("leftFrontLeg")
    ModelPart rigstudio$getLeftFrontLeg();
}
