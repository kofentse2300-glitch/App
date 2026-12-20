package com.jujutsukaisen.network.packet;

import com.jujutsukaisen.client.ClientPacketHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncJujutsuDataS2CPacket {
    private final int entityId;
    private final CompoundTag dataTag;

    public SyncJujutsuDataS2CPacket(int entityId, CompoundTag dataTag) {
        this.entityId = entityId;
        this.dataTag = dataTag == null ? new CompoundTag() : dataTag;
    }

    public int getEntityId() {
        return entityId;
    }

    public CompoundTag getDataTag() {
        return dataTag;
    }

    public static void encode(SyncJujutsuDataS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeNbt(msg.dataTag);
    }

    public static SyncJujutsuDataS2CPacket decode(FriendlyByteBuf buf) {
        int entityId = buf.readVarInt();
        CompoundTag tag = buf.readNbt();
        return new SyncJujutsuDataS2CPacket(entityId, tag);
    }

    public static void handle(SyncJujutsuDataS2CPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleSync(msg)));
        ctx.setPacketHandled(true);
    }
}
