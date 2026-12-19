package com.tacticalarmory.client;

import com.tacticalarmory.destruction.BlockDentRecord;
import com.tacticalarmory.destruction.ClientDentCache;
import com.tacticalarmory.gun.GunSpec;
import com.tacticalarmory.injury.ClientInjuryCache;
import com.tacticalarmory.injury.MobInjuryState;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.phys.Vec3;

public final class ClientPacketHandlers {
    public static void handleShotFx(int shooterId, int specOrdinal, Vec3 start, Vec3 end, boolean hitEntity, int hitZoneOrdinal) {
        GunSpec[] specs = GunSpec.values();
        GunSpec spec = (specOrdinal >= 0 && specOrdinal < specs.length) ? specs[specOrdinal] : GunSpec.M4A1;
        ClientEvents.onShotFx(shooterId, spec, start, end, hitEntity, hitZoneOrdinal);
    }

    public static void handleMobInjury(int entityId, CompoundTag data) {
        if (data == null) return;
        MobInjuryState st = new MobInjuryState();
        st.load(data);
        ClientInjuryCache.put(entityId, st);
    }

    public static void handleBlockDent(BlockPos pos, CompoundTag data, boolean remove) {
        if (remove || data == null) {
            ClientDentCache.remove(pos);
        } else {
            ClientDentCache.put(pos, BlockDentRecord.load(data));
        }
    }

    private ClientPacketHandlers() {}
}
