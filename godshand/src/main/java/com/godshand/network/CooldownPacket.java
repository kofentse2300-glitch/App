package com.godshand.network;

import com.godshand.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class CooldownPacket {
    private final int abilityId;
    private final int durationTicks;

    public CooldownPacket(int abilityId, int durationTicks) {
        this.abilityId = abilityId;
        this.durationTicks = durationTicks;
    }

    public static void encode(CooldownPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.abilityId);
        buf.writeVarInt(msg.durationTicks);
    }

    public static CooldownPacket decode(FriendlyByteBuf buf) {
        return new CooldownPacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(CooldownPacket msg, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context context = ctx.get();
        context.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientPacketHandler.handleCooldown(msg.abilityId, msg.durationTicks)));
        context.setPacketHandled(true);
    }
}
