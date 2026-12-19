package com.tacticalarmory.network;

import com.tacticalarmory.gun.BallisticRaycaster;
import com.tacticalarmory.gun.GunItem;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class GunActionPacket {
    public static final byte ACTION_SHOOT = 0;
    public static final byte ACTION_RELOAD = 1;
    public static final byte ACTION_INSPECT = 2;

    private final byte action;
    private final boolean aiming;

    public GunActionPacket(byte action, boolean aiming) {
        this.action = action;
        this.aiming = aiming;
    }

    public static void encode(GunActionPacket msg, FriendlyByteBuf buf) {
        buf.writeByte(msg.action);
        buf.writeBoolean(msg.aiming);
    }

    public static GunActionPacket decode(FriendlyByteBuf buf) {
        return new GunActionPacket(buf.readByte(), buf.readBoolean());
    }

    public static void handle(GunActionPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;
            ItemStack held = player.getMainHandItem();
            if (!(held.getItem() instanceof GunItem gun)) return;

            long now = player.level().getGameTime();
            CompoundTag tag = held.getOrCreateTag();

            if (msg.action == ACTION_SHOOT) {
                if (gun.isReloading(held, now)) return;
                if (gun.getAmmo(held) <= 0) {
                    startReload(player, held, gun, now);
                    return;
                }
                if (!gun.canFire(held, now)) return;

                gun.setAmmo(held, gun.getAmmo(held) - 1);
                tag.putLong(GunItem.TAG_COOLDOWN_END, now + gun.spec.fireIntervalTicks);
                gun.triggerGunAnim(held, player, "shoot");

                player.level().playSound(null, player.blockPosition(), SoundEvents.GENERIC_EXPLODE,
                        SoundSource.PLAYERS, 0.85F, gun.spec.shotSoundPitch + 0.55F);
                BallisticRaycaster.fireWeapon(player, gun.spec, msg.aiming);
            } else if (msg.action == ACTION_RELOAD) {
                startReload(player, held, gun, now);
            } else if (msg.action == ACTION_INSPECT) {
                if (!gun.isReloading(held, now)) {
                    gun.triggerGunAnim(held, player, "inspect");
                }
            }
        });
        ctx.setPacketHandled(true);
    }

    private static void startReload(ServerPlayer player, ItemStack held, GunItem gun, long now) {
        if (gun.isReloading(held, now)) return;
        if (gun.getAmmo(held) >= gun.spec.magSize) return;
        if (!player.getAbilities().instabuild && GunItem.countReserveAmmo(player, gun.spec) <= 0) {
            player.level().playSound(null, player.blockPosition(), SoundEvents.DISPENSER_FAIL,
                    SoundSource.PLAYERS, 0.5F, 1.5F);
            return;
        }
        held.getOrCreateTag().putLong(GunItem.TAG_RELOAD_END, now + gun.spec.reloadTicks);
        gun.triggerGunAnim(held, player, "reload");
        player.level().playSound(null, player.blockPosition(), SoundEvents.IRON_DOOR_CLOSE,
                SoundSource.PLAYERS, 0.65F, gun.spec.reloadSoundPitch);
    }
}
