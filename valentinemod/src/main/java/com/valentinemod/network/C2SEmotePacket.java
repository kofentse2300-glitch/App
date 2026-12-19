package com.valentinemod.network;

import com.valentinemod.core.ValentineConstants;
import com.valentinemod.core.ValentineLogic;
import com.valentinemod.registry.ModEffects;
import com.valentinemod.registry.ModParticles;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.network.NetworkEvent;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;

public class C2SEmotePacket {
    private static final Map<UUID, Long> LAST_EMOTE = new ConcurrentHashMap<>();
    private final byte emoteId;

    public C2SEmotePacket(byte emoteId) {
        this.emoteId = emoteId;
    }

    public static void encode(C2SEmotePacket pkt, FriendlyByteBuf buf) {
        buf.writeByte(pkt.emoteId);
    }

    public static C2SEmotePacket decode(FriendlyByteBuf buf) {
        return new C2SEmotePacket(buf.readByte());
    }

    public static void handle(C2SEmotePacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;
            long now = player.level().getGameTime();
            long prev = LAST_EMOTE.getOrDefault(player.getUUID(), -999L);
            if (ValentineLogic.remainingCooldown(prev, now, ValentineConstants.EMOTE_COOLDOWN_TICKS) > 0) {
                return;
            }
            LAST_EMOTE.put(player.getUUID(), now);

            ModNetwork.playAnimNear(player, ValentineConstants.ANIM_BLOW_KISS, 3);
            ServerLevel sl = player.serverLevel();
            Vec3 eye = player.getEyePosition().add(player.getLookAngle().scale(0.8));
            sl.sendParticles(ModParticles.FLOATING_HEART.get(), eye.x, eye.y, eye.z, 10, 0.35, 0.25, 0.35, 0.05);
            sl.sendParticles(ModParticles.GOLDEN_SPARKLE.get(), eye.x, eye.y, eye.z, 6, 0.3, 0.2, 0.3, 0.03);
            sl.playSound(null, player.getX(), player.getY(), player.getZ(),
                    SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.8f);

            AABB near = player.getBoundingBox().inflate(6.0);
            for (Player other : sl.getEntitiesOfClass(Player.class, near, p -> p != player && p.isAlive())) {
                other.heal(2.0f);
                other.addEffect(new MobEffectInstance(ModEffects.LOVES_GRACE.get(), 120, 0));
            }
        });
        ctx.setPacketHandled(true);
    }
}
