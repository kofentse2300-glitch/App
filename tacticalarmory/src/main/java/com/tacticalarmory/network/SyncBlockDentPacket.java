package com.tacticalarmory.network;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncBlockDentPacket {
    private final BlockPos pos;
    private final CompoundTag data;
    private final boolean remove;

    public SyncBlockDentPacket(BlockPos pos, CompoundTag data, boolean remove) {
        this.pos = pos;
        this.data = data;
        this.remove = remove;
    }

    public static void encode(SyncBlockDentPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeBoolean(msg.remove);
        buf.writeNbt(msg.data);
    }

    public static SyncBlockDentPacket decode(FriendlyByteBuf buf) {
        return new SyncBlockDentPacket(buf.readBlockPos(), buf.readNbt(), buf.readBoolean());
    }

    public static void handle(SyncBlockDentPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.tacticalarmory.client.ClientPacketHandlers.handleBlockDent(msg.pos, msg.data, msg.remove)));
        ctx.setPacketHandled(true);
    }
}
