package com.manhuntmod;

import com.manhuntmod.block.CarvedBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, ManhuntMod.MODID);

    public static final RegistryObject<Block> CARVED_BLOCK = BLOCKS.register("carved_block",
            () -> new CarvedBlock(BlockBehaviour.Properties.of()
                    .strength(1.5F, 6.0F)
                    .sound(SoundType.STONE)
                    .dynamicShape()
                    .noOcclusion()));
}
