package com.abyssalvoyage.registry;

import com.abyssalvoyage.AbyssalVoyageMod;
import com.abyssalvoyage.block.BuoyancyCrateBlock;
import com.abyssalvoyage.block.SteeringWheelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, AbyssalVoyageMod.MODID);

    public static final RegistryObject<Block> STEERING_WHEEL = BLOCKS.register("steering_wheel",
            () -> new SteeringWheelBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(2.0f, 3.0f)
                    .sound(SoundType.WOOD)
                    .noOcclusion()));

    public static final RegistryObject<Block> BUOYANCY_CRATE = BLOCKS.register("buoyancy_crate",
            () -> new BuoyancyCrateBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.SAND)
                    .strength(1.5f, 3.0f)
                    .sound(SoundType.WOOD)));

    private ModBlocks() {}
}
