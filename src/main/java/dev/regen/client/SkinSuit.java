package dev.regen.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import org.lwjgl.opengl.GL11;

import java.util.*;

/**
 * Stretches your skin over another creature: every face of every box in its model is repainted
 * from the matching face of your own head, body, arms or legs.
 */
final class SkinSuit {
    static final int STAGES = 4;
    private static final Map<String, ResourceLocation> MADE = new HashMap<>();
    /** How many pixels of skin went onto each creature type, for the build test. */
    static final Map<String, Integer> painted = new HashMap<>();
    private static int lastPainted;

    static ResourceLocation texture(String type, ResourceLocation base, ResourceLocation skin, int stage) {
        String key = type + "|" + base + "|" + skin + "|" + stage;
        ResourceLocation done = MADE.get(key);
        if (done == null) {
            MADE.put(key, done = build(type, base, skin, stage));
            painted.put(type, lastPainted);
        }
        return done;
    }

    private static NativeImage read(ResourceLocation id) {
        var texture = Minecraft.getInstance().getTextureManager().getTexture(id);
        RenderSystem.bindTexture(texture.getId());
        int w = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_WIDTH);
        int h = GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0, GL11.GL_TEXTURE_HEIGHT);
        NativeImage image = new NativeImage(Math.max(1, w), Math.max(1, h), false);
        image.downloadTexture(0, false);
        return image;
    }

    private static ResourceLocation build(String type, ResourceLocation base, ResourceLocation skin, int stage) {
        lastPainted = 0;
        Models.Tree tree = Models.tree(type);
        if (tree == null) return base;
        NativeImage canvas = read(base);
        try (NativeImage mine = read(skin)) {
            if (mine.getWidth() < 64 || mine.getHeight() < 64) return base;
            tree.root().getAllParts().forEach(ModelPart::resetPose);
            tree.root().visit(new PoseStack(), (pose, path, index, cube) -> {
                String region = region(path);
                Quads quads = new Quads();
                new ModelPart(List.of(cube), Map.of()).render(new PoseStack(), quads, 0, 0);
                for (float[] q : quads.done) paint(canvas, mine, region, q, stage);
            });
        }
        return Minecraft.getInstance().getTextureManager().register("regenesis_suit", new DynamicTexture(canvas));
    }

    private static String region(String path) {
        String[] steps = path.split("/");
        for (int i = steps.length - 1; i >= 0; i--) {
            String k = Models.kind(steps[i]);
            if (k != null) return k.equals("wing") ? "arm" : k.equals("tail") ? "leg" : k;
        }
        return "body";
    }

    /** x, y, width, height of one face on a skin, in the order front, back, right, left, top, bottom. */
    private static int[] face(String region, int side) {
        int[][] faces = switch (region) {
            case "head" -> new int[][]{{8, 8, 8, 8}, {24, 8, 8, 8}, {0, 8, 8, 8}, {16, 8, 8, 8}, {8, 0, 8, 8}, {16, 0, 8, 8}};
            case "arm" -> new int[][]{{44, 20, 4, 12}, {52, 20, 4, 12}, {40, 20, 4, 12}, {48, 20, 4, 12}, {44, 16, 4, 4}, {48, 16, 4, 4}};
            case "leg" -> new int[][]{{4, 20, 4, 12}, {12, 20, 4, 12}, {0, 20, 4, 12}, {8, 20, 4, 12}, {4, 16, 4, 4}, {8, 16, 4, 4}};
            default -> new int[][]{{20, 20, 8, 12}, {32, 20, 8, 12}, {16, 20, 4, 12}, {28, 20, 4, 12}, {20, 16, 8, 4}, {28, 16, 8, 4}};
        };
        return faces[side];
    }

    /** q = minU, minV, maxU, maxV, normal x, y, z */
    private static void paint(NativeImage canvas, NativeImage skin, String region, float[] q, int stage) {
        float ax = Math.abs(q[4]), ay = Math.abs(q[5]), az = Math.abs(q[6]);
        int side = ay >= ax && ay >= az ? (q[5] < 0 ? 4 : 5) : az >= ax ? (q[6] < 0 ? 0 : 1) : (q[4] < 0 ? 2 : 3);
        int[] f = face(region, side);
        int w = canvas.getWidth(), h = canvas.getHeight();
        int x0 = Math.round(q[0] * w), y0 = Math.round(q[1] * h), x1 = Math.round(q[2] * w), y1 = Math.round(q[3] * h);
        for (int y = Math.max(0, y0); y < Math.min(h, y1); y++)
            for (int x = Math.max(0, x0); x < Math.min(w, x1); x++) {
                // the skin creeps over in patches
                if (Math.floorMod((x * 73856093) ^ (y * 19349663), 101) % STAGES >= stage) continue;
                int u = f[0] + (int) ((x - x0 + 0.5f) / (x1 - x0) * f[2]);
                int v = f[1] + (int) ((y - y0 + 0.5f) / (y1 - y0) * f[3]);
                int colour = skin.getPixelRGBA(u, v);
                // second layer: hat, jacket, sleeves, trousers
                int ou = region.equals("head") ? u + 32 : u, ov = region.equals("head") ? v : v + 16;
                int over = skin.getPixelRGBA(ou, ov);
                if ((over >>> 24) > 100) colour = over;
                canvas.setPixelRGBA(x, y, colour | 0xFF000000);
                lastPainted++;
            }
    }

    /** Catches the corners of a box as the model draws itself, to learn where each face sits on the texture. */
    static class Quads implements VertexConsumer {
        final List<float[]> done = new ArrayList<>();
        private float u0 = 9, v0 = 9, u1 = -9, v1 = -9, nx, ny, nz;
        private int count;

        @Override
        public VertexConsumer vertex(double x, double y, double z) {
            return this;
        }

        @Override
        public VertexConsumer color(int r, int g, int b, int a) {
            return this;
        }

        @Override
        public VertexConsumer uv(float u, float v) {
            u0 = Math.min(u0, u);
            v0 = Math.min(v0, v);
            u1 = Math.max(u1, u);
            v1 = Math.max(v1, v);
            return this;
        }

        @Override
        public VertexConsumer overlayCoords(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer uv2(int u, int v) {
            return this;
        }

        @Override
        public VertexConsumer normal(float x, float y, float z) {
            nx = x;
            ny = y;
            nz = z;
            return this;
        }

        @Override
        public void endVertex() {
            if (++count < 4) return;
            done.add(new float[]{u0, v0, u1, v1, nx, ny, nz});
            u0 = v0 = 9;
            u1 = v1 = -9;
            count = 0;
        }

        @Override
        public void defaultColor(int r, int g, int b, int a) {
        }

        @Override
        public void unsetDefaultColor() {
        }
    }
}
