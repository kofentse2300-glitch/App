package com.toonphysics.client.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import com.toonphysics.ToonPhysicsMod;
import com.toonphysics.client.ClientCartoonRenderer;
import com.toonphysics.client.DoodleTextureCache;
import com.toonphysics.core.CartoonMath;
import com.toonphysics.core.DoodleKind;
import com.toonphysics.core.ShapeRecognizer;
import com.toonphysics.entity.PaintedPortalEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;

/**
 * Renders Painted Tunnels and Painted Doors as crisp ink-outlined arches with a
 * parallax-shifting 3D interior depth diorama (NO portal swirl or nausea effect).
 */
public class PaintedPortalRenderer extends EntityRenderer<PaintedPortalEntity> {
    private static final ResourceLocation TUNNEL_TEX =
            new ResourceLocation(ToonPhysicsMod.MOD_ID, "textures/entity/tunnel_frame.png");
    private static final ResourceLocation DOOR_TEX =
            new ResourceLocation(ToonPhysicsMod.MOD_ID, "textures/entity/door_frame.png");

    public PaintedPortalRenderer(EntityRendererProvider.Context ctx) {
        super(ctx);
    }

    @Override
    public void render(PaintedPortalEntity entity, float yaw, float partialTicks, PoseStack ps,
                       MultiBufferSource buffer, int packedLight) {
        boolean isDoor = entity.getDoodleKind() == DoodleKind.DOOR;
        float w = entity.getPortalWidth();
        float h = entity.getPortalHeight();
        float hw = w * 0.5F;
        float t = entity.tickCount + partialTicks;

        // Snappy elastic pop-in when freshly painted
        float pop = t < 10.0F ? CartoonMath.ease(t / 10.0F, CartoonMath.Easing.OVERSHOOT) : 1.0F;

        // Compute subtle camera parallax offset relative to the portal plane
        Vec3 cam = Minecraft.getInstance().gameRenderer.getMainCamera().getPosition();
        Vec3 rel = cam.subtract(entity.position().add(0, h * 0.5, 0));
        double rad = Math.toRadians(entity.getFacing().toYRot());
        double localX = rel.x * Math.cos(rad) + rel.z * Math.sin(rad);
        double localY = rel.y;
        float px = CartoonMath.clamp((float) (localX * 0.06), -0.22F, 0.22F);
        float py = CartoonMath.clamp((float) (localY * 0.05), -0.18F, 0.18F);

        ps.pushPose();
        ps.translate(0.0, 0.02, 0.0);
        ps.mulPose(Axis.YP.rotationDegrees(-entity.getFacing().toYRot()));
        ps.scale(pop, pop, 1.0F);

        // 1. Primary painted frame / parallax tunnel layers
        ResourceLocation frameTex = isDoor ? DOOR_TEX : TUNNEL_TEX;
        VertexConsumer vc = buffer.getBuffer(RenderType.entityCutoutNoCull(frameTex));
        ClientCartoonRenderer.quad(ps, vc, -hw, 0.0F, 0.0F, hw, h, 0.0F, 1, 1, 1, 1, LightTexture.FULL_BRIGHT);

        // 2. Layered receding depth planes inside the opening to sell a deep walkable interior
        if (!isDoor && entity.hasLinkedExit()) {
            VertexConsumer dvc = buffer.getBuffer(RenderType.entityTranslucent(RenderHelper3D.WHITE));
            for (int i = 1; i <= 3; i++) {
                float shrink = 1.0F - i * 0.22F;
                float ox = -px * i;
                float oy = -py * i;
                float zOff = 0.008F * i;
                float r = entity.leadsToPocket() ? (0.14F + i * 0.12F) : 0.08F;
                float g = entity.leadsToPocket() ? (0.28F + i * 0.14F) : (0.14F + i * 0.08F);
                float b = entity.leadsToPocket() ? (0.58F + i * 0.12F) : (0.32F + i * 0.12F);
                float a = 0.26F + i * 0.08F;
                float rw = hw * 0.56F * shrink;
                float rh = h * 0.52F * shrink;
                float cy = h * 0.44F + oy;
                ClientCartoonRenderer.quad(ps, dvc, ox - rw, cy - rh * 0.85F, zOff,
                        ox + rw, cy + rh * 0.75F, zOff, r, g, b, a, LightTexture.FULL_BRIGHT);
            }
        }

        // 3. Optional subtle user custom 16x16 sketch overlay inside the doorway
        byte[] custom = entity.getPixels();
        if (custom != null && !ShapeRecognizer.isEmpty(custom)) {
            ResourceLocation customLoc = DoodleTextureCache.getOrUpload(custom);
            VertexConsumer cvc = buffer.getBuffer(RenderType.entityTranslucent(customLoc));
            float cw = hw * 0.78F;
            float ch = h * 0.82F;
            ClientCartoonRenderer.quad(ps, cvc, -cw, h * 0.06F, 0.028F, cw, h * 0.06F + ch, 0.028F,
                    1.0F, 1.0F, 1.0F, 0.42F, LightTexture.FULL_BRIGHT);
        }

        // 4. Subtle sculpted 3D ink rim & golden top badge (red tint when Coyote Trap active)
        VertexConsumer solid = buffer.getBuffer(RenderType.entityCutoutNoCull(RenderHelper3D.WHITE));
        int rimCol = entity.isCoyoteTrap() ? 0xFFE03131 : 0xFF18161C;
        RenderHelper3D.coloredBox(ps, solid, -hw - 0.06F, 0.0F, -0.02F, -hw + 0.03F, h, 0.04F, rimCol, LightTexture.FULL_BRIGHT);
        RenderHelper3D.coloredBox(ps, solid, hw - 0.03F, 0.0F, -0.02F, hw + 0.06F, h, 0.04F, rimCol, LightTexture.FULL_BRIGHT);
        RenderHelper3D.coloredBox(ps, solid, -hw - 0.06F, h - 0.04F, -0.02F, hw + 0.06F, h + 0.06F, 0.04F, rimCol, LightTexture.FULL_BRIGHT);

        ps.popPose();
        super.render(entity, yaw, partialTicks, ps, buffer, packedLight);
    }

    @Override
    public ResourceLocation getTextureLocation(PaintedPortalEntity entity) {
        return entity.getDoodleKind() == DoodleKind.DOOR ? DOOR_TEX : TUNNEL_TEX;
    }
}
