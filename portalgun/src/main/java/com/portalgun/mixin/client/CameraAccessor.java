package com.portalgun.mixin.client;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Camera.class)
public interface CameraAccessor {
    @Accessor("initialized") void portalgun$setInitialized(boolean initialized);
    @Accessor("level") void portalgun$setLevel(BlockGetter level);
    @Accessor("entity") void portalgun$setEntity(Entity entity);
    @Accessor("position") void portalgun$setPosition(Vec3 position);
    @Accessor("rotation") Quaternionf portalgun$getRotation();
    @Accessor("forwards") Vector3f portalgun$getForwards();
    @Accessor("up") Vector3f portalgun$getUp();
    @Accessor("left") Vector3f portalgun$getLeft();
    @Accessor("xRot") void portalgun$setXRot(float xRot);
    @Accessor("yRot") void portalgun$setYRot(float yRot);
    @Accessor("detached") void portalgun$setDetached(boolean detached);
}
