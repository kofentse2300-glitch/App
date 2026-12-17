package com.duomathhorror.network.packet;

import com.duomathhorror.client.gui.MathQuizScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record MathPromptS2CPacket(String prompt, int anger) {
    public static void encode(MathPromptS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.prompt);
        buf.writeInt(msg.anger);
    }

    public static MathPromptS2CPacket decode(FriendlyByteBuf buf) {
        return new MathPromptS2CPacket(buf.readUtf(), buf.readInt());
    }

    public static void handle(MathPromptS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                Minecraft.getInstance().setScreen(new MathQuizScreen(msg.prompt, msg.anger))));
        ctx.get().setPacketHandled(true);
    }
}
