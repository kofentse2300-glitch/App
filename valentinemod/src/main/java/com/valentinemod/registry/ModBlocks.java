package com.valentinemod.registry;

import com.valentinemod.block.HeartLanternBlock;
import com.valentinemod.block.RosePetalCarpetBlock;
import com.valentinemod.block.RoseQuartzClusterBlock;
import com.valentinemod.block.RosewoodLeavesBlock;
import com.valentinemod.core.ValentineConstants;
import com.valentinemod.worldgen.RosewoodTreeGrower;
import net.minecraft.util.valueproviders.UniformInt;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DropExperienceBlock;
import net.minecraft.world.level.block.GrassBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SaplingBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> REGISTER =
            DeferredRegister.create(ForgeRegistries.BLOCKS, ValentineConstants.MOD_ID);

    public static final RegistryObject<Block> BLUSHING_GRASS_BLOCK = REGISTER.register("blushing_grass_block",
            () -> new GrassBlock(BlockBehaviour.Properties.copy(Blocks.GRASS_BLOCK).mapColor(MapColor.COLOR_PINK)));

    public static final RegistryObject<Block> ROSEWOOD_LOG = REGISTER.register("rosewood_log",
            () -> new RotatedPillarBlock(BlockBehaviour.Properties.copy(Blocks.CHERRY_LOG).mapColor(MapColor.COLOR_RED)));

    public static final RegistryObject<Block> ROSEWOOD_PLANKS = REGISTER.register("rosewood_planks",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.CHERRY_PLANKS).mapColor(MapColor.COLOR_PINK)));

    public static final RegistryObject<Block> ROSEWOOD_LEAVES = REGISTER.register("rosewood_leaves",
            () -> new RosewoodLeavesBlock(BlockBehaviour.Properties.copy(Blocks.CHERRY_LEAVES).mapColor(MapColor.COLOR_PINK)));

    public static final RegistryObject<Block> ROSEWOOD_SAPLING = REGISTER.register("rosewood_sapling",
            () -> new SaplingBlock(new RosewoodTreeGrower(), BlockBehaviour.Properties.copy(Blocks.CHERRY_SAPLING)));

    public static final RegistryObject<Block> ROSE_PETAL_CARPET = REGISTER.register("rose_petal_carpet",
            () -> new RosePetalCarpetBlock(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_PINK).noCollission().instabreak().sound(SoundType.PINK_PETALS)));

    public static final RegistryObject<Block> ROSE_QUARTZ_BLOCK = REGISTER.register("rose_quartz_block",
            () -> new Block(BlockBehaviour.Properties.copy(Blocks.AMETHYST_BLOCK)
                    .mapColor(MapColor.COLOR_PINK).lightLevel(s -> 4).strength(2.5f, 6.0f)));

    public static final RegistryObject<Block> ROSE_QUARTZ_ORE = REGISTER.register("rose_quartz_ore",
            () -> new DropExperienceBlock(BlockBehaviour.Properties.copy(Blocks.IRON_ORE)
                    .mapColor(MapColor.COLOR_PINK).requiresCorrectToolForDrops().strength(3.0f, 3.0f),
                    UniformInt.of(3, 6)));

    public static final RegistryObject<Block> ROSE_QUARTZ_CLUSTER = REGISTER.register("rose_quartz_cluster",
            () -> new RoseQuartzClusterBlock(BlockBehaviour.Properties.copy(Blocks.AMETHYST_CLUSTER)
                    .mapColor(MapColor.COLOR_PINK).noOcclusion().lightLevel(s -> 10).strength(1.5f)));

    public static final RegistryObject<Block> HEART_LANTERN = REGISTER.register("heart_lantern",
            () -> new HeartLanternBlock(BlockBehaviour.Properties.copy(Blocks.LANTERN)
                    .mapColor(MapColor.COLOR_RED).lightLevel(s -> 15).noOcclusion().strength(2.5f)));

    public static final RegistryObject<Block> ROSE_PILLAR = REGISTER.register("rose_pillar",
            () -> new RotatedPillarBlock(BlockBehaviour.Properties.copy(Blocks.QUARTZ_PILLAR)
                    .mapColor(MapColor.TERRACOTTA_PINK).strength(2.0f, 6.0f)));

    private ModBlocks() {}
}
