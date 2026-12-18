package dev.saint.client;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.math.Axis;
import dev.saint.Wind;
import dev.saint.entity.SfMonster;
import dev.saint.entity.SfNpc;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.material.MapColor;

/** A small round map of the ground around you, with the wind underneath. North is up. */
final class Minimap {
    private static final int PX = 80, RADIUS = 40;
    private static final ResourceLocation ID = new ResourceLocation("saintfrontier", "minimap");
    private static DynamicTexture tex;
    private static int lastRefresh = -100;
    private static int lastX = Integer.MIN_VALUE, lastZ = Integer.MIN_VALUE;
    /** how many land pixels were painted last refresh (tests check that the map is not blank) */
    static int painted;

    private Minimap() {
    }

    static int size(int screenH) {
        return screenH < 300 ? 58 : 82;
    }

    /** bottom edge of the whole widget including the wind line */
    static int bottom(int screenH) {
        return 8 + size(screenH) + 18;
    }

    private static void refresh(Minecraft mc) {
        var level = mc.level;
        var p = mc.player;
        if (level == null || p == null) return;
        if (tex == null) {
            tex = new DynamicTexture(PX, PX, true);
            mc.getTextureManager().register(ID, tex);
        }
        NativeImage img = tex.getPixels();
        if (img == null) return;
        int px0 = p.getBlockX(), pz0 = p.getBlockZ();
        int n = 0;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int iz = 0; iz < PX; iz++) {
            for (int ix = 0; ix < PX; ix++) {
                double dx = ix - PX / 2 + 0.5, dz = iz - PX / 2 + 0.5;
                if (dx * dx + dz * dz > (PX / 2.0) * (PX / 2.0)) {
                    img.setPixelRGBA(ix, iz, 0);
                    continue;
                }
                int wx = px0 + (int) Math.floor(dx * (2.0 * RADIUS / PX)), wz = pz0 + (int) Math.floor(dz * (2.0 * RADIUS / PX));
                int col = colour(level, pos, wx, wz);
                if (col != 0) n++;
                img.setPixelRGBA(ix, iz, col);
            }
        }
        painted = n;
        tex.upload();
    }

    private static int height(net.minecraft.world.level.Level level, int x, int z) {
        var c = level.getChunkSource().getChunkNow(x >> 4, z >> 4);
        if (c == null) return Integer.MIN_VALUE;
        return c.getHeight(Heightmap.Types.WORLD_SURFACE, x & 15, z & 15);
    }

    /** ABGR, as NativeImage wants it */
    private static int colour(net.minecraft.world.level.Level level, BlockPos.MutableBlockPos pos, int x, int z) {
        int h = height(level, x, z);
        if (h == Integer.MIN_VALUE) return 0xFF2A2234;
        pos.set(x, h - 1, z);
        BlockState st = level.getBlockState(pos);
        MapColor mc = st.getMapColor(level, pos);
        if (mc == MapColor.NONE) {
            pos.set(x, h - 2, z);
            st = level.getBlockState(pos);
            mc = st.getMapColor(level, pos);
        }
        boolean water = !st.getFluidState().isEmpty();
        int rgb = mc == MapColor.NONE ? 0x2A2234 : mc.col;
        double shade = 1.0;
        if (water) {
            int d = 0;
            pos.set(x, h - 1, z);
            while (d < 12 && !level.getBlockState(pos.move(0, -1, 0)).getFluidState().isEmpty()) d++;
            shade = Mth.clamp(1.0 - d * 0.06, 0.45, 1.0);
        } else {
            int hw = height(level, x - 1, z), hn = height(level, x, z - 1);
            int slope = (hw == Integer.MIN_VALUE ? 0 : h - hw) + (hn == Integer.MIN_VALUE ? 0 : h - hn);
            shade = Mth.clamp(1.0 + slope * 0.07, 0.65, 1.3);
        }
        // anime-vibrant: push saturation up a little
        int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
        double avg = (r + g + b) / 3.0;
        r = (int) Mth.clamp((avg + (r - avg) * 1.25) * shade, 0, 255);
        g = (int) Mth.clamp((avg + (g - avg) * 1.25) * shade, 0, 255);
        b = (int) Mth.clamp((avg + (b - avg) * 1.25) * shade, 0, 255);
        return 0xFF000000 | (b << 16) | (g << 8) | r;
    }

    static void draw(GuiGraphics g, Minecraft mc, int width, int height) {
        var p = mc.player;
        if (p == null || mc.level == null) return;
        if (p.tickCount - lastRefresh >= 8 || Math.abs(p.getBlockX() - lastX) + Math.abs(p.getBlockZ() - lastZ) > 3) {
            refresh(mc);
            lastRefresh = p.tickCount;
            lastX = p.getBlockX();
            lastZ = p.getBlockZ();
        }
        if (tex == null) return;
        int s = size(height);
        int x = width - s - 10, y = 8;
        int cx = x + s / 2, cy = y + s / 2;
        g.fill(x - 3, y - 3, x + s + 3, y + s + 3, 0);
        // dark disc behind, then the map
        for (int i = 0; i < s; i++) {
            double dy = i - s / 2.0 + 0.5;
            int half = (int) Math.sqrt(Math.max(0, (s / 2.0) * (s / 2.0) - dy * dy));
            g.fill(cx - half - 2, y + i, cx + half + 2, y + i + 1, 0xCC0F1426);
        }
        g.blit(ID, x, y, s, s, 0, 0, PX, PX, PX, PX);
        // gold ring
        for (int a = 0; a < 240; a++) {
            double r = a * Math.PI * 2 / 240;
            int rx = cx + (int) Math.round(Math.cos(r) * (s / 2.0 + 1)), ry = cy + (int) Math.round(Math.sin(r) * (s / 2.0 + 1));
            g.fill(rx, ry, rx + 2, ry + 2, a % 60 < 2 ? 0xFFFFF0B0 : 0xFFC9A44A);
        }
        double scale = s / (2.0 * RADIUS);
        for (var e : mc.level.entitiesForRendering()) {
            boolean npc = e instanceof SfNpc, mon = e instanceof SfMonster;
            if (!npc && !mon) continue;
            double dx = (e.getX() - p.getX()) * scale, dz = (e.getZ() - p.getZ()) * scale;
            if (dx * dx + dz * dz > (s / 2.0 - 2) * (s / 2.0 - 2)) continue;
            int col = mon ? 0xFFE0453A : 0xFF6FE0A0;
            int ex = cx + (int) dx, ey = cy + (int) dz;
            int big = mon && ((SfMonster) e).kind().health >= 150 ? 2 : 1;
            g.fill(ex - big, ey - big, ex + big + 1, ey + big + 1, 0xFF000000);
            g.fill(ex - big + 1, ey - big + 1, ex + big, ey + big, col);
        }
        // quest marker: a gold diamond, stuck to the rim when it is far away
        var l = ClientState.trackedLine();
        if (l != null && l.target()) {
            double dx = (l.x() - p.getX()) * scale, dz = (l.z() - p.getZ()) * scale;
            double len = Math.sqrt(dx * dx + dz * dz), max = s / 2.0 - 3;
            if (len > max) {
                dx *= max / len;
                dz *= max / len;
            }
            int qx = cx + (int) dx, qy = cy + (int) dz;
            for (int i = 0; i < 4; i++) g.fill(qx - i, qy - 3 + i, qx + i + 1, qy - 2 + i, 0xFFFFD166);
            for (int i = 0; i < 3; i++) g.fill(qx - i, qy + 1 + i, qx + i + 1, qy + 2 + i, 0xFFFFD166);
        }
        // you: an arrow pointing the way you face (map is north up)
        var ps = g.pose();
        ps.pushPose();
        ps.translate(cx, cy, 0);
        ps.mulPose(Axis.ZP.rotationDegrees(Mth.wrapDegrees(p.getYRot() + 180f)));
        for (int i = 0; i < 5; i++) g.fill(-i, i - 3, i + 1, i - 2, 0xFFFFFFFF);
        g.fill(-1, 2, 2, 5, 0xFFFFFFFF);
        ps.popPose();
        g.drawCenteredString(mc.font, "N", cx, y - 1, 0xFFFFE9A8);
        // wind
        double t = mc.level.getGameTime();
        String label = Wind.describe(t);
        double ang = Wind.angle(t);
        int wy = y + s + 7;
        g.drawString(mc.font, label, cx - mc.font.width(label) / 2 + 6, wy - 3, 0xFFC8E4F6, true);
        ps.pushPose();
        ps.translate(cx - mc.font.width(label) / 2 - 3, wy + 1, 0);
        ps.mulPose(Axis.ZP.rotationDegrees((float) (ang * Mth.RAD_TO_DEG) + 90f));
        for (int i = 0; i < 4; i++) g.fill(-i, i - 3, i + 1, i - 2, 0xFFC8E4F6);
        g.fill(-1, 1, 2, 4, 0xFFC8E4F6);
        ps.popPose();
    }
}
