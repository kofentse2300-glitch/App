package com.jujutsukaisen.network.packet;

import com.jujutsukaisen.client.ClientPacketHandler;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

/**
 * Syncs PlayerAnimator action-layer animations (combos, dashes, casts, Domain hand signs)
 * to the caster and all nearby tracking clients.
 */
public class PlayAnimationS2CPacket {
    private final int entityId;
    private final String animationName;
    private final int fadeTicks;
    private final boolean showFirstPerson;

    public PlayAnimationS2CPacket(int entityId, String animationName, int fadeTicks, boolean showFirstPerson) {
        this.entityId = entityId;
        this.animationName = animationName == null ? "" : animationName;
        this.fadeTicks = Math.max(1, fadeTicks);
        this.showFirstPerson = showFirstPerson;
    }

    public int getEntityId() {
        return entityId;
    }

    public String getAnimationName() {
        return animationName;
    }

    public int getFadeTicks() {
        return fadeTicks;
    }

    public boolean isShowFirstPerson() {
        return showFirstPerson;
    }

    public static void encode(PlayAnimationS2CPacket msg, FriendlyByteBuf buf) {
        buf.writeVarInt(msg.entityId);
        buf.writeUtf(msg.animationName, 64);
        buf.writeVarInt(msg.fadeTicks);
        buf.writeBoolean(msg.showFirstPerson);
    }

    public static PlayAnimationS2CPacket decode(FriendlyByteBuf buf) {
        return new PlayAnimationS2CPacket(
                buf.readVarInt(),
                buf.readUtf(64),
                buf.readVarInt(),
                buf.readBoolean()
        );
    }

    public static void handle(PlayAnimationS2CPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> () -> ClientPacketHandler.handlePlayAnimation(msg)));
        ctx.setPacketHandled(true);
    }
}
