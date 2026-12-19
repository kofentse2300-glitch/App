package com.inkwellforge.block;

import com.inkwellforge.core.BossType;
import com.inkwellforge.registry.InkwellBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

public class BossSignBlockEntity extends BlockEntity {
    private String bossId = "";

    public BossSignBlockEntity(BlockPos pos, BlockState state) {
        super(InkwellBlockEntities.BOSS_SIGN.get(), pos, state);
        if (state.getBlock() instanceof BossSignBlock bsb) {
            this.bossId = bsb.getBossType().getId();
        }
    }

    public BossSignBlockEntity(BlockPos pos, BlockState state, @Nullable BossType bossType) {
        super(InkwellBlockEntities.BOSS_SIGN.get(), pos, state);
        this.bossId = bossType == null ? "exit" : bossType.getId();
    }

    public String getBossId() {
        return bossId;
    }

    @Override
    protected void saveAdditional(CompoundTag tag) {
        super.saveAdditional(tag);
        tag.putString("BossId", bossId);
    }

    @Override
    public void load(CompoundTag tag) {
        super.load(tag);
        if (tag.contains("BossId")) {
            bossId = tag.getString("BossId");
        }
    }
}
