package com.portalgun.mixin;

import com.portalgun.core.PortalManager;
import com.portalgun.core.PortalPhysics;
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

/**
 * Dynamically carves out the solid collision of a linked portal's backing blocks
 * for any entity currently stepping into that doorway, making portals feel like
 * walking smoothly through an open door with zero wall bump or stutter.
 */
@Mixin(BlockBehaviour.BlockStateBase.class)
public abstract class BlockStateBaseMixin {
    @Inject(
        method = "getCollisionShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;",
        at = @At("HEAD"),
        cancellable = true
    )
    private void portalgun$carvePortalDoorway(BlockGetter level, BlockPos pos, CollisionContext context,
                                              CallbackInfoReturnable<VoxelShape> cir) {
        if (level instanceof Level realLevel
            && PortalManager.hasAnyPortals(realLevel)
            && context instanceof EntityCollisionContext ecc
            && PortalPhysics.shouldIgnoreBlockCollision(realLevel, ecc.getEntity(), pos)) {
            cir.setReturnValue(Shapes.empty());
        }
    }
}
