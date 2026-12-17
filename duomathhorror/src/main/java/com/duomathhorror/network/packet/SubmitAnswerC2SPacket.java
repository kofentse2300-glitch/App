package com.duomathhorror.network.packet;

import com.duomathhorror.server.LessonEventHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SubmitAnswerC2SPacket(int answer) {
    public static void encode(SubmitAnswerC2SPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.answer);
    }

    public static SubmitAnswerC2SPacket decode(FriendlyByteBuf buf) {
        return new SubmitAnswerC2SPacket(buf.readInt());
    }

    public static void handle(SubmitAnswerC2SPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer player = ctx.get().getSender();
            if (player != null) {
                LessonEventHandler.handleAnswer(player, msg.answer);
            }
        });
        ctx.get().setPacketHandled(true);
    }
}
