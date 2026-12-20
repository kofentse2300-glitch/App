package com.jujutsukaisen.client.domain;

import com.jujutsukaisen.client.render.JujutsuRenderTypes;
import com.jujutsukaisen.domain.DomainMath;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.event.ViewportEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import org.joml.Matrix4f;

/**
 * Transforms the sky, fog, horizon rings, floor aura, and clash fracture wall inside active Domains:
 * - Infinite Void: deep cosmic indigo-black sky, luminous white/indigo event horizon rings, infinity light streaks.
 * - Malevolent Shrine: blood-red misty atmosphere, dark reflective crimson floor aura, sweeping ember rings.
 * - Domain Clash: vertical jagged competing cyan/crimson spatial fracture wall between colliding Domains.
 */
public final class DomainAtmosphereRenderer {

    @SubscribeEvent
    public static void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            return;
        }
        ClientDomainState.tick(mc.gameRenderer.getMainCamera().getPosition());
    }

    @SubscribeEvent
    public static void onFogColor(ViewportEvent.ComputeFogColor event) {
        float blend = ClientDomainState.getInteriorBlend();
        DomainMath.DomainType type = ClientDomainState.getActiveInteriorType();
        if (blend <= 0.01F || type == DomainMath.DomainType.NONE) {
            return;
        }
        float tr, tg, tb;
        if (type == DomainMath.DomainType.INFINITE_VOID) {
            tr = 0.025F; tg = 0.032F; tb = 0.12F;
        } else {
            tr = 0.30F; tg = 0.025F; tb = 0.045F;
        }
        event.setRed(Mth.lerp(blend, event.getRed(), tr));
        event.setGreen(Mth.lerp(blend, event.getGreen(), tg));
        event.setBlue(Mth.lerp(blend, event.getBlue(), tb));
    }

    @SubscribeEvent
    public static void onRenderFog(ViewportEvent.RenderFog event) {
        float blend = ClientDomainState.getInteriorBlend();
        DomainMath.DomainType type = ClientDomainState.getActiveInteriorType();
        if (blend <= 0.01F || type == DomainMath.DomainType.NONE) {
            return;
        }
        float targetFar = type == DomainMath.DomainType.INFINITE_VOID ? 68.0F : 48.0F;
        event.setNearPlaneDistance(Mth.lerp(blend, event.getNearPlaneDistance(), 4.0F));
        event.setFarPlaneDistance(Mth.lerp(blend, event.getFarPlaneDistance(), targetFar));
        event.setCanceled(true);
    }

    @SubscribeEvent
    public static void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) {
            return;
        }
        if (ClientDomainState.getAll().isEmpty()) {
            return;
        }
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return;
        }
        float pt = event.getPartialTick();
        float time = mc.level.getGameTime() + pt;
        Vec3 camPos = mc.gameRenderer.getMainCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();

        poseStack.pushPose();
        poseStack.translate(-camPos.x, -camPos.y, -camPos.z);
        Matrix4f pose = poseStack.last().pose();

        VertexConsumer addBuf = buffers.getBuffer(JujutsuRenderTypes.spatialGeometryAdditive());
        VertexConsumer coreBuf = buffers.getBuffer(JujutsuRenderTypes.spatialGeometryCore());

        for (ClientDomainState.ClientDomain d : ClientDomainState.getAll()) {
            float expand = (float) DomainMath.expansionProgress(d.elapsedTicks, DomainMath.DEFAULT_EXPAND_TICKS);
            float r = d.radius * Math.max(0.25F, expand);

            if (d.type == DomainMath.DomainType.INFINITE_VOID) {
                renderInfiniteVoidInterior(addBuf, coreBuf, pose, d.center, r, time, expand);
            } else if (d.type == DomainMath.DomainType.MALEVOLENT_SHRINE) {
                renderMalevolentShrineInterior(addBuf, coreBuf, pose, d.center, r, time, expand);
            }

            if (d.clashing && d.clashPartnerId > d.ownerId) {
                ClientDomainState.ClientDomain partner = ClientDomainState.getByOwnerId(d.clashPartnerId);
                if (partner != null) {
                    renderClashWall(addBuf, coreBuf, pose, d, partner, time);
                }
            }
        }

        poseStack.popPose();
        buffers.endBatch(JujutsuRenderTypes.spatialGeometryCore());
        buffers.endBatch(JujutsuRenderTypes.spatialGeometryAdditive());
    }

    private static void renderInfiniteVoidInterior(VertexConsumer addBuf, VertexConsumer coreBuf,
                                                   Matrix4f pose, Vec3 center, float radius,
                                                   float time, float alpha) {
        // Cosmic dark sky dome backdrop (inverted inner bands)
        renderDomeBand(coreBuf, pose, center, radius * 0.96F, -2.0F, 18.0F, 28, 0xCC040516, alpha);

        // Glowing white & indigo rotating event horizon rings
        renderTiltedRing(addBuf, pose, center.add(0, 12.0, 0), radius * 0.58F, 0.75F, 48, 0.14F, time * 0.025F, 0xFFFFFFFF, alpha * 0.85F);
        renderTiltedRing(addBuf, pose, center.add(0, 12.2, 0), radius * 0.64F, 1.35F, 48, -0.18F, -time * 0.018F, 0xFF5C4BFF, alpha * 0.65F);
        renderTiltedRing(addBuf, pose, center.add(0, 0.12, 0), radius * 0.85F, 0.55F, 52, 0.0F, time * 0.01F, 0xFF66E2FF, alpha * 0.55F);

        // Radiating geometric infinity light streaks around the horizon
        int streaks = 24;
        for (int i = 0; i < streaks; i++) {
            float angle = (Mth.TWO_PI * i) / streaks + time * 0.008F;
            float y = 2.0F + ((i * 19) % 10) * 1.4F + Mth.sin(time * 0.06F + i) * 0.8F;
            float innerR = radius * 0.42F;
            float outerR = radius * 0.90F;
            float c = Mth.cos(angle), s = Mth.sin(angle);
            float ox = -s * 0.12F, oz = c * 0.12F;

            Vec3 v0 = center.add(c * innerR - ox, y, s * innerR - oz);
            Vec3 v1 = center.add(c * innerR + ox, y, s * innerR + oz);
            Vec3 v2 = center.add(c * outerR + ox * 1.6F, y + 0.5F, s * outerR + oz * 1.6F);
            Vec3 v3 = center.add(c * outerR - ox * 1.6F, y + 0.5F, s * outerR - oz * 1.6F);
            emitQuad(addBuf, pose, v0, v1, v2, v3, (i % 3 == 0) ? 0xFFFFFFFF : 0xFF58D5FF, alpha * 0.42F);
        }
    }

    private static void renderMalevolentShrineInterior(VertexConsumer addBuf, VertexConsumer coreBuf,
                                                       Matrix4f pose, Vec3 center, float radius,
                                                       float time, float alpha) {
        // Blood-red misty horizon dome band
        renderDomeBand(coreBuf, pose, center, radius * 0.96F, -1.5F, 18.0F, 28, 0xB82A040A, alpha);

        // Dark reflective crimson floor aura rings
        renderFlatDiscRing(coreBuf, pose, center.add(0, 0.04, 0), 0.5F, radius * 0.94F, 48, 0x881A0206, alpha);
        renderTiltedRing(addBuf, pose, center.add(0, 0.08, 0), radius * 0.35F + Mth.sin(time * 0.08F) * 0.4F, 0.48F, 44, 0.0F, 0.0F, 0xFFFF1A2F, alpha * 0.72F);
        renderTiltedRing(addBuf, pose, center.add(0, 0.08, 0), radius * 0.72F, 0.65F, 48, 0.0F, 0.0F, 0xFFFF2436, alpha * 0.55F);
        renderTiltedRing(addBuf, pose, center.add(0, 14.0, 0), radius * 0.62F, 0.95F, 48, 0.06F, -time * 0.02F, 0xFFFF1428, alpha * 0.48F);

        // Swirling crimson slash-wake ribbons orbiting the arena perimeter
        int streaks = 16;
        for (int i = 0; i < streaks; i++) {
            float a0 = (Mth.TWO_PI * i) / streaks + time * 0.035F;
            float a1 = a0 + 0.24F;
            float rr = radius * (0.68F + 0.14F * Mth.sin(i * 1.7F));
            float y = 1.5F + (i % 6) * 2.1F;
            Vec3 p0 = center.add(Mth.cos(a0) * rr, y, Mth.sin(a0) * rr);
            Vec3 p1 = center.add(Mth.cos(a1) * rr, y + 0.45F, Mth.sin(a1) * rr);
            Vec3 p2 = p1.add(0, 0.26F, 0);
            Vec3 p3 = p0.add(0, 0.26F, 0);
            emitQuad(addBuf, pose, p0, p1, p2, p3, 0xFFFF2436, alpha * 0.58F);
        }
    }

    private static void renderClashWall(VertexConsumer addBuf, VertexConsumer coreBuf,
                                        Matrix4f pose, ClientDomainState.ClientDomain a,
                                        ClientDomainState.ClientDomain b, float time) {
        Vec3 ab = b.center.subtract(a.center);
        Vec3 dir = ab.lengthSqr() > 1.0E-4 ? ab.normalize() : new Vec3(1, 0, 0);
        Vec3 mid = a.center.lerp(b.center, 0.5 + a.clashBalance * 0.30);
        Vec3 perp = new Vec3(-dir.z, 0, dir.x).normalize();

        float halfW = 10.0F;
        float height = 14.0F;
        float jitter = Mth.sin(time * 0.65F) * 0.35F;

        Vec3 bl = mid.subtract(perp.scale(halfW)).add(dir.scale(jitter));
        Vec3 br = mid.add(perp.scale(halfW)).subtract(dir.scale(jitter));
        Vec3 tr = br.add(0, height, 0);
        Vec3 tl = bl.add(0, height, 0);
        emitQuad(coreBuf, pose, bl, br, tr, tl, 0x55FFFFFF, 0.85F);
        emitQuad(addBuf, pose, bl, mid.add(0, 0, 0), mid.add(0, height, 0), tl, a.type.getPrimaryColor(), 0.55F);
        emitQuad(addBuf, pose, mid, br, tr, mid.add(0, height, 0), b.type.getPrimaryColor(), 0.55F);
    }

    private static void renderDomeBand(VertexConsumer buf, Matrix4f pose, Vec3 center,
                                       float radius, float yMin, float yMax, int segments,
                                       int color, float alpha) {
        for (int i = 0; i < segments; i++) {
            float a0 = (Mth.TWO_PI * i) / segments;
            float a1 = (Mth.TWO_PI * (i + 1)) / segments;
            Vec3 v0 = center.add(Mth.cos(a0) * radius, yMin, Mth.sin(a0) * radius);
            Vec3 v1 = center.add(Mth.cos(a1) * radius, yMin, Mth.sin(a1) * radius);
            Vec3 v2 = center.add(Mth.cos(a1) * radius, yMax, Mth.sin(a1) * radius);
            Vec3 v3 = center.add(Mth.cos(a0) * radius, yMax, Mth.sin(a0) * radius);
            emitQuad(buf, pose, v0, v1, v2, v3, color, alpha);
        }
    }

    private static void renderTiltedRing(VertexConsumer buf, Matrix4f pose, Vec3 center,
                                         float radius, float thickness, int segments,
                                         float tiltX, float spinY, int color, float alpha) {
        float innerR = Math.max(0.1F, radius - thickness * 0.5F);
        float outerR = radius + thickness * 0.5F;
        float ct = Mth.cos(tiltX), st = Mth.sin(tiltX);
        for (int i = 0; i < segments; i++) {
            float a0 = (Mth.TWO_PI * i) / segments + spinY;
            float a1 = (Mth.TWO_PI * (i + 1)) / segments + spinY;
            Vec3 pIn0 = ringPt(center, innerR, a0, ct, st);
            Vec3 pOut0 = ringPt(center, outerR, a0, ct, st);
            Vec3 pOut1 = ringPt(center, outerR, a1, ct, st);
            Vec3 pIn1 = ringPt(center, innerR, a1, ct, st);
            emitQuad(buf, pose, pIn0, pOut0, pOut1, pIn1, color, alpha);
        }
    }

    private static void renderFlatDiscRing(VertexConsumer buf, Matrix4f pose, Vec3 center,
                                           float innerR, float outerR, int segments,
                                           int color, float alpha) {
        for (int i = 0; i < segments; i++) {
            float a0 = (Mth.TWO_PI * i) / segments;
            float a1 = (Mth.TWO_PI * (i + 1)) / segments;
            Vec3 v0 = center.add(Mth.cos(a0) * innerR, 0, Mth.sin(a0) * innerR);
            Vec3 v1 = center.add(Mth.cos(a0) * outerR, 0, Mth.sin(a0) * outerR);
            Vec3 v2 = center.add(Mth.cos(a1) * outerR, 0, Mth.sin(a1) * outerR);
            Vec3 v3 = center.add(Mth.cos(a1) * innerR, 0, Mth.sin(a1) * innerR);
            emitQuad(buf, pose, v0, v1, v2, v3, color, alpha);
        }
    }

    private static Vec3 ringPt(Vec3 center, float r, float angle, float cosTilt, float sinTilt) {
        float x = Mth.cos(angle) * r;
        float z = Mth.sin(angle) * r;
        return center.add(x, z * sinTilt, z * cosTilt);
    }

    private static void emitQuad(VertexConsumer buf, Matrix4f pose,
                                 Vec3 v0, Vec3 v1, Vec3 v2, Vec3 v3, int argb, float alphaMult) {
        float a = (((argb >> 24) & 0xFF) / 255.0F) * Mth.clamp(alphaMult, 0.0F, 1.0F);
        float r = ((argb >> 16) & 0xFF) / 255.0F;
        float g = ((argb >> 8) & 0xFF) / 255.0F;
        float b = (argb & 0xFF) / 255.0F;

        buf.vertex(pose, (float) v0.x, (float) v0.y, (float) v0.z).color(r, g, b, a).endVertex();
        buf.vertex(pose, (float) v1.x, (float) v1.y, (float) v1.z).color(r, g, b, a).endVertex();
        buf.vertex(pose, (float) v2.x, (float) v2.y, (float) v2.z).color(r, g, b, a).endVertex();
        buf.vertex(pose, (float) v3.x, (float) v3.y, (float) v3.z).color(r, g, b, a).endVertex();
    }

    private DomainAtmosphereRenderer() {}
}
