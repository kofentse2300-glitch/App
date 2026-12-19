package com.realballistics.network;

import com.realballistics.physics.BlockDentData;
import com.realballistics.physics.BlockDentManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncBlockDentPacket {
    private final BlockPos pos;
    private final BlockDentData data; // nullable = clear

    public SyncBlockDentPacket(BlockPos pos, BlockDentData data) {
        this.pos = pos;
        this.data = data;
    }

    public static void encode(SyncBlockDentPacket msg, FriendlyByteBuf buf) {
        buf.writeBlockPos(msg.pos);
        buf.writeBoolean(msg.data != null);
        if (msg.data != null) {
            msg.data.write(buf);
        }
    }

    public static SyncBlockDentPacket decode(FriendlyByteBuf buf) {
        BlockPos pos = buf.readBlockPos();
        boolean hasData = buf.readBoolean();
        BlockDentData data = hasData ? BlockDentData.read(buf) : null;
        return new SyncBlockDentPacket(pos, data);
    }

    public static void handle(SyncBlockDentPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> BlockDentManager.putClientDent(msg.pos, msg.data)));
        ctx.setPacketHandled(true);
    }
}
