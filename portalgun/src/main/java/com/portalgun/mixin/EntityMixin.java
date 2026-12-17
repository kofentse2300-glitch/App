package com.portalgun.mixin;

import com.portalgun.core.PortalPhysics;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Prevents suffocation damage while passing through the carved doorway of a linked portal. */
@Mixin(Entity.class)
public abstract class EntityMixin {
    @Inject(method = "isInWall", at = @At("HEAD"), cancellable = true)
    private void portalgun$suppressDoorwaySuffocation(CallbackInfoReturnable<Boolean> cir) {
        Entity self = (Entity) (Object) this;
        if (PortalPhysics.isInsidePortalDoorway(self)) {
            cir.setReturnValue(false);
        }
    }
}
