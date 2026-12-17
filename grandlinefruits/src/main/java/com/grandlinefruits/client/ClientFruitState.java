package com.grandlinefruits.client;

import com.grandlinefruits.ability.GearForm;
import com.grandlinefruits.capability.DevilFruitData;
import net.minecraft.nbt.CompoundTag;

public final class ClientFruitState {
    private static final DevilFruitData LOCAL_DATA = new DevilFruitData();
    private static boolean hatIdleActive = false;
    private static int idleStandTicks = 0;

    private ClientFruitState() {}

    public static DevilFruitData get() {
        return LOCAL_DATA;
    }

    public static void updateFromNbt(CompoundTag tag) {
        if (tag != null) {
            LOCAL_DATA.loadNbt(tag);
        }
    }

    public static boolean isHatIdleActive() { return hatIdleActive; }
    public static void setHatIdleActive(boolean active) { hatIdleActive = active; }

    public static int getIdleStandTicks() { return idleStandTicks; }
    public static void setIdleStandTicks(int ticks) { idleStandTicks = ticks; }

    public static void reset() {
        LOCAL_DATA.loadNbt(new CompoundTag());
        hatIdleActive = false;
        idleStandTicks = 0;
    }
}
