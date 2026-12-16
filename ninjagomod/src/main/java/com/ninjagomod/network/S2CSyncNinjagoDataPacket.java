package com.ninjagomod.network;

import com.ninjagomod.client.ClientPacketHandler;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.UUID;
import java.util.function.Supplier;

public class S2CSyncNinjagoDataPacket {
    private final UUID playerUuid;
    private final CompoundTag dataTag;

    public S2CSyncNinjagoDataPacket(UUID playerUuid, CompoundTag dataTag) {
        this.playerUuid = playerUuid;
        this.dataTag = dataTag;
    }

    public static void encode(S2CSyncNinjagoDataPacket msg, FriendlyByteBuf buf) {
        buf.writeUUID(msg.playerUuid);
        buf.writeNbt(msg.dataTag);
    }

    public static S2CSyncNinjagoDataPacket decode(FriendlyByteBuf buf) {
        return new S2CSyncNinjagoDataPacket(buf.readUUID(), buf.readNbt());
    }

    public static void handle(S2CSyncNinjagoDataPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleSyncData(msg.playerUuid, msg.dataTag));
        ctx.setPacketHandled(true);
    }
}
