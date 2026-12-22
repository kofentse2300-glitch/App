package com.abyssalvoyage.ship;

import com.abyssalvoyage.entity.CustomShipEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.ArrayList;
import java.util.List;

/** Makes ship hulls solid for every entity by extending vanilla movement collision. */
public final class ShipCollision {
    private ShipCollision() {}

    public static Vec3 apply(Entity e, Vec3 movement, Vec3 vanilla) {
        if (e instanceof CustomShipEntity) return vanilla;
        Level level = e.level();
        float step = e.maxUpStep();
        AABB bb = e.getBoundingBox();
        AABB region = bb.expandTowards(movement).inflate(0.5).expandTowards(0, step + 0.5, 0);
        List<CustomShipEntity> ships = level.getEntitiesOfClass(CustomShipEntity.class, region);
        if (ships.isEmpty()) return vanilla;
        List<VoxelShape> shapes = new ArrayList<>();
        for (CustomShipEntity s : ships) {
            if (e.getVehicle() == s) continue;
            s.collectShapes(region, shapes);
        }
        if (shapes.isEmpty()) return vanilla;

        Vec3 res = Entity.collideBoundingBox(e, vanilla, bb, level, shapes);
        boolean horizontalBlocked = res.x != vanilla.x || res.z != vanilla.z;
        boolean grounded = e.onGround() || (movement.y != res.y && movement.y < 0.0);
        if (step > 0.0F && grounded && horizontalBlocked) {
            Vec3 up = Entity.collideBoundingBox(e, new Vec3(vanilla.x, step, vanilla.z), bb, level, shapes);
            Vec3 upOnly = Entity.collideBoundingBox(e, new Vec3(0.0, step, 0.0), bb.expandTowards(vanilla.x, 0.0, vanilla.z), level, shapes);
            if (upOnly.y < step) {
                Vec3 across = Entity.collideBoundingBox(e, new Vec3(vanilla.x, 0.0, vanilla.z), bb.move(upOnly), level, shapes).add(upOnly);
                if (across.horizontalDistanceSqr() > up.horizontalDistanceSqr()) up = across;
            }
            if (up.horizontalDistanceSqr() > res.horizontalDistanceSqr()) {
                return up.add(Entity.collideBoundingBox(e, new Vec3(0.0, -up.y + vanilla.y, 0.0), bb.move(up), level, shapes));
            }
        }
        return res;
    }
}
