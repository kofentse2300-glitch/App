package com.portalgun.network;

import com.portalgun.client.ClientPacketHandlers;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record S2CPortalGunAnimPacket(int animId) {
    public static final int ANIM_IDLE = 0;
    public static final int ANIM_FIRE_BLUE = 1;
    public static final int ANIM_FIRE_ORANGE = 2;
    public static final int ANIM_RELOAD = 3;

    public static void encode(S2CPortalGunAnimPacket msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.animId);
    }

    public static S2CPortalGunAnimPacket decode(FriendlyByteBuf buf) {
        return new S2CPortalGunAnimPacket(buf.readByte());
    }

    public static void handle(S2CPortalGunAnimPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
            DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandlers.handleGunAnim(msg))
        );
        ctx.get().setPacketHandled(true);
    }
}
