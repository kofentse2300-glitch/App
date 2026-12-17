package com.blockbody.network;

import com.blockbody.menu.BodyBuilderMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.NetworkHooks;

import java.util.function.Supplier;

public final class OpenBodyMenuC2SPacket {
    public OpenBodyMenuC2SPacket() {}

    public static void encode(OpenBodyMenuC2SPacket pkt, FriendlyByteBuf buf) {}

    public static OpenBodyMenuC2SPacket decode(FriendlyByteBuf buf) {
        return new OpenBodyMenuC2SPacket();
    }

    public static void handle(OpenBodyMenuC2SPacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sp = ctx.getSender();
            if (sp != null) {
                openFor(sp);
            }
        });
        ctx.setPacketHandled(true);
    }

    public static void openFor(ServerPlayer sp) {
        NetworkHooks.openScreen(sp, new SimpleMenuProvider(
                (id, inv, player) -> new BodyBuilderMenu(id, inv),
                Component.translatable("gui.blockbody.title")
        ));
    }
}
