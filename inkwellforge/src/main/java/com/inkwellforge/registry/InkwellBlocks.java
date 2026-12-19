package com.inkwellforge.registry;

import com.inkwellforge.InkwellForgeMod;
import com.inkwellforge.block.ArenaExitSignBlock;
import com.inkwellforge.block.BossSignBlock;
import com.inkwellforge.core.BossType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class InkwellBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, InkwellForgeMod.MOD_ID);

    public static final RegistryObject<Block> BARON_ROOT_SIGN = BLOCKS.register("baron_root_sign",
            () -> new BossSignBlock(BossType.BARON_ROOT, signProps()));

    public static final RegistryObject<Block> BRASS_AUTOMATON_SIGN = BLOCKS.register("brass_automaton_sign",
            () -> new BossSignBlock(BossType.BRASS_AUTOMATON, signProps()));

    public static final RegistryObject<Block> KING_ROLLER_SIGN = BLOCKS.register("king_roller_sign",
            () -> new BossSignBlock(BossType.KING_ROLLER, signProps()));

    public static final RegistryObject<Block> ARENA_EXIT_SIGN = BLOCKS.register("arena_exit_sign",
            () -> new ArenaExitSignBlock(signProps()));

    public static final RegistryObject<Block> STAGE_FLOOR = BLOCKS.register("stage_floor",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.WOOD)
                    .strength(-1.0f, 3600000.0f)
                    .sound(SoundType.WOOD)
                    .noLootTable()));

    public static final RegistryObject<Block> STAGE_TRIM = BLOCKS.register("stage_trim",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.GOLD)
                    .strength(-1.0f, 3600000.0f)
                    .sound(SoundType.METAL)
                    .lightLevel(s -> 9)
                    .noLootTable()));

    public static final RegistryObject<Block> STAGE_PLATFORM = BLOCKS.register("stage_platform",
            () -> new Block(BlockBehaviour.Properties.of()
                    .mapColor(MapColor.COLOR_RED)
                    .strength(-1.0f, 3600000.0f)
                    .sound(SoundType.WOOD)
                    .noLootTable()));

    private static BlockBehaviour.Properties signProps() {
        return BlockBehaviour.Properties.of()
                .mapColor(MapColor.WOOD)
                .strength(1.8f, 4.0f)
                .sound(SoundType.WOOD)
                .noOcclusion();
    }

    private InkwellBlocks() {}
}
