package com.duomathhorror.network;

import com.duomathhorror.DuoMathHorrorMod;
import com.duomathhorror.network.packet.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

public class ModNetworking {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DuoMathHorrorMod.MODID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    public static void register() {
        int id = 0;
        CHANNEL.registerMessage(id++, MathPromptS2CPacket.class, MathPromptS2CPacket::encode, MathPromptS2CPacket::decode, MathPromptS2CPacket::handle);
        CHANNEL.registerMessage(id++, SubmitAnswerC2SPacket.class, SubmitAnswerC2SPacket::encode, SubmitAnswerC2SPacket::decode, SubmitAnswerC2SPacket::handle);
        CHANNEL.registerMessage(id++, HorrorStateS2CPacket.class, HorrorStateS2CPacket::encode, HorrorStateS2CPacket::decode, HorrorStateS2CPacket::handle);
        CHANNEL.registerMessage(id++, TriggerPhaseC2SPacket.class, TriggerPhaseC2SPacket::encode, TriggerPhaseC2SPacket::decode, TriggerPhaseC2SPacket::handle);
        CHANNEL.registerMessage(id++, JumpscareS2CPacket.class, JumpscareS2CPacket::encode, JumpscareS2CPacket::decode, JumpscareS2CPacket::handle);
    }
}
