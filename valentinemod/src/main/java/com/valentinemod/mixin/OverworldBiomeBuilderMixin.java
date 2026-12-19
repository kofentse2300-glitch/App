package com.valentinemod.mixin;

import com.mojang.datafixers.util.Pair;
import com.valentinemod.registry.ModBiomes;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Climate;
import net.minecraft.world.level.biome.OverworldBiomeBuilder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.function.Consumer;

/**
 * Injects the Rosepetal Sanctuary biome naturally into Overworld temperate spring valleys
 * without requiring TerraBlender or any extra runtime dependency mod.
 */
@Mixin(OverworldBiomeBuilder.class)
public class OverworldBiomeBuilderMixin {
    @Inject(method = "addBiomes", at = @At("TAIL"))
    private void valentinemod$injectRosepetalSanctuary(
            Consumer<Pair<Climate.ParameterPoint, ResourceKey<Biome>>> consumer,
            CallbackInfo ci) {
        consumer.accept(Pair.of(
                Climate.parameters(
                        Climate.Parameter.span(0.08f, 0.28f),
                        Climate.Parameter.span(0.12f, 0.34f),
                        Climate.Parameter.span(0.10f, 0.48f),
                        Climate.Parameter.span(0.02f, 0.32f),
                        Climate.Parameter.point(0.0f),
                        Climate.Parameter.span(0.42f, 0.68f),
                        0.0f
                ),
                ModBiomes.ROSEPETAL_SANCTUARY
        ));
    }
}
