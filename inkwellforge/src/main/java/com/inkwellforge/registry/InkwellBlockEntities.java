package com.inkwellforge.registry;

import com.inkwellforge.InkwellForgeMod;
import com.inkwellforge.block.BossSignBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class InkwellBlockEntities {
    public static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(ForgeRegistries.BLOCK_ENTITY_TYPES, InkwellForgeMod.MOD_ID);

    public static final RegistryObject<BlockEntityType<BossSignBlockEntity>> BOSS_SIGN =
            BLOCK_ENTITIES.register("boss_sign", () -> BlockEntityType.Builder.of(
                    BossSignBlockEntity::new,
                    InkwellBlocks.BARON_ROOT_SIGN.get(),
                    InkwellBlocks.BRASS_AUTOMATON_SIGN.get(),
                    InkwellBlocks.KING_ROLLER_SIGN.get(),
                    InkwellBlocks.ARENA_EXIT_SIGN.get()
            ).build(null));

    private InkwellBlockEntities() {}
}
