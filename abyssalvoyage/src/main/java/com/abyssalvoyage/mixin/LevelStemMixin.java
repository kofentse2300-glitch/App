package com.abyssalvoyage.mixin;

import com.abyssalvoyage.worldgen.OceanWorldChunkGenerator;
import net.minecraft.core.Holder;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.dimension.BuiltinDimensionTypes;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.dimension.LevelStem;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Guarantees the overworld always uses the Abyssal ocean generator, whether the world was created
 * from the default preset, a custom one, or loaded from an older save.
 */
@Mixin(LevelStem.class)
public abstract class LevelStemMixin {
    @Shadow @Final @Mutable private ChunkGenerator generator;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void abyssalvoyage$forceOcean(Holder<DimensionType> type, ChunkGenerator gen, CallbackInfo ci) {
        if (gen instanceof OceanWorldChunkGenerator) return;
        boolean overworld = type.unwrapKey().map(k -> k.equals(BuiltinDimensionTypes.OVERWORLD)).orElse(false);
        if (overworld) {
            this.generator = OceanWorldChunkGenerator.forceFrom(gen);
        }
    }
}
