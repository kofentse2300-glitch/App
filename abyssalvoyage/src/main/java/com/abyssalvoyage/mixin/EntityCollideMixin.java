package com.abyssalvoyage.mixin;

import com.abyssalvoyage.ship.ShipCollision;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Entity.class)
public abstract class EntityCollideMixin {
    @Inject(method = "collide", at = @At("RETURN"), cancellable = true)
    private void abyssalvoyage$shipCollide(Vec3 movement, CallbackInfoReturnable<Vec3> cir) {
        Vec3 vanilla = cir.getReturnValue();
        Vec3 res = ShipCollision.apply((Entity) (Object) this, movement, vanilla);
        if (res != vanilla) cir.setReturnValue(res);
    }
}
