package com.ninjagomod.network;

import com.ninjagomod.ability.DialogueActionHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class C2SDialogueActionPacket {
    private final int npcEntityId;
    private final String choiceId;

    public C2SDialogueActionPacket(int npcEntityId, String choiceId) {
        this.npcEntityId = npcEntityId;
        this.choiceId = choiceId == null ? "" : choiceId;
    }

    public static void encode(C2SDialogueActionPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.npcEntityId);
        buf.writeUtf(msg.choiceId, 128);
    }

    public static C2SDialogueActionPacket decode(FriendlyByteBuf buf) {
        return new C2SDialogueActionPacket(buf.readInt(), buf.readUtf(128));
    }

    public static void handle(C2SDialogueActionPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ServerPlayer player = ctx.getSender();
        if (player != null) {
            DialogueActionHandler.handle(player, msg.npcEntityId, msg.choiceId);
        }
        ctx.setPacketHandled(true);
    }
}
