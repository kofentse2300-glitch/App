package com.toonphysics.network;

import com.toonphysics.core.AnimationProfile;
import com.toonphysics.core.MobRigConfig;
import com.toonphysics.core.ToonStudioSavedData;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.network.PacketDistributor;

import java.util.function.Supplier;

/**
 * scope: 0 = global AnimationProfile, 1 = species MobRigConfig, 2 = entity UUID MobRigConfig
 */
public record UpdateStudioConfigC2SPacket(int scope, String key, CompoundTag payload) {
    public static final int SCOPE_GLOBAL = 0;
    public static final int SCOPE_SPECIES = 1;
    public static final int SCOPE_ENTITY = 2;

    public static void encode(UpdateStudioConfigC2SPacket m, FriendlyByteBuf b) {
        b.writeVarInt(m.scope);
        b.writeUtf(m.key == null ? "" : m.key, 128);
        b.writeNbt(m.payload);
    }

    public static UpdateStudioConfigC2SPacket decode(FriendlyByteBuf b) {
        int s = b.readVarInt();
        String k = b.readUtf(128);
        CompoundTag t = b.readAnySizeNbt();
        return new UpdateStudioConfigC2SPacket(s, k, t == null ? new CompoundTag() : t);
    }

    public static void handle(UpdateStudioConfigC2SPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;
            ToonStudioSavedData data = ToonStudioSavedData.get(sp.server);
            switch (msg.scope) {
                case SCOPE_GLOBAL -> data.globalProfile = AnimationProfile.fromTag(msg.payload);
                case SCOPE_SPECIES -> {
                    MobRigConfig cfg = MobRigConfig.fromTag(msg.payload);
                    if (cfg.isEmpty()) data.speciesRigs.remove(msg.key);
                    else data.speciesRigs.put(msg.key, cfg);
                }
                case SCOPE_ENTITY -> {
                    MobRigConfig cfg = MobRigConfig.fromTag(msg.payload);
                    if (cfg.isEmpty()) data.entityRigs.remove(msg.key);
                    else data.entityRigs.put(msg.key, cfg);
                }
                default -> { return; }
            }
            data.setDirty();
            ToonNetwork.CHANNEL.send(PacketDistributor.ALL.noArg(),
                    new SyncStudioConfigS2CPacket(data.writeStudioSyncTag()));
        });
        ctx.get().setPacketHandled(true);
    }
}
