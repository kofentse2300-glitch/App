package com.yonkofruits.capability;

import com.yonkofruits.core.FruitType;
import com.yonkofruits.core.YonkoState;
import net.minecraft.nbt.CompoundTag;

public class YonkoDataImpl implements IYonkoData {
    private final YonkoState state = new YonkoState();

    @Override
    public YonkoState state() {
        return state;
    }

    @Override
    public CompoundTag saveNbt() {
        CompoundTag tag = new CompoundTag();
        tag.putString("Fruit", state.getFruit().getId());
        tag.putInt("Form", state.getFormIndex());
        tag.putBoolean("Flight", state.isFlightActive());
        tag.putFloat("Energy", state.getEnergy());
        tag.putIntArray("Cooldowns", state.getCooldownsCopy());
        tag.putInt("ShieldTicks", state.getShieldTicks());
        tag.putInt("TransformInvuln", state.getTransformInvulnTicks());
        return tag;
    }

    @Override
    public void loadNbt(CompoundTag tag) {
        if (tag == null) return;
        state.setFruit(FruitType.byId(tag.getString("Fruit")));
        state.setFormIndex(tag.getInt("Form"));
        state.setFlightActive(tag.getBoolean("Flight"));
        if (tag.contains("Energy")) {
            state.setEnergy(tag.getFloat("Energy"));
        }
        if (tag.contains("Cooldowns")) {
            state.setCooldowns(tag.getIntArray("Cooldowns"));
        }
        state.setShieldTicks(tag.getInt("ShieldTicks"));
        state.setTransformInvulnTicks(tag.getInt("TransformInvuln"));
    }
}
