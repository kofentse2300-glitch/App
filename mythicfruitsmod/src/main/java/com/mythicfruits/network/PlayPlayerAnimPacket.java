package com.mythicfruits.network;

import com.mythicfruits.client.MythicPlayerAnimator;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class PlayPlayerAnimPacket {
    private final int entityId;
    private final String animName;
    private final int fadeTicks;

    public PlayPlayerAnimPacket(int entityId, String animName, int fadeTicks) {
        this.entityId = entityId;
        this.animName = animName;
        this.fadeTicks = fadeTicks;
    }

    public static void encode(PlayPlayerAnimPacket msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.entityId);
        buf.writeUtf(msg.animName);
        buf.writeInt(msg.fadeTicks);
    }

    public static PlayPlayerAnimPacket decode(FriendlyByteBuf buf) {
        return new PlayPlayerAnimPacket(buf.readInt(), buf.readUtf(), buf.readInt());
    }

    public static void handle(PlayPlayerAnimPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null) return;
            Entity e = mc.level.getEntity(msg.entityId);
            if (e instanceof AbstractClientPlayer cp) {
                MythicPlayerAnimator.playAction(cp, msg.animName, msg.fadeTicks);
            }
        }));
        ctx.get().setPacketHandled(true);
    }
}
