package com.duomathhorror.network.packet;

import com.duomathhorror.client.gui.DuolingoHorrorHudOverlay;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record HorrorStateS2CPacket(int correctStreak, int wrongStreak, int anger, int hideTicks, int huntTicks) {
    public static void encode(HorrorStateS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.correctStreak);
        buf.writeInt(msg.wrongStreak);
        buf.writeInt(msg.anger);
        buf.writeInt(msg.hideTicks);
        buf.writeInt(msg.huntTicks);
    }

    public static HorrorStateS2CPacket decode(FriendlyByteBuf buf) {
        return new HorrorStateS2CPacket(buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt(), buf.readInt());
    }

    public static void handle(HorrorStateS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                DuolingoHorrorHudOverlay.updateState(msg.correctStreak, msg.wrongStreak, msg.anger, msg.hideTicks, msg.huntTicks)));
        ctx.get().setPacketHandled(true);
    }
}
