package com.inkwellforge.network;

import com.inkwellforge.client.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CPlayerAnimPacket(int entityId, String animName, int fadeTicks) {
    public static void encode(S2CPlayerAnimPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.entityId);
        buf.writeUtf(p.animName);
        buf.writeVarInt(p.fadeTicks);
    }

    public static S2CPlayerAnimPacket decode(FriendlyByteBuf buf) {
        return new S2CPlayerAnimPacket(buf.readVarInt(), buf.readUtf(), buf.readVarInt());
    }

    public static void handle(S2CPlayerAnimPacket p, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handlePlayerAnim(p)));
        ctx.setPacketHandled(true);
    }
}
