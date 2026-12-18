package com.hastemod.network;

import com.hastemod.client.HasteClientController;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class HasteActionPacket {
    public final String action;
    public final String biome;
    public final long seed;

    public HasteActionPacket(String action, String biome, long seed) {
        this.action = action;
        this.biome = biome;
        this.seed = seed;
    }

    public static void encode(HasteActionPacket msg, FriendlyByteBuf buf) {
        buf.writeUtf(msg.action, 64);
        buf.writeUtf(msg.biome, 64);
        buf.writeLong(msg.seed);
    }

    public static HasteActionPacket decode(FriendlyByteBuf buf) {
        return new HasteActionPacket(buf.readUtf(64), buf.readUtf(64), buf.readLong());
    }

    public static void handle(HasteActionPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () ->
                HasteClientController.handleAction(msg.action, msg.biome, msg.seed)));
        ctx.setPacketHandled(true);
    }
}
