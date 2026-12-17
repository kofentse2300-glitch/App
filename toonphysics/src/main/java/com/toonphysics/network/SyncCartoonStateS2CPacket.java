package com.toonphysics.network;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncCartoonStateS2CPacket(
        int entityId,
        float scaleY,
        float scaleYVel,
        int coyoteTicks,
        int coyoteGulpTicks,
        int squashedTicks,
        int selfSquashTicks,
        int wheelSpinTicks,
        int malletPopTicks,
        int malletSlamTicks,
        int rugPullTicks,
        int pocketModeOrdinal
) {
    public static void encode(SyncCartoonStateS2CPacket m, FriendlyByteBuf b) {
        b.writeVarInt(m.entityId);
        b.writeFloat(m.scaleY);
        b.writeFloat(m.scaleYVel);
        b.writeVarInt(m.coyoteTicks);
        b.writeVarInt(m.coyoteGulpTicks);
        b.writeVarInt(m.squashedTicks);
        b.writeVarInt(m.selfSquashTicks);
        b.writeVarInt(m.wheelSpinTicks);
        b.writeVarInt(m.malletPopTicks);
        b.writeVarInt(m.malletSlamTicks);
        b.writeVarInt(m.rugPullTicks);
        b.writeVarInt(m.pocketModeOrdinal);
    }

    public static SyncCartoonStateS2CPacket decode(FriendlyByteBuf b) {
        return new SyncCartoonStateS2CPacket(
                b.readVarInt(), b.readFloat(), b.readFloat(),
                b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(),
                b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt(), b.readVarInt()
        );
    }

    public static void handle(SyncCartoonStateS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.toonphysics.client.ClientPacketHandlers.handleStateSync(msg)));
        ctx.get().setPacketHandled(true);
    }
}
