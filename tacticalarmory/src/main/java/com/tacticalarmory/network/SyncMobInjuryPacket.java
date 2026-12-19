package com.tacticalarmory.network;

import com.tacticalarmory.injury.ClientInjuryCache;
import com.tacticalarmory.injury.MobInjuryState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncMobInjuryPacket {
    private final int entityId;
    private final CompoundTag data;

    public SyncMobInjuryPacket(int entityId, CompoundTag data) {
        this.entityId = entityId;
        this.data = data;
    }

    public static void encode(SyncMobInjuryPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeNbt(msg.data);
    }

    public static SyncMobInjuryPacket decode(FriendlyByteBuf buf) {
        return new SyncMobInjuryPacket(buf.readVarInt(), buf.readNbt());
    }

    public static void handle(SyncMobInjuryPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            if (msg.data != null) {
                MobInjuryState st = new MobInjuryState();
                st.load(msg.data);
                ClientInjuryCache.put(msg.entityId, st);
            }
        }));
        ctx.setPacketHandled(true);
    }
}
