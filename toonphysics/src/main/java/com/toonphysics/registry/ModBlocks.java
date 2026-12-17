package com.toonphysics.registry;

import com.toonphysics.ToonPhysicsMod;
import com.toonphysics.block.ToonCanvasBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModBlocks {
    public static final DeferredRegister<Block> BLOCKS =
            DeferredRegister.create(ForgeRegistries.BLOCKS, ToonPhysicsMod.MOD_ID);

    public static final RegistryObject<Block> TOON_CANVAS_CHECKER = BLOCKS.register("toon_canvas_checker",
            () -> new ToonCanvasBlock(canvasProps(MapColor.QUARTZ, 12)));
    public static final RegistryObject<Block> TOON_CANVAS_SKY = BLOCKS.register("toon_canvas_sky",
            () -> new ToonCanvasBlock(canvasProps(MapColor.COLOR_LIGHT_BLUE, 15)));
    public static final RegistryObject<Block> TOON_CANVAS_WALL = BLOCKS.register("toon_canvas_wall",
            () -> new ToonCanvasBlock(canvasProps(MapColor.SAND, 14)));
    public static final RegistryObject<Block> TOON_CANVAS_TRIM = BLOCKS.register("toon_canvas_trim",
            () -> new ToonCanvasBlock(canvasProps(MapColor.COLOR_BLUE, 15)));

    private static BlockBehaviour.Properties canvasProps(MapColor color, int light) {
        return BlockBehaviour.Properties.of()
                .mapColor(color)
                .strength(-1.0F, 3600000.0F)
                .sound(SoundType.WOOL)
                .lightLevel(s -> light)
                .noLootTable();
    }

    private ModBlocks() {}
}
