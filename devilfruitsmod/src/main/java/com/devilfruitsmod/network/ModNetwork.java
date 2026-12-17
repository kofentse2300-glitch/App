package com.devilfruitsmod.network;

import com.devilfruitsmod.DevilFruitsMod;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

import java.util.Optional;

public final class ModNetwork {
    private static final String PROTOCOL = "1";
    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(DevilFruitsMod.MOD_ID, "main"),
            () -> PROTOCOL,
            PROTOCOL::equals,
            PROTOCOL::equals
    );

    private static int nextId = 0;

    public static void register() {
        registerMsg(C2SAbilityPacket.class, C2SAbilityPacket::encode, C2SAbilityPacket::decode, C2SAbilityPacket::handle, NetworkDirection.PLAY_TO_SERVER);
        registerMsg(C2STransformPacket.class, C2STransformPacket::encode, C2STransformPacket::decode, C2STransformPacket::handle, NetworkDirection.PLAY_TO_SERVER);
        registerMsg(C2SComboAttackPacket.class, C2SComboAttackPacket::encode, C2SComboAttackPacket::decode, C2SComboAttackPacket::handle, NetworkDirection.PLAY_TO_SERVER);
        registerMsg(C2SSkyBouncePacket.class, C2SSkyBouncePacket::encode, C2SSkyBouncePacket::decode, C2SSkyBouncePacket::handle, NetworkDirection.PLAY_TO_SERVER);

        registerMsg(S2CSyncStatePacket.class, S2CSyncStatePacket::encode, S2CSyncStatePacket::decode, S2CSyncStatePacket::handle, NetworkDirection.PLAY_TO_CLIENT);
        registerMsg(S2CPlayAnimPacket.class, S2CPlayAnimPacket::encode, S2CPlayAnimPacket::decode, S2CPlayAnimPacket::handle, NetworkDirection.PLAY_TO_CLIENT);
        registerMsg(S2CCutscenePacket.class, S2CCutscenePacket::encode, S2CCutscenePacket::decode, S2CCutscenePacket::handle, NetworkDirection.PLAY_TO_CLIENT);
        registerMsg(S2CAttackCameraPacket.class, S2CAttackCameraPacket::encode, S2CAttackCameraPacket::decode, S2CAttackCameraPacket::handle, NetworkDirection.PLAY_TO_CLIENT);
        registerMsg(S2CSpawnVfxPacket.class, S2CSpawnVfxPacket::encode, S2CSpawnVfxPacket::decode, S2CSpawnVfxPacket::handle, NetworkDirection.PLAY_TO_CLIENT);
        registerMsg(S2CScreenShakePacket.class, S2CScreenShakePacket::encode, S2CScreenShakePacket::decode, S2CScreenShakePacket::handle, NetworkDirection.PLAY_TO_CLIENT);
    }

    private static <T> void registerMsg(Class<T> clazz,
                                        java.util.function.BiConsumer<T, net.minecraft.network.FriendlyByteBuf> enc,
                                        java.util.function.Function<net.minecraft.network.FriendlyByteBuf, T> dec,
                                        java.util.function.BiConsumer<T, java.util.function.Supplier<net.minecraftforge.network.NetworkEvent.Context>> handler,
                                        NetworkDirection dir) {
        CHANNEL.registerMessage(nextId++, clazz, enc, dec, handler, Optional.of(dir));
    }

    public static void sendToServer(Object msg) {
        CHANNEL.sendToServer(msg);
    }

    public static void sendToPlayer(ServerPlayer sp, Object msg) {
        if (sp == null || sp instanceof FakePlayer || sp.connection == null) return;
        CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), msg);
    }

    public static void sendNear(ServerLevel level, Vec3 center, double radius, Object msg) {
        if (level == null || center == null) return;
        double r2 = radius * radius;
        for (ServerPlayer viewer : level.players()) {
            if (viewer instanceof FakePlayer || viewer.connection == null) continue;
            if (viewer.distanceToSqr(center) <= r2) {
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> viewer), msg);
            }
        }
    }

    private ModNetwork() {}
}
