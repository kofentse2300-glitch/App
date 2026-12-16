package com.ninjagomod.network;

import com.ninjagomod.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public class S2CPlayPlayerAnimPacket {
    private final UUID playerUuid;
    private final String animationName;
    private final int holdTicks;

    public S2CPlayPlayerAnimPacket(UUID playerUuid, String animationName, int holdTicks) {
        this.playerUuid = playerUuid;
        this.animationName = animationName;
        this.holdTicks = holdTicks;
    }

    public static void encode(S2CPlayPlayerAnimPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.playerUuid);
        buf.writeUtf(msg.animationName, 64);
        buf.writeInt(msg.holdTicks);
    }

    public static S2CPlayPlayerAnimPacket decode(FriendlyByteBuf buf) {
        return new S2CPlayPlayerAnimPacket(buf.readUUID(), buf.readUtf(64), buf.readInt());
    }

    public static void handle(S2CPlayPlayerAnimPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handlePlayAnim(msg.playerUuid, msg.animationName, msg.holdTicks));
        ctx.setPacketHandled(true);
    }
}
