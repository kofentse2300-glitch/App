package com.manhuntmod.client.render;

import com.manhuntmod.block.CarvedBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.util.List;

/** Renders sub-voxel carved blocks using greedy-merged 16x16x16 quads textured from the original block! */
public class CarvedBlockEntityRenderer implements BlockEntityRenderer<CarvedBlockEntity> {
    public CarvedBlockEntityRenderer(BlockEntityRendererProvider.Context ctx) {}

    @Override
    public void render(CarvedBlockEntity be, float pt, PoseStack ps, MultiBufferSource buf, int light, int overlay) {
        List<CarvedBlockEntity.RenderQuad> quads = be.getCachedQuads();
        if (quads.isEmpty()) return;

        Level level = be.getLevel();
        BlockPos pos = be.getBlockPos();
        int blockLight = level != null ? LevelRenderer.getLightColor(level, pos) : light;
        BlockState orig = be.getOriginalState();

        renderQuads(ps, buf, orig, level, pos, quads, blockLight, overlay);
    }

    public static void renderQuads(PoseStack ps, MultiBufferSource buf, BlockState orig, Level level, BlockPos pos,
                                   List<CarvedBlockEntity.RenderQuad> quads, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getBlockRenderer().getBlockModel(orig);
        TextureAtlasSprite fallback = model.getParticleIcon();
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));

        PoseStack.Pose pose = ps.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();
        RandomSource rng = RandomSource.create(42);

        for (CarvedBlockEntity.RenderQuad q : quads) {
            Direction dir = q.dir();
            List<BakedQuad> faceQuads = model.getQuads(orig, dir, rng);
            TextureAtlasSprite sprite = faceQuads.isEmpty() ? fallback : faceQuads.get(0).getSprite();

            float r = 1.0F, g = 1.0F, b = 1.0F;
            if (!faceQuads.isEmpty() && faceQuads.get(0).isTinted() && level != null && pos != null) {
                int col = mc.getBlockColors().getColor(orig, level, pos, faceQuads.get(0).getTintIndex());
                r = ((col >> 16) & 0xFF) / 255.0F;
                g = ((col >> 8) & 0xFF) / 255.0F;
                b = (col & 0xFF) / 255.0F;
            }

            float shade = switch (dir) {
                case UP -> 1.0F;
                case DOWN -> 0.55F;
                case NORTH, SOUTH -> 0.82F;
                case WEST, EAST -> 0.68F;
            };
            if (q.interior()) shade *= 0.80F; // AO darkening inside bullet tunnels!
            r *= shade; g *= shade; b *= shade;

            float nx = dir.getStepX(), ny = dir.getStepY(), nz = dir.getStepZ();
            float u0, u1, v0, v1;

            switch (dir) {
                case DOWN, UP -> {
                    u0 = sprite.getU(q.x0() * 16.0F); u1 = sprite.getU(q.x1() * 16.0F);
                    v0 = sprite.getV(q.z0() * 16.0F); v1 = sprite.getV(q.z1() * 16.0F);
                    emit(vc, m, n, light, overlay, r, g, b, nx, ny, nz,
                            q.x0(), q.y0(), q.z0(), u0, v0,
                            q.x0(), q.y0(), q.z1(), u0, v1,
                            q.x1(), q.y0(), q.z1(), u1, v1,
                            q.x1(), q.y0(), q.z0(), u1, v0);
                }
                case NORTH, SOUTH -> {
                    u0 = sprite.getU(q.x0() * 16.0F); u1 = sprite.getU(q.x1() * 16.0F);
                    v0 = sprite.getV((1.0F - q.y1()) * 16.0F); v1 = sprite.getV((1.0F - q.y0()) * 16.0F);
                    emit(vc, m, n, light, overlay, r, g, b, nx, ny, nz,
                            q.x0(), q.y0(), q.z0(), u0, v1,
                            q.x0(), q.y1(), q.z0(), u0, v0,
                            q.x1(), q.y1(), q.z0(), u1, v0,
                            q.x1(), q.y0(), q.z0(), u1, v1);
                }
                case WEST, EAST -> {
                    u0 = sprite.getU(q.z0() * 16.0F); u1 = sprite.getU(q.z1() * 16.0F);
                    v0 = sprite.getV((1.0F - q.y1()) * 16.0F); v1 = sprite.getV((1.0F - q.y0()) * 16.0F);
                    emit(vc, m, n, light, overlay, r, g, b, nx, ny, nz,
                            q.x0(), q.y0(), q.z0(), u0, v1,
                            q.x0(), q.y1(), q.z0(), u0, v0,
                            q.x0(), q.y1(), q.z1(), u1, v0,
                            q.x0(), q.y0(), q.z1(), u1, v1);
                }
            }
        }
    }

    private static void emit(VertexConsumer vc, Matrix4f m, Matrix3f n, int light, int overlay,
                             float r, float g, float b, float nx, float ny, float nz,
                             float x0, float y0, float z0, float u0, float v0,
                             float x1, float y1, float z1, float u1, float v1,
                             float x2, float y2, float z2, float u2, float v2,
                             float x3, float y3, float z3, float u3, float v3) {
        vc.vertex(m, x0, y0, z0).color(r, g, b, 1.0F).uv(u0, v0).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x1, y1, z1).color(r, g, b, 1.0F).uv(u1, v1).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x2, y2, z2).color(r, g, b, 1.0F).uv(u2, v2).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
        vc.vertex(m, x3, y3, z3).color(r, g, b, 1.0F).uv(u3, v3).overlayCoords(overlay).uv2(light).normal(n, nx, ny, nz).endVertex();
    }
}
