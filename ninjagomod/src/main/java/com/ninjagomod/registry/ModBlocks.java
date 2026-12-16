package com.ninjagomod.registry;

import com.ninjagomod.NinjagoMod;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, NinjagoMod.MOD_ID);

    public static final RegistryObject<Block> PAGODA_ROOF_TILE = BLOCKS.register("pagoda_roof_tile",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.BRICKS).strength(2.0F, 6.0F)));

    public static final RegistryObject<Block> JADE_TEMPLE_STONE = BLOCKS.register("jade_temple_stone",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.STONE_BRICKS).strength(2.5F, 8.0F)));

    public static final RegistryObject<Block> NINJAGO_LANTERN = BLOCKS.register("ninjago_lantern",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.LANTERN).lightLevel(s -> 15).sound(SoundType.WOOD)));

    public static final RegistryObject<Block> DARK_ISLAND_STONE = BLOCKS.register("dark_island_stone",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.OBSIDIAN).strength(4.0F, 12.0F)));

    public static final RegistryObject<Block> REALM_GATE_FRAME = BLOCKS.register("realm_gate_frame",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.GOLD_BLOCK).lightLevel(s -> 12).strength(3.0F, 10.0F)));

    public static void register(IEventBus bus) {
        BLOCKS.register(bus);
    }

    private ModBlocks() {}
}
