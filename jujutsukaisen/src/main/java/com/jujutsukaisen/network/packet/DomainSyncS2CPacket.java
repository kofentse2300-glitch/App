package com.jujutsukaisen.network.packet;

import com.jujutsukaisen.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Syncs an active Domain Expansion interior (or shatter/removal) to clients for custom sky/atmosphere,
 * event horizon rings, and Domain Clash barrier wall rendering.
 */
public class DomainSyncS2CPacket {
    private final int ownerId;
    private final int domainTypeId;
    private final double centerX;
    private final double centerY;
    private final double centerZ;
    private final float radius;
    private final int elapsedTicks;
    private final int maxTicks;
    private final boolean clashing;
    private final int clashPartnerId;
    private final float clashBalance;
    private final boolean remove;

    public DomainSyncS2CPacket(int ownerId, int domainTypeId, double centerX, double centerY, double centerZ,
                              float radius, int elapsedTicks, int maxTicks,
                              boolean clashing, int clashPartnerId, float clashBalance, boolean remove) {
        this.ownerId = ownerId;
        this.domainTypeId = domainTypeId;
        this.centerX = centerX;
        this.centerY = centerY;
        this.centerZ = centerZ;
        this.radius = radius;
        this.elapsedTicks = elapsedTicks;
        this.maxTicks = maxTicks;
        this.clashing = clashing;
        this.clashPartnerId = clashPartnerId;
        this.clashBalance = clashBalance;
        this.remove = remove;
    }

    public static DomainSyncS2CPacket removed(int ownerId) {
        return new DomainSyncS2CPacket(ownerId, 0, 0, 0, 0, 0, 0, 0, false, -1, 0, true);
    }

    public int getOwnerId() { return ownerId; }
    public int getDomainTypeId() { return domainTypeId; }
    public double getCenterX() { return centerX; }
    public double getCenterY() { return centerY; }
    public double getCenterZ() { return centerZ; }
    public float getRadius() { return radius; }
    public int getElapsedTicks() { return elapsedTicks; }
    public int getMaxTicks() { return maxTicks; }
    public boolean isClashing() { return clashing; }
    public int getClashPartnerId() { return clashPartnerId; }
    public float getClashBalance() { return clashBalance; }
    public boolean isRemove() { return remove; }

    public static void encode(DomainSyncS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.ownerId);
        buf.writeVarInt(msg.domainTypeId);
        buf.writeDouble(msg.centerX);
        buf.writeDouble(msg.centerY);
        buf.writeDouble(msg.centerZ);
        buf.writeFloat(msg.radius);
        buf.writeVarInt(msg.elapsedTicks);
        buf.writeVarInt(msg.maxTicks);
        buf.writeBoolean(msg.clashing);
        buf.writeVarInt(msg.clashPartnerId);
        buf.writeFloat(msg.clashBalance);
        buf.writeBoolean(msg.remove);
    }

    public static DomainSyncS2CPacket decode(FriendlyByteBuf buf) {
        return new DomainSyncS2CPacket(
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readFloat(),
                buf.readVarInt(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readVarInt(),
                buf.readFloat(),
                buf.readBoolean()
        );
    }

    public static void handle(DomainSyncS2CPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleDomainSync(msg)));
        ctx.setPacketHandled(true);
    }
}
