package com.tacticalarmory.network;

import com.tacticalarmory.destruction.BlockDentRecord;
import com.tacticalarmory.destruction.ClientDentCache;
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
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            if (msg.remove || msg.data == null) {
                ClientDentCache.remove(msg.pos);
            } else {
                ClientDentCache.put(msg.pos, BlockDentRecord.load(msg.data));
            }
        }));
        ctx.setPacketHandled(true);
    }
}
