package com.realballistics.network;

import com.realballistics.item.GunItem;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public class ReloadGunPacket {
    private final boolean finish;

    public ReloadGunPacket(boolean finish) {
        this.finish = finish;
    }

    public static void encode(ReloadGunPacket msg, FriendlyByteBuf buf) {
        buf.writeBoolean(msg.finish);
    }

    public static ReloadGunPacket decode(FriendlyByteBuf buf) {
        return new ReloadGunPacket(buf.readBoolean());
    }

    public static void handle(ReloadGunPacket msg, Supplier<NetworkEvent.Context> ctxSupplier) {
        NetworkEvent.Context ctx = ctxSupplier.get();
        ctx.enqueueWork(() -> {
            ServerPlayer player = ctx.getSender();
            if (player == null) return;
            ItemStack stack = player.getMainHandItem();
            if (!(stack.getItem() instanceof GunItem gunItem)) return;
            long now = player.level().getGameTime();
            if (!msg.finish) {
                if (!gunItem.isReloading(stack, now)
                        && gunItem.getAmmo(stack) < gunItem.getGunType().magSize
                        && gunItem.hasReserveAmmo(player)) {
                    gunItem.startReload(stack, now);
                    player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                            SoundEvents.IRON_TRAPDOOR_OPEN, SoundSource.PLAYERS, 0.55f, 1.5f);
                }
            } else {
                gunItem.finishReload(stack, player);
                player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                        SoundEvents.PISTON_CONTRACT, SoundSource.PLAYERS, 0.65f, 1.7f);
            }
        });
        ctx.setPacketHandled(true);
    }
}
