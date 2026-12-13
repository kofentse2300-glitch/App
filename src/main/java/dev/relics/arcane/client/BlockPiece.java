package dev.relics.arcane.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.state.BlockState;

import java.util.List;

/** Draws any box-shaped part of a block, keeping each face's real texture at the right scale. */
public final class BlockPiece {
    public static void draw(PoseStack s, MultiBufferSource buffers, BlockState state, BlockPos pos,
                            float x0, float y0, float z0, float x1, float y1, float z1, int light) {
        Minecraft mc = Minecraft.getInstance();
        BakedModel model = mc.getBlockRenderer().getBlockModel(state);
        VertexConsumer v = buffers.getBuffer(RenderType.entityCutout(InventoryMenu.BLOCK_ATLAS));
        RandomSource random = RandomSource.create(42);
        for (Direction dir : Direction.values()) {
            random.setSeed(42);
            List<BakedQuad> quads = model.getQuads(state, dir, random);
            TextureAtlasSprite sprite = quads.isEmpty() ? model.getParticleIcon() : quads.get(0).getSprite();
            int rgb = 0xFFFFFF;
            if (!quads.isEmpty() && quads.get(0).isTinted()) {
                int c = mc.getBlockColors().getColor(state, mc.level, pos, quads.get(0).getTintIndex());
                if (c != -1) rgb = c;
            }
            float[][] p = switch (dir) {
                case DOWN -> new float[][]{{x0, y0, z1}, {x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}};
                case UP -> new float[][]{{x0, y1, z0}, {x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}};
                case NORTH -> new float[][]{{x1, y1, z0}, {x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}};
                case SOUTH -> new float[][]{{x0, y1, z1}, {x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}};
                case WEST -> new float[][]{{x0, y1, z0}, {x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}};
                case EAST -> new float[][]{{x1, y1, z1}, {x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}};
            };
            for (float[] q : p) {
                float u = dir.getAxis() == Direction.Axis.X ? q[2] : q[0];
                float t = dir.getAxis() == Direction.Axis.Y ? q[2] : 1 - q[1];
                v.vertex(s.last().pose(), q[0], q[1], q[2])
                        .color(rgb >> 16 & 255, rgb >> 8 & 255, rgb & 255, 255)
                        .uv(sprite.getU(Math.max(0, Math.min(1, u)) * 16), sprite.getV(Math.max(0, Math.min(1, t)) * 16))
                        .overlayCoords(OverlayTexture.NO_OVERLAY).uv2(light)
                        .normal(s.last().normal(), dir.getStepX(), dir.getStepY(), dir.getStepZ())
                        .endVertex();
            }
        }
    }
}
