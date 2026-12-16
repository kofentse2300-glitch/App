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

/** High-FPS BER with cached block sprites & tints so phones in Zalith/Pojav render carved blocks smoothly. */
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

        if (be.clientSprites == null || be.clientTints == null) {
            TextureAtlasSprite[] sprites = new TextureAtlasSprite[6];
            float[] tints = new float[18];
            Minecraft mc = Minecraft.getInstance();
            BakedModel model = mc.getBlockRenderer().getBlockModel(orig);
            TextureAtlasSprite fallback = model.getParticleIcon();
            RandomSource rng = RandomSource.create(42);
            for (Direction dir : Direction.values()) {
                int idx = dir.get3DDataValue();
                List<BakedQuad> faceQuads = model.getQuads(orig, dir, rng);
                sprites[idx] = faceQuads.isEmpty() ? fallback : faceQuads.get(0).getSprite();
                float r = 1.0F, g = 1.0F, b = 1.0F;
                if (!faceQuads.isEmpty() && faceQuads.get(0).isTinted() && level != null) {
                    int col = mc.getBlockColors().getColor(orig, level, pos, faceQuads.get(0).getTintIndex());
                    r = ((col >> 16) & 0xFF) / 255.0F;
                    g = ((col >> 8) & 0xFF) / 255.0F;
                    b = (col & 0xFF) / 255.0F;
                }
                tints[idx * 3] = r;
                tints[idx * 3 + 1] = g;
                tints[idx * 3 + 2] = b;
            }
            be.clientSprites = sprites;
            be.clientTints = tints;
        }

        TextureAtlasSprite[] sprites = (TextureAtlasSprite[]) be.clientSprites;
        renderQuadsFast(ps, buf, quads, sprites, be.clientTints, blockLight, overlay);
    }

    public static void renderQuadsFast(PoseStack ps, MultiBufferSource buf, List<CarvedBlockEntity.RenderQuad> quads,
                                       TextureAtlasSprite[] sprites, float[] tints, int light, int overlay) {
        VertexConsumer vc = buf.getBuffer(RenderType.entityCutoutNoCull(InventoryMenu.BLOCK_ATLAS));
        PoseStack.Pose pose = ps.last();
        Matrix4f m = pose.pose();
        Matrix3f n = pose.normal();

        for (int i = 0, sz = quads.size(); i < sz; i++) {
            CarvedBlockEntity.RenderQuad q = quads.get(i);
            Direction dir = q.dir();
            int idx = dir.get3DDataValue();
            TextureAtlasSprite sprite = sprites[idx];

            float shade = switch (dir) {
                case UP -> 1.0F;
                case DOWN -> 0.55F;
                case NORTH, SOUTH -> 0.82F;
                case WEST, EAST -> 0.68F;
            };
            if (q.interior()) shade *= 0.80F;

            float r = tints[idx * 3] * shade;
            float g = tints[idx * 3 + 1] * shade;
            float b = tints[idx * 3 + 2] * shade;
            float nx = dir.getStepX(), ny = dir.getStepY(), nz = dir.getStepZ();

            switch (dir) {
                case DOWN, UP -> {
                    float u0 = sprite.getU(q.x0() * 16.0F), u1 = sprite.getU(q.x1() * 16.0F);
                    float v0 = sprite.getV(q.z0() * 16.0F), v1 = sprite.getV(q.z1() * 16.0F);
                    emit(vc, m, n, light, overlay, r, g, b, nx, ny, nz,
                            q.x0(), q.y0(), q.z0(), u0, v0,
                            q.x0(), q.y0(), q.z1(), u0, v1,
                            q.x1(), q.y0(), q.z1(), u1, v1,
                            q.x1(), q.y0(), q.z0(), u1, v0);
                }
                case NORTH, SOUTH -> {
                    float u0 = sprite.getU(q.x0() * 16.0F), u1 = sprite.getU(q.x1() * 16.0F);
                    float v0 = sprite.getV((1.0F - q.y1()) * 16.0F), v1 = sprite.getV((1.0F - q.y0()) * 16.0F);
                    emit(vc, m, n, light, overlay, r, g, b, nx, ny, nz,
                            q.x0(), q.y0(), q.z0(), u0, v1,
                            q.x0(), q.y1(), q.z0(), u0, v0,
                            q.x1(), q.y1(), q.z0(), u1, v0,
                            q.x1(), q.y0(), q.z0(), u1, v1);
                }
                case WEST, EAST -> {
                    float u0 = sprite.getU(q.z0() * 16.0F), u1 = sprite.getU(q.z1() * 16.0F);
                    float v0 = sprite.getV((1.0F - q.y1()) * 16.0F), v1 = sprite.getV((1.0F - q.y0()) * 16.0F);
                    emit(vc, m, n, light, overlay, r, g, b, nx, ny, nz,
                            q.x0(), q.y0(), q.z0(), u0, v1,
                            q.x0(), q.y1(), q.z0(), u0, v0,
                            q.x0(), q.y1(), q.z1(), u1, v0,
                            q.x0(), q.y0(), q.z1(), u1, v1);
                }
            }
        }
    }

    public static void renderQuads(PoseStack ps, MultiBufferSource buf, BlockState orig, Level level, BlockPos pos,
                                   List<CarvedBlockEntity.RenderQuad> quads, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getBlockRenderer().getBlockModel(orig);
        TextureAtlasSprite fallback = model.getParticleIcon();
        TextureAtlasSprite[] sprites = new TextureAtlasSprite[6];
        float[] tints = new float[18];
        for (int i = 0; i < 6; i++) {
            sprites[i] = fallback;
            tints[i * 3] = 1.0F;
            tints[i * 3 + 1] = 1.0F;
            tints[i * 3 + 2] = 1.0F;
        }
        renderQuadsFast(ps, buf, quads, sprites, tints, light, overlay);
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
