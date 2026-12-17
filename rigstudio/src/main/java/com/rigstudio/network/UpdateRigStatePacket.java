package com.rigstudio.network;

import com.rigstudio.RigStudioServerEvents;
import com.rigstudio.data.RigState;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public final class UpdateRigStatePacket {
    public final int entityId;
    public final RigState state;

    public UpdateRigStatePacket(int entityId, RigState state) {
        this.entityId = entityId;
        this.state = state != null ? state.copy() : new RigState();
    }

    public static void encode(UpdateRigStatePacket pkt, FriendlyByteBuf buf) {
        buf.writeVarInt(pkt.entityId);
        buf.writeNbt(pkt.state.toTag());
    }

    public static UpdateRigStatePacket decode(FriendlyByteBuf buf) {
        int id = buf.readVarInt();
        CompoundTag tag = buf.readNbt();
        return new UpdateRigStatePacket(id, RigState.fromTag(tag));
    }

    public static void handle(UpdateRigStatePacket pkt, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer sender = ctx.getSender();
            if (sender == null) {
                return;
            }
            Entity entity = sender.level().getEntity(pkt.entityId);
            if (!(entity instanceof LivingEntity living)) {
                return;
            }
            if (!RigStudioServerEvents.canEdit(sender, living)) {
                return;
            }
            if (sender.distanceToSqr(living) > 4096.0D && !sender.hasPermissions(2)) {
                return;
            }
            RigStudioServerEvents.applyState(living, pkt.state);
        });
        ctx.setPacketHandled(true);
    }
}
