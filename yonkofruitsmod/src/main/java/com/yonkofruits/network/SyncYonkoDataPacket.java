package com.yonkofruits.network;

import com.yonkofruits.capability.YonkoDataProvider;
import com.yonkofruits.core.FruitType;
import net.minecraft.client.Minecraft;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record SyncYonkoDataPacket(
        String fruitId,
        int formIndex,
        boolean flightActive,
        float energy,
        int[] cooldowns,
        int shieldTicks
) {
    public static void encode(SyncYonkoDataPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.fruitId);
        buf.writeVarInt(msg.formIndex);
        buf.writeBoolean(msg.flightActive);
        buf.writeFloat(msg.energy);
        buf.writeVarIntArray(msg.cooldowns);
        buf.writeVarInt(msg.shieldTicks);
    }

    public static SyncYonkoDataPacket decode(FriendlyByteBuf buf) {
        return new SyncYonkoDataPacket(
                buf.readUtf(),
                buf.readVarInt(),
                buf.readBoolean(),
                buf.readFloat(),
                buf.readVarIntArray(),
                buf.readVarInt()
        );
    }

    public static void handle(SyncYonkoDataPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null) {
                mc.player.getCapability(YonkoDataProvider.CAPABILITY).ifPresent(cap -> {
                    var state = cap.state();
                    state.setFruit(FruitType.byId(msg.fruitId));
                    state.setFormIndex(msg.formIndex);
                    state.setFlightActive(msg.flightActive);
                    state.setEnergy(msg.energy);
                    state.setCooldowns(msg.cooldowns);
                    state.setShieldTicks(msg.shieldTicks);
                });
            }
        }));
        ctx.get().setPacketHandled(true);
    }
}
