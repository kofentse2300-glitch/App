package com.mythicfruits.network;

import com.mythicfruits.client.ClientState;
import com.mythicfruits.core.FruitType;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class SyncFruitDataPacket {
    private final String fruitId;
    private final int formIndex;
    private final float stamina;
    private final boolean auraActive;
    private final int[] cooldowns;

    public SyncFruitDataPacket(String fruitId, int formIndex, float stamina, boolean auraActive, int[] cooldowns) {
        this.fruitId = fruitId;
        this.formIndex = formIndex;
        this.stamina = stamina;
        this.auraActive = auraActive;
        this.cooldowns = cooldowns;
    }

    public static void encode(SyncFruitDataPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.fruitId);
        buf.writeInt(msg.formIndex);
        buf.writeFloat(msg.stamina);
        buf.writeBoolean(msg.auraActive);
        buf.writeVarIntArray(msg.cooldowns);
    }

    public static SyncFruitDataPacket decode(FriendlyByteBuf buf) {
        return new SyncFruitDataPacket(buf.readUtf(), buf.readInt(), buf.readFloat(), buf.readBoolean(), buf.readVarIntArray());
    }

    public static void handle(SyncFruitDataPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                ClientState.update(FruitType.fromId(msg.fruitId), msg.formIndex, msg.stamina, msg.auraActive, msg.cooldowns)));
        ctx.get().setPacketHandled(true);
    }
}
