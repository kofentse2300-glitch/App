package com.toonphysics.client;

import com.toonphysics.client.gui.SketchpadScreen;
import com.toonphysics.client.gui.ToonStudioScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.EntityHitResult;

public final class ClientScreenOpener {
    private ClientScreenOpener() {}

    public static void openSketchpad(BlockPos pos, Direction face) {
        Minecraft.getInstance().setScreen(new SketchpadScreen(pos, face));
    }

    public static void openStudioForEntity(int entityId) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(entityId);
        if (e instanceof LivingEntity le) {
            mc.setScreen(new ToonStudioScreen(le));
        } else if (mc.player != null) {
            mc.setScreen(new ToonStudioScreen(mc.player));
        }
    }

    public static void openStudioForLookedOrSelf() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.hitResult instanceof EntityHitResult ehr && ehr.getEntity() instanceof LivingEntity le) {
            mc.setScreen(new ToonStudioScreen(le));
            return;
        }
        if (mc.player != null) {
            mc.setScreen(new ToonStudioScreen(mc.player));
        }
    }
}
