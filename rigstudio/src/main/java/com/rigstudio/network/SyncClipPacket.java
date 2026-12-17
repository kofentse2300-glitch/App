package com.rigstudio.network;

import com.rigstudio.RigStudioServerEvents;
import com.rigstudio.client.ClientPacketHandlers;
import com.rigstudio.data.AnimationClip;
import com.rigstudio.data.AnimationSerializer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.LogicalSide;
import net.minecraftforge.network.NetworkEvent;

import java.nio.charset.StandardCharsets;
import java.util.function.Supplier;

/**
 * Bidirectional animation clip sync (C2S upload -> server caches & validates -> S2C broadcast to all).
 * Strictly bounded by MAX_SYNC_BYTES (128 KB).
 */
public final class SyncClipPacket {
    public final String clipName;
    public final String clipJson;

    public SyncClipPacket(String clipName, String clipJson) {
        this.clipName = AnimationClip.sanitizeName(clipName);
        this.clipJson = clipJson != null ? clipJson : "";
    }

    public static void encode(SyncClipPacket pkt, FriendlyByteBuf buf) {
        buf.writeUtf(pkt.clipName, 64);
        buf.writeUtf(pkt.clipJson, AnimationSerializer.MAX_SYNC_BYTES);
    }

    public static SyncClipPacket decode(FriendlyByteBuf buf) {
        String name = buf.readUtf(64);
        String json = buf.readUtf(AnimationSerializer.MAX_SYNC_BYTES);
        return new SyncClipPacket(name, json);
    }

    public static void handle(SyncClipPacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            if (ctx.getDirection().getReceptionSide() == LogicalSide.SERVER) {
                ServerPlayer sender = ctx.getSender();
                if (sender == null) {
                    return;
                }
                if (pkt.clipJson.getBytes(StandardCharsets.UTF_8).length > AnimationSerializer.MAX_SYNC_BYTES) {
                    return;
                }
                try {
                    AnimationClip validated = AnimationSerializer.fromJson(pkt.clipJson);
                    String canonical = AnimationSerializer.toJson(validated, false);
                    RigStudioServerEvents.cacheSyncedClip(validated.name, canonical);
                    RigNetwork.sendToAll(new SyncClipPacket(validated.name, canonical));
                } catch (Exception ignored) {
                }
            } else {
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> ClientPacketHandlers.handleSyncClip(pkt.clipName, pkt.clipJson));
            }
        });
        ctx.setPacketHandled(true);
    }
}
