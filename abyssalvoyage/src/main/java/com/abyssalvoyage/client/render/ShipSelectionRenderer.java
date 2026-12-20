package com.abyssalvoyage.client.render;

import com.abyssalvoyage.client.ClientWrenchSelection;
import com.abyssalvoyage.item.ShipwrightWrenchItem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;

public final class ShipSelectionRenderer {
    private ShipSelectionRenderer() {}

    public static void render(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        if (!(mc.player.getMainHandItem().getItem() instanceof ShipwrightWrenchItem
                || mc.player.getOffhandItem().getItem() instanceof ShipwrightWrenchItem)) {
            return;
        }
        BlockPos a = ClientWrenchSelection.getCornerA();
        if (a == null) return;
        BlockPos b = ClientWrenchSelection.getCornerB() != null ? ClientWrenchSelection.getCornerB() : a;
        AABB box = new AABB(
                Math.min(a.getX(), b.getX()), Math.min(a.getY(), b.getY()), Math.min(a.getZ(), b.getZ()),
                Math.max(a.getX(), b.getX()) + 1, Math.max(a.getY(), b.getY()) + 1, Math.max(a.getZ(), b.getZ()) + 1
        );

        Vec3 cam = event.getCamera().getPosition();
        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        ps.translate(-cam.x, -cam.y, -cam.z);
        var buf = mc.renderBuffers().bufferSource().getBuffer(RenderType.lines());
        LevelRenderer.renderLineBox(ps, buf, box, 0.22f, 0.85f, 1.0f, 0.95f);
        mc.renderBuffers().bufferSource().endBatch(RenderType.lines());
        ps.popPose();
    }
}
