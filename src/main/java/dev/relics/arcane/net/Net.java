package dev.relics.arcane.net;

import dev.relics.arcane.ArcaneRelics;
import dev.relics.arcane.Casting;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;

/** One message: "ability key N went down or up". */
public final class Net {
    public record Key(int move, boolean down) {}

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ArcaneRelics.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public static void register() {
        CHANNEL.messageBuilder(Key.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((k, buf) -> {
                    buf.writeByte(k.move());
                    buf.writeBoolean(k.down());
                })
                .decoder(buf -> new Key(buf.readByte(), buf.readBoolean()))
                .consumerMainThread((k, ctx) -> {
                    ServerPlayer p = ctx.get().getSender();
                    if (p == null) return;
                    if (k.down()) Casting.begin(p, k.move());
                    else Casting.end(p, k.move());
                })
                .add();
    }
}
