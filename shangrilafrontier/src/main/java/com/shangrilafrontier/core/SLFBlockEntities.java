package com.shangrilafrontier.core;

import com.shangrilafrontier.ShangriLaFrontierMod;
import com.shangrilafrontier.block.CurvedTreeBlockEntity;
import com.shangrilafrontier.block.LandmarkBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class SLFBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
        DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, ShangriLaFrontierMod.MOD_ID);

    public static final RegistryObject<BlockEntityType<CurvedTreeBlockEntity>> CURVED_TREE =
        BLOCK_ENTITIES.register("curved_tree", () -> BlockEntityType.Builder.of(
            CurvedTreeBlockEntity::new,
            SLFBlocks.VORPAL_GREAT_TREE.get(),
            SLFBlocks.SAKURA_CLAY_TREE.get(),
            SLFBlocks.RAMPANT_CANOPY_TREE.get()
        ).build(null));

    public static final RegistryObject<BlockEntityType<LandmarkBlockEntity>> LANDMARK =
        BLOCK_ENTITIES.register("landmark", () -> BlockEntityType.Builder.of(
            LandmarkBlockEntity::new,
            SLFBlocks.LANDMARK_FIRSTIA.get(),
            SLFBlocks.LANDMARK_SECONDIL.get(),
            SLFBlocks.LANDMARK_THIRDREMA.get(),
            SLFBlocks.LANDMARK_RABITUZA.get(),
            SLFBlocks.LANDMARK_GRAVEYARD.get()
        ).build(null));

    private SLFBlockEntities() {}
}
