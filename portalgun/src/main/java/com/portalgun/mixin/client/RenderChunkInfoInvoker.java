package com.portalgun.mixin.client;

import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(LevelRenderer.RenderChunkInfo.class)
public interface RenderChunkInfoInvoker {
    @Invoker("<init>")
    static LevelRenderer.RenderChunkInfo portalgun$create(ChunkRenderDispatcher.RenderChunk chunk,
                                                          @Nullable Direction sourceDirection,
                                                          int step) {
        throw new AssertionError();
    }
}
