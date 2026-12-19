package com.yonkofruits.network;

import com.yonkofruits.client.YonkoClientEvents;
import com.yonkofruits.client.YonkoVfxClient;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record VfxBurstPacket(
        double x,
        double y,
        double z,
        int primaryColor,
        int secondaryColor,
        float radius,
        int durationTicks,
        String effectId,
        String bannerText
) {
    public static void encode(VfxBurstPacket msg, FriendlyByteBuf buf) {
        buf.writeDouble(msg.x);
        buf.writeDouble(msg.y);
        buf.writeDouble(msg.z);
        buf.writeInt(msg.primaryColor);
        buf.writeInt(msg.secondaryColor);
        buf.writeFloat(msg.radius);
        buf.writeVarInt(msg.durationTicks);
        buf.writeUtf(msg.effectId);
        buf.writeUtf(msg.bannerText);
    }

    public static VfxBurstPacket decode(FriendlyByteBuf buf) {
        return new VfxBurstPacket(
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readInt(),
                buf.readInt(),
                buf.readFloat(),
                buf.readVarInt(),
                buf.readUtf(),
                buf.readUtf()
        );
    }

    public static void handle(VfxBurstPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            YonkoVfxClient.spawnBurst(msg.x, msg.y, msg.z, msg.primaryColor, msg.secondaryColor, msg.radius, msg.effectId);
            if (msg.bannerText != null && !msg.bannerText.isEmpty()) {
                YonkoClientEvents.triggerCinematicBanner(msg.bannerText, msg.primaryColor, Math.min(45, msg.durationTicks + 12));
            }
        }));
        ctx.get().setPacketHandled(true);
    }
}
