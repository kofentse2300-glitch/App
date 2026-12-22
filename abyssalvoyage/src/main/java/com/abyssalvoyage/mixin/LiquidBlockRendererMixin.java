package com.abyssalvoyage.mixin;

import com.abyssalvoyage.client.shader.OceanVisualState;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.block.LiquidBlockRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.BlockAndTintGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** When the animated ocean surface is active the flat vanilla water faces are not drawn. */
@Mixin(LiquidBlockRenderer.class)
public abstract class LiquidBlockRendererMixin {
    @Inject(method = "tesselate", at = @At("HEAD"), cancellable = true)
    private void abyssalvoyage$hideWater(BlockAndTintGetter level, BlockPos pos, VertexConsumer consumer,
                                         BlockState state, FluidState fluid, CallbackInfo ci) {
        if (OceanVisualState.hideVanillaWater() && fluid.is(FluidTags.WATER)) ci.cancel();
    }
}
