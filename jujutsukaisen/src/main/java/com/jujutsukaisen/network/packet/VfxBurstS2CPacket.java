package com.jujutsukaisen.network.packet;

import com.jujutsukaisen.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Triggers custom procedural 3D VFX bursts (lightning arcs, shockwave rings, ribbon slash arcs)
 * on clients without spawning any vanilla Minecraft ParticleTypes.
 */
public class VfxBurstS2CPacket {
    public enum BurstType {
        LIGHTNING_ARC,
        SHOCKWAVE_RING,
        SLASH_RIBBON,
        BLACK_FLASH_CRACK
    }

    private final BurstType type;
    private final double x;
    private final double y;
    private final double z;
    private final double dx;
    private final double dy;
    private final double dz;
    private final float scale;
    private final int durationTicks;
    private final int primaryColor;
    private final int coreColor;

    public VfxBurstS2CPacket(BurstType type, double x, double y, double z,
                             double dx, double dy, double dz,
                             float scale, int durationTicks, int primaryColor, int coreColor) {
        this.type = type;
        this.x = x;
        this.y = y;
        this.z = z;
        this.dx = dx;
        this.dy = dy;
        this.dz = dz;
        this.scale = scale;
        this.durationTicks = durationTicks;
        this.primaryColor = primaryColor;
        this.coreColor = coreColor;
    }

    public BurstType getType() {
        return type;
    }

    public double getX() {
        return x;
    }

    public double getY() {
        return y;
    }

    public double getZ() {
        return z;
    }

    public double getDx() {
        return dx;
    }

    public double getDy() {
        return dy;
    }

    public double getDz() {
        return dz;
    }

    public float getScale() {
        return scale;
    }

    public int getDurationTicks() {
        return durationTicks;
    }

    public int getPrimaryColor() {
        return primaryColor;
    }

    public int getCoreColor() {
        return coreColor;
    }

    public static void encode(VfxBurstS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.type);
        buf.writeDouble(msg.x);
        buf.writeDouble(msg.y);
        buf.writeDouble(msg.z);
        buf.writeDouble(msg.dx);
        buf.writeDouble(msg.dy);
        buf.writeDouble(msg.dz);
        buf.writeFloat(msg.scale);
        buf.writeVarInt(msg.durationTicks);
        buf.writeInt(msg.primaryColor);
        buf.writeInt(msg.coreColor);
    }

    public static VfxBurstS2CPacket decode(FriendlyByteBuf buf) {
        return new VfxBurstS2CPacket(
                buf.readEnum(BurstType.class),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readDouble(),
                buf.readFloat(),
                buf.readVarInt(),
                buf.readInt(),
                buf.readInt()
        );
    }

    public static void handle(VfxBurstS2CPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleVfxBurst(msg)));
        ctx.setPacketHandled(true);
    }
}
