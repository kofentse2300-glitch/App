package dev.clay.crown.client;

import dev.clay.crown.ClayCrown;
import dev.clay.crown.clay.ClayBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.IDynamicBakedModel;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;

/** Builds the smooth surface of one clay cell (marching tetrahedra) and bakes soft lighting into it. */
public class ClayModel implements IDynamicBakedModel {
    private static final int[][] TETS = {{0, 1, 3, 7}, {0, 3, 2, 7}, {0, 2, 6, 7}, {0, 6, 4, 7}, {0, 4, 5, 7}, {0, 5, 1, 7}};
    private static final Vector3f SUN = new Vector3f(0.45f, 0.8f, 0.3f).normalize();

    private record Vert(Vector3f p, Vector3f n) {}

    @Override
    public List<BakedQuad> getQuads(BlockState state, Direction side, RandomSource random, ModelData data, net.minecraft.client.renderer.RenderType type) {
        List<BakedQuad> out = new ArrayList<>();
        ClayBlockEntity.Shape shape = data.get(ClayBlockEntity.SHAPE);
        if (side != null || shape == null) return out;
        int rgb = shape.material().getMapColor(EmptyBlockGetter.INSTANCE, BlockPos.ZERO).col;
        TextureAtlasSprite sprite = getParticleIcon();
        int[] in = new int[4], outer = new int[4];
        for (int[] tet : TETS) {
            int ni = 0, no = 0;
            for (int c : tet) {
                if (ClayBlockEntity.corner(shape.corners(), c) >= 128) in[ni++] = c;
                else outer[no++] = c;
            }
            if (ni == 0 || no == 0) continue;
            Vert[] v;
            if (ni == 1) v = new Vert[]{cut(shape, in[0], outer[0]), cut(shape, in[0], outer[1]), cut(shape, in[0], outer[2])};
            else if (no == 1) v = new Vert[]{cut(shape, in[0], outer[0]), cut(shape, in[1], outer[0]), cut(shape, in[2], outer[0])};
            else v = new Vert[]{cut(shape, in[0], outer[0]), cut(shape, in[0], outer[1]), cut(shape, in[1], outer[1]), cut(shape, in[1], outer[0])};
            Vector3f away = middle(outer, no).sub(middle(in, ni));
            Vector3f normal = new Vector3f(v[1].p).sub(v[0].p).cross(new Vector3f(v[v.length - 1].p).sub(v[0].p));
            if (v.length == 4) normal.add(new Vector3f(v[3].p).sub(v[2].p).cross(new Vector3f(v[1].p).sub(v[2].p)));
            if (normal.dot(away) < 0) {
                Vert swap = v[1];
                v[1] = v[v.length - 1];
                v[v.length - 1] = swap;
                normal.negate();
            }
            if (normal.lengthSquared() < 1e-9f) continue;
            out.add(quad(v, normal.normalize(), rgb, sprite));
        }
        return out;
    }

    private static Vector3f corner(int i) {
        return new Vector3f(i & 1, i >> 1 & 1, i >> 2 & 1);
    }

    private static Vector3f middle(int[] corners, int n) {
        Vector3f sum = new Vector3f();
        for (int i = 0; i < n; i++) sum.add(corner(corners[i]));
        return sum.div(n);
    }

    private static Vector3f normal(byte[] n, int i) {
        return new Vector3f(n[i * 3] / 127f, n[i * 3 + 1] / 127f, n[i * 3 + 2] / 127f);
    }

    private static Vert cut(ClayBlockEntity.Shape s, int a, int b) {
        // always cut from the lower corner so neighbouring triangles meet exactly
        int lo = Math.min(a, b), hi = Math.max(a, b);
        int va = ClayBlockEntity.corner(s.corners(), lo), vb = ClayBlockEntity.corner(s.corners(), hi);
        float t = Math.max(0, Math.min(1, (127.5f - va) / (vb - va)));
        return new Vert(corner(lo).lerp(corner(hi), t), normal(s.normals(), lo).lerp(normal(s.normals(), hi), t));
    }

    private static BakedQuad quad(Vert[] v, Vector3f face, int rgb, TextureAtlasSprite sprite) {
        int[] data = new int[32];
        float ax = Math.abs(face.x), ay = Math.abs(face.y), az = Math.abs(face.z);
        for (int i = 0; i < 4; i++) {
            Vert vert = v[Math.min(i, v.length - 1)];
            Vector3f p = vert.p;
            Vector3f n = vert.n.lengthSquared() < 0.01f ? face : new Vector3f(vert.n).normalize();
            float light = 0.62f + 0.4f * Math.max(0, n.dot(SUN)) + 0.1f * Math.min(0, n.y);
            int r = shade(rgb >> 16 & 255, light), g = shade(rgb >> 8 & 255, light), b = shade(rgb & 255, light);
            double tu = ay >= ax && ay >= az ? p.x : ax >= az ? p.z : p.x;
            double tv = ay >= ax && ay >= az ? p.z : 1 - p.y;
            int o = i * 8;
            data[o] = Float.floatToRawIntBits(p.x);
            data[o + 1] = Float.floatToRawIntBits(p.y);
            data[o + 2] = Float.floatToRawIntBits(p.z);
            data[o + 3] = 0xFF000000 | b << 16 | g << 8 | r;
            data[o + 4] = Float.floatToRawIntBits(sprite.getU(Math.max(0, Math.min(16, tu * 16))));
            data[o + 5] = Float.floatToRawIntBits(sprite.getV(Math.max(0, Math.min(16, tv * 16))));
            data[o + 7] = ((int) (n.x * 127) & 255) | ((int) (n.y * 127) & 255) << 8 | ((int) (n.z * 127) & 255) << 16;
        }
        return new BakedQuad(data, -1, Direction.getNearest(face.x, face.y, face.z), sprite, false);
    }

    private static int shade(int channel, float light) {
        float soft = channel + (255 - channel) * 0.12f;    // plasticine is a little chalky
        return Math.max(0, Math.min(255, (int) (soft * light)));
    }

    @Override public boolean useAmbientOcclusion() { return false; }
    @Override public boolean isGui3d() { return false; }
    @Override public boolean usesBlockLight() { return false; }
    @Override public boolean isCustomRenderer() { return false; }
    @Override public ItemOverrides getOverrides() { return ItemOverrides.EMPTY; }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(new ResourceLocation(ClayCrown.ID, "block/clay_skin"));
    }
}
