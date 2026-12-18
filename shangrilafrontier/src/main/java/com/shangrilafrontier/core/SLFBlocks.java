package com.shangrilafrontier.core;

import com.shangrilafrontier.ShangriLaFrontierMod;
import com.shangrilafrontier.block.ClayGroundBlock;
import com.shangrilafrontier.block.CurvedTreeBlock;
import com.shangrilafrontier.block.LandmarkBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class SLFBlocks {
    public static final DeferredRegister<Block> BLOCKS =
        DeferredRegister.create(ForgeRegistries.BLOCKS, ShangriLaFrontierMod.MOD_ID);

    public static final RegistryObject<Block> FIRSTIA_CLAY_GRASS = BLOCKS.register("firstia_clay_grass",
        () -> new ClayGroundBlock(BlockBehaviour.Properties.of().mapColor(MapColor.GRASS).strength(0.8f).sound(SoundType.GRASS)));
    public static final RegistryObject<Block> RAMPANT_MOSS_CLAY = BLOCKS.register("rampant_moss_clay",
        () -> new ClayGroundBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GREEN).strength(0.9f).sound(SoundType.MOSS)));
    public static final RegistryObject<Block> MARSH_SILT_CLAY = BLOCKS.register("marsh_silt_clay",
        () -> new ClayGroundBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BROWN).strength(0.8f).sound(SoundType.MUD)));
    public static final RegistryObject<Block> RABITUZA_MARBLE_CLAY = BLOCKS.register("rabituza_marble_clay",
        () -> new ClayGroundBlock(BlockBehaviour.Properties.of().mapColor(MapColor.QUARTZ).strength(1.6f).sound(SoundType.STONE)));
    public static final RegistryObject<Block> GRAVEYARD_ASH_CLAY = BLOCKS.register("graveyard_ash_clay",
        () -> new ClayGroundBlock(BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_GRAY).strength(1.2f).sound(SoundType.SOUL_SOIL)));
    public static final RegistryObject<Block> ANCIENT_STONE_PATH = BLOCKS.register("ancient_stone_path",
        () -> new ClayGroundBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).strength(1.4f).sound(SoundType.STONE)));

    public static final RegistryObject<Block> VORPAL_GREAT_TREE = BLOCKS.register("vorpal_great_tree",
        () -> new CurvedTreeBlock(CurvedTreeBlock.TreeStyle.VORPAL_GREAT));
    public static final RegistryObject<Block> SAKURA_CLAY_TREE = BLOCKS.register("sakura_clay_tree",
        () -> new CurvedTreeBlock(CurvedTreeBlock.TreeStyle.SAKURA));
    public static final RegistryObject<Block> RAMPANT_CANOPY_TREE = BLOCKS.register("rampant_canopy_tree",
        () -> new CurvedTreeBlock(CurvedTreeBlock.TreeStyle.RAMPANT_CANOPY));

    public static final RegistryObject<Block> LANDMARK_FIRSTIA = BLOCKS.register("landmark_firstia",
        () -> new LandmarkBlock(LandmarkBlock.LandmarkStyle.FIRSTIA_ARCH));
    public static final RegistryObject<Block> LANDMARK_SECONDIL = BLOCKS.register("landmark_secondil",
        () -> new LandmarkBlock(LandmarkBlock.LandmarkStyle.SECONDIL_GATE));
    public static final RegistryObject<Block> LANDMARK_THIRDREMA = BLOCKS.register("landmark_thirdrema",
        () -> new LandmarkBlock(LandmarkBlock.LandmarkStyle.THIRDREMA_SPIRE));
    public static final RegistryObject<Block> LANDMARK_RABITUZA = BLOCKS.register("landmark_rabituza",
        () -> new LandmarkBlock(LandmarkBlock.LandmarkStyle.RABITUZA_TORII));
    public static final RegistryObject<Block> LANDMARK_GRAVEYARD = BLOCKS.register("landmark_graveyard",
        () -> new LandmarkBlock(LandmarkBlock.LandmarkStyle.GRAVEYARD_MEMORIAL));

    private SLFBlocks() {}
}
