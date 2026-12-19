package com.valentinemod.network;

import com.valentinemod.client.ClientPacketBridge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class S2CPlayAnimPacket {
    private final int entityId;
    private final String animName;
    private final int fadeTicks;

    public S2CPlayAnimPacket(int entityId, String animName, int fadeTicks) {
        this.entityId = entityId;
        this.animName = animName;
        this.fadeTicks = fadeTicks;
    }

    public static void encode(S2CPlayAnimPacket pkt, FriendlyByteBuf buf) {
        buf.writeInt(pkt.entityId);
        buf.writeUtf(pkt.animName, 64);
        buf.writeVarInt(pkt.fadeTicks);
    }

    public static S2CPlayAnimPacket decode(FriendlyByteBuf buf) {
        return new S2CPlayAnimPacket(buf.readInt(), buf.readUtf(64), buf.readVarInt());
    }

    public static void handle(S2CPlayAnimPacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientPacketBridge.playAnim(pkt.entityId, pkt.animName, pkt.fadeTicks)));
        ctx.setPacketHandled(true);
    }
}
