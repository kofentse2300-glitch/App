package com.devilfruitsmod.network;

import com.devilfruitsmod.client.ClientPacketBridge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CCutscenePacket(int targetFormIndex, int durationTicks, float baseYaw) {
    public static void encode(S2CCutscenePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.targetFormIndex);
        buf.writeVarInt(msg.durationTicks);
        buf.writeFloat(msg.baseYaw);
    }

    public static S2CCutscenePacket decode(FriendlyByteBuf buf) {
        return new S2CCutscenePacket(buf.readVarInt(), buf.readVarInt(), buf.readFloat());
    }

    public static void handle(S2CCutscenePacket msg, Supplier<NetworkEvent.Context> ctxSup) {
        NetworkEvent.Context ctx = ctxSup.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketBridge.onCutscene(msg)));
        ctx.setPacketHandled(true);
    }
}
