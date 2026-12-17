package com.miraculousmod.network;

import com.miraculousmod.MiraculousMod;
import com.miraculousmod.core.MiraculousType;
import com.miraculousmod.core.PlayerMiraculousState;
import com.miraculousmod.core.VfxType;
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
        new ResourceLocation(MiraculousMod.MOD_ID, "main"),
        () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals
    );

    private static int nextId = 0;

    public static void register() {
        CHANNEL.registerMessage(nextId++, C2STransformPacket.class, C2STransformPacket::encode, C2STransformPacket::decode, C2STransformPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextId++, C2SAbilityPacket.class, C2SAbilityPacket::encode, C2SAbilityPacket::decode, C2SAbilityPacket::handle, Optional.of(NetworkDirection.PLAY_TO_SERVER));
        CHANNEL.registerMessage(nextId++, S2CSyncStatePacket.class, S2CSyncStatePacket::encode, S2CSyncStatePacket::decode, S2CSyncStatePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, S2CPlayAnimPacket.class, S2CPlayAnimPacket::encode, S2CPlayAnimPacket::decode, S2CPlayAnimPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, S2CSpawnVfxPacket.class, S2CSpawnVfxPacket::encode, S2CSpawnVfxPacket::decode, S2CSpawnVfxPacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, S2CCutscenePacket.class, S2CCutscenePacket::encode, S2CCutscenePacket::decode, S2CCutscenePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
        CHANNEL.registerMessage(nextId++, S2CScreenShakePacket.class, S2CScreenShakePacket::encode, S2CScreenShakePacket::decode, S2CScreenShakePacket::handle, Optional.of(NetworkDirection.PLAY_TO_CLIENT));
    }

    public static void sendToServer(Object msg) {
        CHANNEL.sendToServer(msg);
    }

    private static boolean isRealPlayer(ServerPlayer sp) {
        return sp != null && !(sp instanceof FakePlayer) && sp.connection != null;
    }

    public static void syncState(ServerPlayer sp, PlayerMiraculousState st) {
        if (isRealPlayer(sp)) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp), S2CSyncStatePacket.from(sp.getId(), st, true));
        }
        if (sp.level() instanceof ServerLevel sl) {
            S2CSyncStatePacket other = S2CSyncStatePacket.from(sp.getId(), st, false);
            for (ServerPlayer p : sl.players()) {
                if (p != sp && isRealPlayer(p) && p.distanceToSqr(sp) < 96 * 96) {
                    CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), other);
                }
            }
        }
    }

    public static void broadcastAnim(ServerPlayer sp, String animName, boolean priority, int fadeTicks) {
        if (!(sp.level() instanceof ServerLevel sl)) return;
        S2CPlayAnimPacket pkt = new S2CPlayAnimPacket(sp.getId(), animName, priority, fadeTicks);
        for (ServerPlayer p : sl.players()) {
            if (isRealPlayer(p) && p.distanceToSqr(sp) < 96 * 96) {
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), pkt);
            }
        }
    }

    public static void broadcastVfx(ServerLevel sl, VfxType type, Vec3 pos, Vec3 aux, float scale, int c1, int c2, int ticks) {
        S2CSpawnVfxPacket pkt = new S2CSpawnVfxPacket(type.ordinal(), pos.x, pos.y, pos.z, aux.x, aux.y, aux.z, scale, c1, c2, ticks);
        for (ServerPlayer p : sl.players()) {
            if (isRealPlayer(p) && p.position().distanceToSqr(pos) < 110 * 110) {
                CHANNEL.send(PacketDistributor.PLAYER.with(() -> p), pkt);
            }
        }
    }

    public static void sendCutscene(ServerPlayer sp, MiraculousType type, int ticks, boolean detransform, String banner) {
        if (isRealPlayer(sp)) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                new S2CCutscenePacket(type.ordinal(), ticks, detransform, banner));
        }
    }

    public static void sendShake(ServerPlayer sp, float intensity, int ticks, int flashColor) {
        if (isRealPlayer(sp)) {
            CHANNEL.send(PacketDistributor.PLAYER.with(() -> sp),
                new S2CScreenShakePacket(intensity, ticks, flashColor));
        }
    }
}
