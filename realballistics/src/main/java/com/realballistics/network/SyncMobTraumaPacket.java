package com.realballistics.network;

import com.realballistics.trauma.MobTraumaData;
import com.realballistics.trauma.MobTraumaManager;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncMobTraumaPacket {
    private final int entityId;
    private final MobTraumaData data;

    public SyncMobTraumaPacket(int entityId, MobTraumaData data) {
        this.entityId = entityId;
        this.data = data;
    }

    public static void encode(SyncMobTraumaPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        msg.data.write(buf);
    }

    public static SyncMobTraumaPacket decode(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        MobTraumaData data = new MobTraumaData();
        data.read(buf);
        return new SyncMobTraumaPacket(id, data);
    }

    public static void handle(SyncMobTraumaPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> MobTraumaManager.putClient(msg.entityId, msg.data)));
        ctx.setPacketHandled(true);
    }
}
