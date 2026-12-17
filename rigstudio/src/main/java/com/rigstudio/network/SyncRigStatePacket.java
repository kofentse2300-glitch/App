package com.rigstudio.network;

import com.rigstudio.client.ClientPacketHandlers;
import com.rigstudio.data.RigState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public final class SyncRigStatePacket {
    public final int entityId;
    public final RigState state;

    public SyncRigStatePacket(int entityId, RigState state) {
        this.entityId = entityId;
        this.state = state != null ? state.copy() : new RigState();
    }

    public static void encode(SyncRigStatePacket pkt, FriendlyByteBuf buf) {
        buf.writeVarInt(pkt.entityId);
        buf.writeNbt(pkt.state.toTag());
    }

    public static SyncRigStatePacket decode(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        CompoundTag tag = buf.readNbt();
        return new SyncRigStatePacket(id, RigState.fromTag(tag));
    }

    public static void handle(SyncRigStatePacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientPacketHandlers.handleSyncRigState(pkt.entityId, pkt.state)));
        ctx.setPacketHandled(true);
    }
}
