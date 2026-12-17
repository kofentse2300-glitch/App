package com.toonphysics.mixin;

import com.toonphysics.core.PaintedPortalPhysics;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin {
    @Inject(
        method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
        at = @At("HEAD"),
        cancellable = true
    )
    private void toonphysics$carvePaintedDoorway(BlockGetter level, BlockPos pos, CollisionContext context,
                                                 CallbackInfoReturnable<VoxelShape> cir) {
        if (level instanceof Level realLevel
                && PaintedPortalPhysics.hasPortals(realLevel)
                && context instanceof EntityCollisionContext ecc
                && PaintedPortalPhysics.shouldCarveBlock(realLevel, ecc.getEntity(), pos)) {
            cir.setReturnValue(Shapes.empty());
        }
    }
}
