package com.apexsupercars.network;

import com.apexsupercars.ModEntities;
import com.apexsupercars.ModItems;
import com.apexsupercars.ModSounds;
import com.apexsupercars.entity.SupercarEntity;
import com.apexsupercars.entity.SupercarVariant;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record CheatActionPacket(int actionId, float param) {
    public static final int ACTION_SPAWN_CRIMSON = 1;
    public static final int ACTION_REPAIR = 2;
    public static final int ACTION_REFUEL_FULL = 3;
    public static final int ACTION_TOGGLE_INF_FUEL = 4;
    public static final int ACTION_TOGGLE_GODMODE = 5;
    public static final int ACTION_TOGGLE_WALLCLIMB = 6;
    public static final int ACTION_SET_SPEED_MULT = 7;
    public static final int ACTION_GIVE_KIT = 8;

    public static void encode(CheatActionPacket pkt, FriendlyByteBuf buf) {
        buf.writeInt(pkt.actionId);
        buf.writeFloat(pkt.param);
    }

    public static CheatActionPacket decode(FriendlyByteBuf buf) {
        return new CheatActionPacket(buf.readInt(), buf.readFloat());
    }

    public static void handle(CheatActionPacket pkt, Supplier<NetworkEvent.Context> ctx) {
        NetworkEvent.Context c = ctx.get();
        c.enqueueWork(() -> {
            ServerPlayer sp = c.getSender();
            if (sp == null) return;
            if (!sp.hasPermissions(2) && !sp.isCreative()) {
                sp.displayClientMessage(Component.literal("Supercar cheats require OP/Cheats permission."), true);
                return;
            }
            SupercarEntity car = sp.getVehicle() instanceof SupercarEntity sc ? sc : findNearestCar(sp);

            switch (pkt.actionId) {
                case ACTION_SPAWN_CRIMSON -> {
                    SupercarEntity spawned = ModEntities.APEX_SUPERCAR.get().create(sp.level());
                    if (spawned != null) {
                        double rad = Math.toRadians(sp.getYRot());
                        spawned.moveTo(sp.getX() - Math.sin(rad) * 3.5, sp.getY() + 0.1, sp.getZ() + Math.cos(rad) * 3.5, sp.getYRot(), 0f);
                        spawned.setVariant(SupercarVariant.byId((int) pkt.param));
                        sp.level().addFreshEntity(spawned);
                        sp.level().playSound(null, spawned.blockPosition(), ModSounds.ENGINE_START.get(), SoundSource.NEUTRAL, 0.9f, 1.0f);
                        sp.displayClientMessage(Component.literal("Spawned " + spawned.getVariant().displayName), true);
                    }
                }
                case ACTION_REPAIR -> {
                    if (car != null) {
                        car.setCarHealth(car.getCarMaxHealth());
                        car.setWrecked(false);
                        sp.displayClientMessage(Component.literal("Cheat: Supercar repaired to 75/75 Hearts!"), true);
                    }
                }
                case ACTION_REFUEL_FULL -> {
                    if (car != null) {
                        car.setFuel(SupercarEntity.MAX_FUEL);
                        sp.displayClientMessage(Component.literal("Cheat: Supercar refueled to 100%!"), true);
                    }
                }
                case ACTION_TOGGLE_INF_FUEL -> {
                    if (car != null) {
                        car.setInfiniteFuel(!car.isInfiniteFuel());
                        sp.displayClientMessage(Component.literal("Cheat: No Fuel Consumption = " + (car.isInfiniteFuel() ? "ON" : "OFF")), true);
                    }
                }
                case ACTION_TOGGLE_GODMODE -> {
                    if (car != null) {
                        car.setGodMode(!car.isGodMode());
                        sp.displayClientMessage(Component.literal("Cheat: No Damage = " + (car.isGodMode() ? "ON" : "OFF")), true);
                    }
                }
                case ACTION_TOGGLE_WALLCLIMB -> {
                    if (car != null) {
                        car.setWallClimbEnabled(!car.isWallClimbEnabled());
                        sp.displayClientMessage(Component.literal("Wall Climb = " + (car.isWallClimbEnabled() ? "ON" : "OFF")), true);
                    }
                }
                case ACTION_SET_SPEED_MULT -> {
                    if (car != null) {
                        car.setSpeedMult(pkt.param);
                        sp.displayClientMessage(Component.literal(String.format("Cheat: Speed Multiplier = %.1fx", car.getSpeedMult())), true);
                    }
                }
                case ACTION_GIVE_KIT -> {
                    sp.getInventory().add(new ItemStack(ModItems.SUPERCAR_CRIMSON.get()));
                    sp.getInventory().add(new ItemStack(ModItems.FUEL_CAN.get(), 4));
                    sp.getInventory().add(new ItemStack(ModItems.REPAIR_KIT.get(), 2));
                    sp.getInventory().add(new ItemStack(ModItems.CAR_WRENCH.get()));
                    sp.displayClientMessage(Component.literal("Cheat: Gave Supercar & Maintenance Kit!"), true);
                }
            }
        });
        c.setPacketHandled(true);
    }

    private static SupercarEntity findNearestCar(ServerPlayer sp) {
        return sp.level().getEntitiesOfClass(SupercarEntity.class, sp.getBoundingBox().inflate(16.0))
                .stream().findFirst().orElse(null);
    }
}
