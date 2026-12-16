package com.spatialmod.client.fx;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public final class FxManager {
    private static final List<Fx> LIST = new ArrayList<>();

    private FxManager() {
    }

    public static void add(Fx fx) {
        LIST.add(fx);
    }

    public static void tick() {
        Iterator<Fx> it = LIST.iterator();
        while (it.hasNext()) {
            Fx fx = it.next();
            fx.tick();
            fx.age++;
            if (fx.age > fx.life) it.remove();
        }
    }

    public static void render(VertexConsumer vc, Matrix4f m, Vec3 cam, float pt) {
        for (Fx fx : LIST) {
            fx.render(vc, m, cam, pt);
        }
    }

    public static void clear() {
        LIST.clear();
    }
}
