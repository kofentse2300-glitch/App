package com.mythicfruits.network;

import com.mythicfruits.MythicFruitsMod;
import com.mythicfruits.data.IFruitData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(MythicFruitsMod.MOD_ID, "main"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private static int id = 0;

    public static void register() {
        CHANNEL.registerMessage(id++, SyncFruitDataPacket.class, SyncFruitDataPacket::encode, SyncFruitDataPacket::decode, SyncFruitDataPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, PlayPlayerAnimPacket.class, PlayPlayerAnimPacket::encode, PlayPlayerAnimPacket::decode, PlayPlayerAnimPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, VfxPulsePacket.class, VfxPulsePacket::encode, VfxPulsePacket::decode, VfxPulsePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(id++, CastAbilityPacket.class, CastAbilityPacket::encode, CastAbilityPacket::decode, CastAbilityPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(id++, CycleFormPacket.class, CycleFormPacket::encode, CycleFormPacket::decode, CycleFormPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
    }

    public static void syncToPlayer(ServerPlayer player, IFruitData data) {
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> player),
                new SyncFruitDataPacket(data.getFruit().getId(), data.getFormIndex(), data.getStamina(), data.isAuraActive(), data.getCooldowns().clone()));
    }

    public static void playAnimTracking(ServerPlayer player, String animName, int fadeTicks) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new PlayPlayerAnimPacket(player.getId(), animName, fadeTicks));
    }

    public static void sendVfxPulse(ServerPlayer player, String kind, int color, float radius, float shake, String banner) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> player),
                new VfxPulsePacket(player.getX(), player.getY() + 1.0, player.getZ(), kind, color, radius, shake, banner));
    }
}
