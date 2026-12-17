package com.duomathhorror.network.packet;

import com.duomathhorror.server.LessonEventHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record TriggerPhaseC2SPacket(int phaseId) {
    public static void encode(TriggerPhaseC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.phaseId);
    }

    public static TriggerPhaseC2SPacket decode(FriendlyByteBuf buf) {
        return new TriggerPhaseC2SPacket(buf.readInt());
    }

    public static void handle(TriggerPhaseC2SPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                LessonEventHandler.triggerPhaseFromBook(player, msg.phaseId);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
