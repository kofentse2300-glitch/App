package com.spatialmod.network;

import com.spatialmod.ability.Ability;
import com.spatialmod.ability.AbilityService;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class CastPacket {
    public final int ability;

    public CastPacket(int ability) {
        this.ability = ability;
    }

    public static void encode(CastPacket p, FriendlyByteBuf buf) {
        buf.writeVarInt(p.ability);
    }

    public static CastPacket decode(FriendlyByteBuf buf) {
        return new CastPacket(buf.readVarInt());
    }

    public static void handle(CastPacket p, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer sp = c.getSender();
            Ability a = Ability.byId(p.ability);
            // right click (CUT) is handled by the item itself, keys never trigger it
            if (sp != null && a != null && a != Ability.CUT) {
                AbilityService.cast(sp, a);
            }
        });
        c.setPacketHandled(true);
    }
}
