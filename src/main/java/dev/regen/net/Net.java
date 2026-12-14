package dev.regen.net;

import dev.regen.Abilities;
import dev.regen.Body;
import dev.regen.Regenesis;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Net {
    public record Action(int id) {}

    public record Sync(int entity, Body body) {}

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(Regenesis.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public static void register() {
        CHANNEL.messageBuilder(Action.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((m, b) -> b.writeByte(m.id()))
                .decoder(b -> new Action(b.readByte()))
                .consumerMainThread((m, ctx) -> {
                    ServerPlayer p = ctx.get().getSender();
                    if (p != null) Abilities.use(p, m.id());
                })
                .add();
        CHANNEL.messageBuilder(Sync.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((m, b) -> {
                    b.writeVarInt(m.entity());
                    m.body().write(b);
                })
                .decoder(b -> new Sync(b.readVarInt(), Body.read(b)))
                .consumerMainThread((m, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> dev.regen.client.ClientState.receive(m)))
                .add();
    }

    public static void sync(ServerPlayer p, Body b) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> p), new Sync(p.getId(), b));
    }
}
