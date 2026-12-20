package com.jujutsukaisen.network.packet;

import com.jujutsukaisen.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class CameraEffectS2CPacket {
    public enum EffectType {
        SHAKE,
        FOV_KICK,
        HIT_STOP,
        IMPACT_FRAME,
        CUTSCENE_START,
        CUTSCENE_END
    }

    private final EffectType type;
    private final float intensity;
    private final int durationTicks;
    private final int accentColor;
    private final int cutsceneId;

    public CameraEffectS2CPacket(EffectType type, float intensity, int durationTicks, int accentColor, int cutsceneId) {
        this.type = type;
        this.intensity = intensity;
        this.durationTicks = durationTicks;
        this.accentColor = accentColor;
        this.cutsceneId = cutsceneId;
    }

    public static CameraEffectS2CPacket shake(float intensity, int ticks) {
        return new CameraEffectS2CPacket(EffectType.SHAKE, intensity, ticks, 0xFFFFFFFF, 0);
    }

    public static CameraEffectS2CPacket fovKick(float deltaFov, int ticks) {
        return new CameraEffectS2CPacket(EffectType.FOV_KICK, deltaFov, ticks, 0xFFFFFFFF, 0);
    }

    public static CameraEffectS2CPacket hitStop(int ticks) {
        return new CameraEffectS2CPacket(EffectType.HIT_STOP, 1.0F, ticks, 0xFFFFFFFF, 0);
    }

    public static CameraEffectS2CPacket impactFrame(int ticks, int accentColor) {
        return new CameraEffectS2CPacket(EffectType.IMPACT_FRAME, 1.0F, ticks, accentColor, 0);
    }

    public static CameraEffectS2CPacket startCutscene(int cutsceneId, int durationTicks, int accentColor) {
        return new CameraEffectS2CPacket(EffectType.CUTSCENE_START, 1.0F, durationTicks, accentColor, cutsceneId);
    }

    public static CameraEffectS2CPacket endCutscene() {
        return new CameraEffectS2CPacket(EffectType.CUTSCENE_END, 0.0F, 0, 0xFFFFFFFF, 0);
    }

    public EffectType getType() {
        return type;
    }

    public float getIntensity() {
        return intensity;
    }

    public int getDurationTicks() {
        return durationTicks;
    }

    public int getAccentColor() {
        return accentColor;
    }

    public int getCutsceneId() {
        return cutsceneId;
    }

    public static void encode(CameraEffectS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeEnum(msg.type);
        buf.writeFloat(msg.intensity);
        buf.writeVarInt(msg.durationTicks);
        buf.writeInt(msg.accentColor);
        buf.writeVarInt(msg.cutsceneId);
    }

    public static CameraEffectS2CPacket decode(FriendlyByteBuf buf) {
        return new CameraEffectS2CPacket(
                buf.readEnum(EffectType.class),
                buf.readFloat(),
                buf.readVarInt(),
                buf.readInt(),
                buf.readVarInt()
        );
    }

    public static void handle(CameraEffectS2CPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handleCameraEffect(msg)));
        ctx.setPacketHandled(true);
    }
}
