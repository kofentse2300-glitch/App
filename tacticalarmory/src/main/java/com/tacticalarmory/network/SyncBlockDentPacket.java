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
        this.data = data != null ? data : new CompoundTag();
        this.remove = remove;
    }

    public BlockPos getPos() { return pos; }
    public CompoundTag getData() { return data; }
    public boolean isRemove() { return remove; }

    public static void encode(SyncBlockDentPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeBoolean(msg.remove);
        buf.writeNbt(msg.data != null ? msg.data : new CompoundTag());
    }

    public static SyncBlockDentPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        boolean remove = buf.readBoolean();
        CompoundTag data = buf.readNbt();
        return new SyncBlockDentPacket(pos, data != null ? data : new CompoundTag(), remove);
    }

    public static void handle(SyncBlockDentPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.tacticalarmory.client.ClientPacketHandlers.handleBlockDent(msg.pos, msg.data, msg.remove)));
        ctx.setPacketHandled(true);
    }
}
