package com.abyssalvoyage.network;

import com.abyssalvoyage.client.ClientFishingState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record FishingStatePacket(boolean active, float progress, float tension, String fishName, String rarityLabel, int color, int timeLeftTicks) {
    public static void encode(FishingStatePacket p, FriendlyByteBuf buf) {
        buf.writeBoolean(p.active);
        buf.writeFloat(p.progress);
        buf.writeFloat(p.tension);
        buf.writeUtf(p.fishName, 64);
        buf.writeUtf(p.rarityLabel, 32);
        buf.writeInt(p.color);
        buf.writeInt(p.timeLeftTicks);
    }

    public static FishingStatePacket decode(FriendlyByteBuf buf) {
        return new FishingStatePacket(buf.readBoolean(), buf.readFloat(), buf.readFloat(),
                buf.readUtf(64), buf.readUtf(32), buf.readInt(), buf.readInt());
    }

    public static void handle(FishingStatePacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientFishingState.update(pkt)));
        ctx.get().setPacketHandled(true);
    }
}
