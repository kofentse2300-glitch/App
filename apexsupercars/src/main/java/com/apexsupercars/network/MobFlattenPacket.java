package com.apexsupercars.network;

import com.apexsupercars.client.FlattenedMobTracker;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record MobFlattenPacket(int entityId, int durationTicks) {
    public static void encode(MobFlattenPacket pkt, FriendlyByteBuf buf) {
        buf.writeInt(pkt.entityId);
        buf.writeInt(pkt.durationTicks);
    }

    public static MobFlattenPacket decode(FriendlyByteBuf buf) {
        return new MobFlattenPacket(buf.readInt(), buf.readInt());
    }

    public static void handle(MobFlattenPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> FlattenedMobTracker.flatten(pkt.entityId, pkt.durationTicks)));
        c.setPacketHandled(true);
    }
}
