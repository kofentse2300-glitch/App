package com.toonphysics.network;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncStudioConfigS2CPacket(CompoundTag studioTag) {
    public static void encode(SyncStudioConfigS2CPacket m, FriendlyByteBuf b) {
        b.writeNbt(m.studioTag);
    }

    public static SyncStudioConfigS2CPacket decode(FriendlyByteBuf b) {
        CompoundTag t = b.readAnySizeNbt();
        return new SyncStudioConfigS2CPacket(t == null ? new CompoundTag() : t);
    }

    public static void handle(SyncStudioConfigS2CPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                com.toonphysics.client.ClientPacketHandlers.handleStudioSync(msg)));
        ctx.get().setPacketHandled(true);
    }
}
