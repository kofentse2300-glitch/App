package com.ninjagomod.network;

import com.ninjagomod.NinjagoMod;
import com.ninjagomod.data.NinjagoCapability;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class ModNetwork {
    private static final String PROTOCOL_VERSION = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(NinjagoMod.MOD_ID, "main"),
            () -> PROTOCOL_VERSION,
            PROTOCOL_VERSION::equals,
            PROTOCOL_VERSION::equals
    );

    private static int nextId = 0;

    public static void register() {
        CHANNEL.messageBuilder(C2SUseAbilityPacket.class, nextId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SUseAbilityPacket::encode)
                .decoder(C2SUseAbilityPacket::decode)
                .consumerMainThread(C2SUseAbilityPacket::handle)
                .add();

        CHANNEL.messageBuilder(C2SBookActionPacket.class, nextId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SBookActionPacket::encode)
                .decoder(C2SBookActionPacket::decode)
                .consumerMainThread(C2SBookActionPacket::handle)
                .add();

        CHANNEL.messageBuilder(C2SDialogueActionPacket.class, nextId++, NetworkDirection.PLAY_TO_SERVER)
                .encoder(C2SDialogueActionPacket::encode)
                .decoder(C2SDialogueActionPacket::decode)
                .consumerMainThread(C2SDialogueActionPacket::handle)
                .add();

        CHANNEL.messageBuilder(S2CSyncNinjagoDataPacket.class, nextId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2CSyncNinjagoDataPacket::encode)
                .decoder(S2CSyncNinjagoDataPacket::decode)
                .consumerMainThread(S2CSyncNinjagoDataPacket::handle)
                .add();

        CHANNEL.messageBuilder(S2CPlayPlayerAnimPacket.class, nextId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2CPlayPlayerAnimPacket::encode)
                .decoder(S2CPlayPlayerAnimPacket::decode)
                .consumerMainThread(S2CPlayPlayerAnimPacket::handle)
                .add();

        CHANNEL.messageBuilder(S2CStartCutscenePacket.class, nextId++, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(S2CStartCutscenePacket::encode)
                .decoder(S2CStartCutscenePacket::decode)
                .consumerMainThread(S2CStartCutscenePacket::handle)
                .add();
    }

    public static void syncPlayerData(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new S2CSyncNinjagoDataPacket(player.getUUID(), NinjagoCapability.get(player).serializeNBT()));
    }

    public static void syncPlayerDataToTracking(ServerPlayer player) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new S2CSyncNinjagoDataPacket(player.getUUID(), NinjagoCapability.get(player).serializeNBT()));
    }

    private ModNetwork() {}
}
