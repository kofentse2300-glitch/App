package com.grandlinefruits.network;

import com.grandlinefruits.client.ClientPacketHandlers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncDevilFruitPacket(CompoundTag nbt, String animName, String cutsceneFormId, String cameraProfileName) {
    public static void encode(SyncDevilFruitPacket msg, FriendlyByteBuf buf) {
        buf.writeNbt(msg.nbt);
        buf.writeUtf(msg.animName);
        buf.writeUtf(msg.cutsceneFormId);
        buf.writeUtf(msg.cameraProfileName);
    }

    public static SyncDevilFruitPacket decode(FriendlyByteBuf buf) {
        return new SyncDevilFruitPacket(buf.readNbt(), buf.readUtf(), buf.readUtf(), buf.readUtf());
    }

    public static void handle(SyncDevilFruitPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                () -> () -> ClientPacketHandlers.handleSync(msg)));
        ctx.get().setPacketHandled(true);
    }
}
