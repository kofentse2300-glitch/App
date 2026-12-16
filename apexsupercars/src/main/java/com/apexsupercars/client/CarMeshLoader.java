package com.apexsupercars.client;

import com.apexsupercars.ApexSupercarsMod;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Loads sculpted Wavefront OBJ meshes from assets/apexsupercars/models/entity/
 * and renders smooth shaded triangles into Minecraft's QUAD VertexConsumer.
 */
public final class CarMeshLoader {
    private static final Map<String, MeshData> CACHE = new HashMap<>();

    private CarMeshLoader() {}

    public static final class MeshData {
        public final float[] pos;   // 9 floats per tri (3 verts * xyz)
        public final float[] uv;    // 6 floats per tri (3 verts * uv)
        public final float[] norm;  // 9 floats per tri (3 verts * xyz)
        public final int triCount;

        MeshData(float[] pos, float[] uv, float[] norm, int triCount) {
            this.pos = pos;
            this.uv = uv;
            this.norm = norm;
            this.triCount = triCount;
        }

        public void render(PoseStack ps, VertexConsumer vc, int light, float r, float g, float b, float a) {
            PoseStack.Pose pose = ps.last();
            Matrix4f m4 = pose.pose();
            Matrix3f m3 = pose.normal();

            for (int t = 0; t < triCount; t++) {
                int pBase = t * 9;
                int uBase = t * 6;
                // Vertex 0
                vc.vertex(m4, pos[pBase], pos[pBase + 1], pos[pBase + 2])
                        .color(r, g, b, a)
                        .uv(uv[uBase], uv[uBase + 1])
                        .overlayCoords(OverlayTexture.NO_OVERLAY)
                        .uv2(light)
                        .normal(m3, norm[pBase], norm[pBase + 1], norm[pBase + 2])
                        .endVertex();
                // Vertex 1
                vc.vertex(m4, pos[pBase + 3], pos[pBase + 4], pos[pBase + 5])
                        .color(r, g, b, a)
                        .uv(uv[uBase + 2], uv[uBase + 3])
                        .overlayCoords(OverlayTexture.NO_OVERLAY)
                        .uv2(light)
                        .normal(m3, norm[pBase + 3], norm[pBase + 4], norm[pBase + 5])
                        .endVertex();
                // Vertex 2
                vc.vertex(m4, pos[pBase + 6], pos[pBase + 7], pos[pBase + 8])
                        .color(r, g, b, a)
                        .uv(uv[uBase + 4], uv[uBase + 5])
                        .overlayCoords(OverlayTexture.NO_OVERLAY)
                        .uv2(light)
                        .normal(m3, norm[pBase + 6], norm[pBase + 7], norm[pBase + 8])
                        .endVertex();
                // Degenerate 4th vertex so RenderType QUADS mode renders the triangle cleanly
                vc.vertex(m4, pos[pBase + 6], pos[pBase + 7], pos[pBase + 8])
                        .color(r, g, b, a)
                        .uv(uv[uBase + 4], uv[uBase + 5])
                        .overlayCoords(OverlayTexture.NO_OVERLAY)
                        .uv2(light)
                        .normal(m3, norm[pBase + 6], norm[pBase + 7], norm[pBase + 8])
                        .endVertex();
            }
        }
    }

    public static MeshData get(String name) {
        return CACHE.computeIfAbsent(name, CarMeshLoader::load);
    }

    public static void clearCache() {
        CACHE.clear();
    }

    private static MeshData load(String name) {
        ResourceLocation loc = new ResourceLocation(ApexSupercarsMod.MODID, "models/entity/" + name + ".obj");
        try {
            Resource res = Minecraft.getInstance().getResourceManager().getResourceOrThrow(loc);
            List<Float> vs = new ArrayList<>();
            List<Float> vts = new ArrayList<>();
            List<Float> vns = new ArrayList<>();
            List<Float> outPos = new ArrayList<>();
            List<Float> outUv = new ArrayList<>();
            List<Float> outNorm = new ArrayList<>();

            try (BufferedReader br = new BufferedReader(new InputStreamReader(res.open(), StandardCharsets.UTF_8))) {
                String line;
                while ((line = br.readLine()) != null) {
                    line = line.trim();
                    if (line.isEmpty() || line.startsWith("#")) continue;
                    String[] parts = line.split("\\s+");
                    switch (parts[0]) {
                        case "v" -> {
                            vs.add(Float.parseFloat(parts[1]));
                            vs.add(Float.parseFloat(parts[2]));
                            vs.add(Float.parseFloat(parts[3]));
                        }
                        case "vt" -> {
                            vts.add(Float.parseFloat(parts[1]));
                            vts.add(Float.parseFloat(parts[2]));
                        }
                        case "vn" -> {
                            vns.add(Float.parseFloat(parts[1]));
                            vns.add(Float.parseFloat(parts[2]));
                            vns.add(Float.parseFloat(parts[3]));
                        }
                        case "f" -> {
                            for (int k = 1; k <= 3 && k < parts.length; k++) {
                                String[] idx = parts[k].split("/");
                                int vi = (Integer.parseInt(idx[0]) - 1) * 3;
                                int ti = idx.length > 1 && !idx[1].isEmpty() ? (Integer.parseInt(idx[1]) - 1) * 2 : 0;
                                int ni = idx.length > 2 && !idx[2].isEmpty() ? (Integer.parseInt(idx[2]) - 1) * 3 : 0;
                                outPos.add(vs.get(vi));
                                outPos.add(vs.get(vi + 1));
                                outPos.add(vs.get(vi + 2));
                                if (!vts.isEmpty()) {
                                    outUv.add(vts.get(ti));
                                    outUv.add(1.0f - vts.get(ti + 1));
                                } else {
                                    outUv.add(0f);
                                    outUv.add(0f);
                                }
                                if (!vns.isEmpty()) {
                                    outNorm.add(vns.get(ni));
                                    outNorm.add(vns.get(ni + 1));
                                    outNorm.add(vns.get(ni + 2));
                                } else {
                                    outNorm.add(0f);
                                    outNorm.add(1f);
                                    outNorm.add(0f);
                                }
                            }
                        }
                    }
                }
            }
            return new MeshData(toArray(outPos), toArray(outUv), toArray(outNorm), outPos.size() / 9);
        } catch (Exception e) {
            ApexSupercarsMod.LOGGER.error("Failed to load car OBJ mesh {}", loc, e);
            return new MeshData(new float[0], new float[0], new float[0], 0);
        }
    }

    private static float[] toArray(List<Float> list) {
        float[] arr = new float[list.size()];
        for (int i = 0; i < list.size(); i++) arr[i] = list.get(i);
        return arr;
    }
}
