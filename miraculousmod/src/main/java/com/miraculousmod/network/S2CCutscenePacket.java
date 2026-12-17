package com.miraculousmod.network;

import com.miraculousmod.client.ClientState;
import com.miraculousmod.core.MiraculousType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CCutscenePacket(int typeOrdinal, int totalTicks, boolean detransforming, String bannerText) {
    public static void encode(S2CCutscenePacket m, FriendlyByteBuf b) {
        b.writeByte(m.typeOrdinal);
        b.writeVarInt(m.totalTicks);
        b.writeBoolean(m.detransforming);
        b.writeUtf(m.bannerText, 96);
    }

    public static S2CCutscenePacket decode(FriendlyByteBuf b) {
        return new S2CCutscenePacket(b.readByte(), b.readVarInt(), b.readBoolean(), b.readUtf(96));
    }

    public static void handle(S2CCutscenePacket m, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
            ClientState.startCutscene(MiraculousType.byOrdinal(m.typeOrdinal), m.totalTicks, m.detransforming, m.bannerText)));
        ctx.get().setPacketHandled(true);
    }
}
