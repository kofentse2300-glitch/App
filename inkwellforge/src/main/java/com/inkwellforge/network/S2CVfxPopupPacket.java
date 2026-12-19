package com.inkwellforge.network;

import com.inkwellforge.client.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CVfxPopupPacket(String text, int colorHex, int durationTicks) {
    public static void encode(S2CVfxPopupPacket p, FriendlyByteBuf buf) {
        buf.writeUtf(p.text);
        buf.writeInt(p.colorHex);
        buf.writeVarInt(p.durationTicks);
    }

    public static S2CVfxPopupPacket decode(FriendlyByteBuf buf) {
        return new S2CVfxPopupPacket(buf.readUtf(), buf.readInt(), buf.readVarInt());
    }

    public static void handle(S2CVfxPopupPacket p, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handlePopup(p)));
        ctx.setPacketHandled(true);
    }
}
