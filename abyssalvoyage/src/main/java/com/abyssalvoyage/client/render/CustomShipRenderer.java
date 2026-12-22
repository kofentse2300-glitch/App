package com.abyssalvoyage.client.render;

import com.abyssalvoyage.core.ShipBlueprint;
import com.abyssalvoyage.entity.CustomShipEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import org.joml.Quaternionf;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;

/**
 * Ships are drawn from the level render stage (not the entity dispatcher) so the baked mesh can be
 * drawn with the chunk shader. The registered entity renderer itself draws nothing.
 */
public class CustomShipRenderer extends EntityRenderer<CustomShipEntity> {
    private static final Map<Integer, ShipMesh> MESHES = new HashMap<>();

    public CustomShipRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
        this.shadowRadius = 0;
    }

    @Override
    public void render(CustomShipEntity entity, float yaw, float partial, PoseStack ps, MultiBufferSource buffer, int light) {
        // intentionally empty; see renderStage()
    }

    @Override
    public boolean shouldRender(CustomShipEntity e, net.minecraft.client.renderer.culling.Frustum f, double x, double y, double z) {
        return false;
    }

    @Override
    public ResourceLocation getTextureLocation(CustomShipEntity entity) {
        return InventoryMenu.BLOCK_ATLAS;
    }

    public static void clear() {
        for (ShipMesh m : MESHES.values()) m.close();
        MESHES.clear();
    }

    public static void renderStage(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_ENTITIES) return;
        Minecraft mc = Minecraft.getInstance();
        ClientLevel level = mc.level;
        if (level == null) return;

        // drop meshes of ships that no longer exist
        Iterator<Map.Entry<Integer, ShipMesh>> it = MESHES.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<Integer, ShipMesh> e = it.next();
            if (!(level.getEntity(e.getKey()) instanceof CustomShipEntity)) {
                e.getValue().close();
                it.remove();
            }
        }

        Vec3 cam = event.getCamera().getPosition();
        float partial = event.getPartialTick();
        for (Entity e : level.entitiesForRendering()) {
            if (!(e instanceof CustomShipEntity ship) || ship.getBody() == null) continue;
            if (ship.distanceToSqr(cam) > 320.0 * 320.0) continue;
            if (event.getFrustum() != null && !event.getFrustum().isVisible(ship.getBoundingBox().inflate(1.0))) continue;
            drawShip(event, mc, level, ship, cam, partial);
        }
    }

    private static void drawShip(RenderLevelStageEvent event, Minecraft mc, ClientLevel level, CustomShipEntity ship,
                                 Vec3 cam, float partial) {
        ShipBlueprint bp = ship.getBlueprint();
        ShipMesh mesh = MESHES.computeIfAbsent(ship.getId(), k -> new ShipMesh());
        if (ship.clientMeshDirty) {
            mesh.build(bp, level, mc.getBlockRenderer(), ship.blockPosition());
            ship.clientMeshDirty = false;
        }
        double ix = Mth.lerp(partial, ship.xo, ship.getX());
        double iy = Mth.lerp(partial, ship.yo, ship.getY());
        double iz = Mth.lerp(partial, ship.zo, ship.getZ());
        double[] q = ship.renderQuat(partial);
        var g = ship.getBody().g;

        PoseStack ps = event.getPoseStack();
        ps.pushPose();
        ps.translate(ix - cam.x, iy - cam.y, iz - cam.z);
        ps.mulPose(new Quaternionf((float) q[0], (float) q[1], (float) q[2], (float) q[3]));
        ps.translate(-g.cx, -g.cy, -g.cz);
        if (mesh.isReady()) {
            mesh.draw(ps.last().pose());
        } else {
            // slow but safe fallback
            BlockPos at = ship.blockPosition();
            int light = LevelRenderer.getLightColor(level, at.above());
            var buffers = mc.renderBuffers().bufferSource();
            for (int i = 0; i < bp.cells().length; i++) {
                BlockState st = bp.stateAt(i);
                if (st == null) continue;
                BlockPos cp = bp.cellPos(i);
                ps.pushPose();
                ps.translate(cp.getX(), cp.getY(), cp.getZ());
                mc.getBlockRenderer().renderSingleBlock(st, ps, buffers, light, OverlayTexture.NO_OVERLAY);
                ps.popPose();
            }
            buffers.endBatch();
        }
        ps.popPose();
    }
}
