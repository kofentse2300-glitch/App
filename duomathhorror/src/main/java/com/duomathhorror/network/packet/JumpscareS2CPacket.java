package com.duomathhorror.network.packet;

import com.duomathhorror.client.gui.DuolingoHorrorHudOverlay;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record JumpscareS2CPacket(int ticks) {
    public static void encode(JumpscareS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.ticks);
    }

    public static JumpscareS2CPacket decode(FriendlyByteBuf buf) {
        return new JumpscareS2CPacket(buf.readInt());
    }

    public static void handle(JumpscareS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                DuolingoHorrorHudOverlay.triggerJumpscare(msg.ticks)));
        ctx.get().setPacketHandled(true);
    }
}
