package com.spatialmod.network;

import com.spatialmod.client.ClientState;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class CooldownPacket {
    public final int ability;
    public final int ticks;

    public CooldownPacket(int ability, int ticks) {
        this.ability = ability;
        this.ticks = ticks;
    }

    public static void encode(CooldownPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.ability);
        buf.writeVarInt(p.ticks);
    }

    public static CooldownPacket decode(FriendlyByteBuf buf) {
        return new CooldownPacket(buf.readVarInt(), buf.readVarInt());
    }

    public static void handle(CooldownPacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientState.setCooldown(p.ability, p.ticks)));
        c.setPacketHandled(true);
    }
}
