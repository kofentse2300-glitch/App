package com.abyssalvoyage.client.render;

import com.abyssalvoyage.AbyssalVoyageMod;
import com.abyssalvoyage.core.ShipBlueprint;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexBuffer;
import com.mojang.blaze3d.vertex.VertexFormat;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.client.model.data.ModelData;
import org.joml.Matrix4f;

import java.util.LinkedHashMap;
import java.util.Map;

/** A ship baked once into one vertex buffer per render layer, drawn like terrain chunks. */
final class ShipMesh {
    private final Map<RenderType, VertexBuffer> buffers = new LinkedHashMap<>();
    boolean failed;

    void build(ShipBlueprint bp, ClientLevel level, BlockRenderDispatcher dispatcher, BlockPos tintPos) {
        close();
        failed = false;
        try {
            ShipBlockView view = new ShipBlockView(bp, level, tintPos);
            RandomSource rand = RandomSource.create(42L);
            PoseStack ps = new PoseStack();
            for (RenderType rt : RenderType.chunkBufferLayers()) {
                BufferBuilder bb = new BufferBuilder(131072);
                bb.begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.BLOCK);
                boolean any = false;
                for (int i = 0; i < bp.cells().length; i++) {
                    BlockState st = bp.stateAt(i);
                    if (st == null) continue;
                    BakedModel model = dispatcher.getBlockModel(st);
                    if (!model.getRenderTypes(st, rand, ModelData.EMPTY).contains(rt)) continue;
                    BlockPos cp = bp.cellPos(i);
                    ps.pushPose();
                    ps.translate(cp.getX(), cp.getY(), cp.getZ());
                    dispatcher.renderBatched(st, cp, view, ps, bb, true, rand, ModelData.EMPTY, rt);
                    ps.popPose();
                    any = true;
                }
                BufferBuilder.RenderedBuffer rendered = any ? bb.endOrDiscardIfEmpty() : null;
                if (!any || rendered == null) {
                    bb.discard();
                    continue;
                }
                VertexBuffer vb = new VertexBuffer(VertexBuffer.Usage.STATIC);
                vb.bind();
                vb.upload(rendered);
                VertexBuffer.unbind();
                buffers.put(rt, vb);
            }
        } catch (Throwable t) {
            failed = true;
            close();
            AbyssalVoyageMod.LOGGER.warn("Ship mesh bake failed, using slow per-block rendering: {}", t.toString());
        }
    }

    boolean isReady() {
        return !failed && !buffers.isEmpty();
    }

    void draw(Matrix4f modelView) {
        Matrix4f proj = RenderSystem.getProjectionMatrix();
        for (Map.Entry<RenderType, VertexBuffer> e : buffers.entrySet()) {
            RenderType rt = e.getKey();
            rt.setupRenderState();
            VertexBuffer vb = e.getValue();
            vb.bind();
            vb.drawWithShader(modelView, proj, RenderSystem.getShader());
            VertexBuffer.unbind();
            rt.clearRenderState();
        }
    }

    void close() {
        for (VertexBuffer vb : buffers.values()) vb.close();
        buffers.clear();
    }
}
