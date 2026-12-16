package com.spatialmod.client;

import com.spatialmod.ability.Ability;
import com.spatialmod.client.fx.*;
import com.spatialmod.network.FxPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

public final class ClientFxHandler {
    private ClientFxHandler() {
    }

    public static void handle(FxPacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) return;
        Vec3 pos = new Vec3(p.x, p.y, p.z);
        double dist = mc.player.position().distanceTo(pos);
        float near = (float) Math.max(0, 1 - dist / 48.0);

        if (p.type == FxPacket.SHAKE) {
            ClientState.addShake(p.p1 * near);
            return;
        }
        Ability a = Ability.byId(p.type);
        if (a == null) return;
        if (p.src >= 0) ClientAnims.start(p.src, a);

        switch (a) {
            case CUT -> {
                FxManager.add(new CutFx(pos, new Vec3(p.dx, 0, p.dz), p.p1, p.p2 > 0.5F));
                ClientState.addShake(0.45F * near);
            }
            case RIFT -> {
                Vec3 to = new Vec3(p.dx, p.dy, p.dz);
                Vec3 dir = to.subtract(pos);
                if (dir.lengthSqr() < 1.0E-4) dir = new Vec3(0, 0, 1);
                if (p.src >= 0) {
                    FxManager.add(new RiftFx(pos, dir));
                    FxManager.add(new TrailFx(pos, to));
                    ClientState.addShake(0.5F * near);
                } else {
                    FxManager.add(new RiftFx(to, dir));
                    ClientState.addFlash(0.45F * near);
                }
            }
            case SINGULARITY -> FxManager.add(new SingularityFx(pos, (int) p.p1, p.p2));
            case PRISON -> {
                FxManager.add(new PrisonFx(pos, (int) p.p1, p.p2));
                ClientState.addShake(0.5F * near);
            }
            case SHATTER -> FxManager.add(new ShatterFx(pos, p.p1));
        }
    }
}
