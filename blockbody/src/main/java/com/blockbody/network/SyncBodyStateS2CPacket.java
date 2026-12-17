package com.blockbody.network;

import com.blockbody.body.BodyAccess;
import net.minecraft.client.Minecraft;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public final class SyncBodyStateS2CPacket {
    private final int entityId;
    private final CompoundTag tag;

    public SyncBodyStateS2CPacket(int entityId, CompoundTag tag) {
        this.entityId = entityId;
        this.tag = tag;
    }

    public static void encode(SyncBodyStateS2CPacket pkt, FriendlyByteBuf buf) {
        buf.writeVarInt(pkt.entityId);
        buf.writeNbt(pkt.tag);
    }

    public static SyncBodyStateS2CPacket decode(FriendlyByteBuf buf) {
        return new SyncBodyStateS2CPacket(buf.readVarInt(), buf.readNbt());
    }

    public static void handle(SyncBodyStateS2CPacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> applyClient(pkt)));
        ctx.setPacketHandled(true);
    }

    private static void applyClient(SyncBodyStateS2CPacket pkt) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(pkt.entityId);
        if (e instanceof Player p) {
            BodyAccess.get(p).load(pkt.tag);
            p.refreshDimensions();
        }
    }
}
