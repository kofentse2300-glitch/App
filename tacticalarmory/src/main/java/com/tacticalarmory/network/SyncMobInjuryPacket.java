package com.tacticalarmory.network;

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
        this.data = data != null ? data : new CompoundTag();
    }

    public int getEntityId() { return entityId; }
    public CompoundTag getData() { return data; }

    public static void encode(SyncMobInjuryPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeNbt(msg.data != null ? msg.data : new CompoundTag());
    }

    public static SyncMobInjuryPacket decode(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        CompoundTag data = buf.readNbt();
        return new SyncMobInjuryPacket(id, data != null ? data : new CompoundTag());
    }

    public static void handle(SyncMobInjuryPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.tacticalarmory.client.ClientPacketHandlers.handleMobInjury(msg.entityId, msg.data)));
        ctx.setPacketHandled(true);
    }
}
