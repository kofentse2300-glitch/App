package com.devilfruitsmod.network;

import com.devilfruitsmod.client.ClientPacketBridge;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public record S2CSyncStatePacket(
        int entityId,
        boolean hasFruit,
        int formIndex,
        int gigantTicks,
        int comboStep,
        int comboCooldownTicks,
        Map<String, Integer> cooldowns
) {
    public static void encode(S2CSyncStatePacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeBoolean(msg.hasFruit);
        buf.writeVarInt(msg.formIndex);
        buf.writeVarInt(msg.gigantTicks);
        buf.writeVarInt(msg.comboStep);
        buf.writeVarInt(msg.comboCooldownTicks);
        buf.writeVarInt(msg.cooldowns.size());
        for (Map.Entry<String, Integer> e : msg.cooldowns.entrySet()) {
            buf.writeUtf(e.getKey(), 40);
            buf.writeVarInt(e.getValue());
        }
    }

    public static S2CSyncStatePacket decode(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        boolean has = buf.readBoolean();
        int form = buf.readVarInt();
        int gigant = buf.readVarInt();
        int combo = buf.readVarInt();
        int comboCd = buf.readVarInt();
        int sz = Math.min(64, buf.readVarInt());
        Map<String, Integer> cds = new HashMap<>(sz);
        for (int i = 0; i < sz; i++) {
            cds.put(buf.readUtf(40), buf.readVarInt());
        }
        return new S2CSyncStatePacket(id, has, form, gigant, combo, comboCd, cds);
    }

    public static void handle(S2CSyncStatePacket msg, Supplier<NetworkEvent.Context> ctxSup) {
        NetworkEvent.Context ctx = ctxSup.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketBridge.onSyncState(msg)));
        ctx.setPacketHandled(true);
    }
}
