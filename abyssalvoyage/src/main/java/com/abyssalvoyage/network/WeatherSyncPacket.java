package com.abyssalvoyage.network;

import com.abyssalvoyage.client.ClientWeatherState;
import com.abyssalvoyage.core.OceanWeatherEngine;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record WeatherSyncPacket(OceanWeatherEngine.WeatherState state) {
    public static void encode(WeatherSyncPacket pkt, FriendlyByteBuf buf) {
        OceanWeatherEngine.WeatherState s = pkt.state;
        buf.writeLong(s.gameTime);
        buf.writeDouble(s.windAngleRad);
        buf.writeDouble(s.windStrength);
        buf.writeDouble(s.waveIntensity);
        buf.writeByte(s.phase.ordinal());
        buf.writeBoolean(s.tsunamiActive);
        buf.writeDouble(s.tsunamiOriginX);
        buf.writeDouble(s.tsunamiOriginZ);
        buf.writeDouble(s.tsunamiDirX);
        buf.writeDouble(s.tsunamiDirZ);
        buf.writeLong(s.tsunamiStartTick);
        buf.writeDouble(s.tsunamiHeight);
        buf.writeInt(s.tsunamiDurationTicks);
    }

    public static WeatherSyncPacket decode(FriendlyByteBuf buf) {
        long gt = buf.readLong();
        double wa = buf.readDouble();
        double ws = buf.readDouble();
        double wi = buf.readDouble();
        int ph = Math.max(0, Math.min(OceanWeatherEngine.WeatherPhase.values().length - 1, buf.readByte()));
        boolean ta = buf.readBoolean();
        double ox = buf.readDouble();
        double oz = buf.readDouble();
        double dx = buf.readDouble();
        double dz = buf.readDouble();
        long st = buf.readLong();
        double th = buf.readDouble();
        int td = buf.readInt();
        return new WeatherSyncPacket(new OceanWeatherEngine.WeatherState(
                gt, wa, ws, wi, OceanWeatherEngine.WeatherPhase.values()[ph], ta, ox, oz, dx, dz, st, th, td
        ));
    }

    public static void handle(WeatherSyncPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() ->
                DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientWeatherState.update(pkt.state)));
        ctx.get().setPacketHandled(true);
    }
}
