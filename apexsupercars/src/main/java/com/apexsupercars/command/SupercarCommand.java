package com.apexsupercars.command;

import com.apexsupercars.ModConfig;
import com.apexsupercars.ModEntities;
import com.apexsupercars.ModItems;
import com.apexsupercars.ModSounds;
import com.apexsupercars.entity.SupercarEntity;
import com.apexsupercars.entity.SupercarVariant;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

public final class SupercarCommand {
    private SupercarCommand() {}

    public static void register(CommandDispatcher<CommandSourceStack> d) {
        d.register(Commands.literal("supercar")
                .requires(src -> src.hasPermission(2))
                .then(Commands.literal("spawn")
                        .executes(c -> spawnCar(c.getSource(), "crimson"))
                        .then(Commands.argument("variant", StringArgumentType.word())
                                .executes(c -> spawnCar(c.getSource(), StringArgumentType.getString(c, "variant")))))
                .then(Commands.literal("repair")
                        .executes(c -> repairCar(c.getSource())))
                .then(Commands.literal("fuel")
                        .then(Commands.literal("full").executes(c -> setFuel(c.getSource(), 100f)))
                        .then(Commands.literal("infinite")
                                .then(Commands.argument("enabled", BoolArgumentType.bool())
                                        .executes(c -> setInfFuel(c.getSource(), BoolArgumentType.getBool(c, "enabled")))))
                        .then(Commands.argument("amount", FloatArgumentType.floatArg(0f, 100f))
                                .executes(c -> setFuel(c.getSource(), FloatArgumentType.getFloat(c, "amount")))))
                .then(Commands.literal("godmode")
                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                .executes(c -> setGodmode(c.getSource(), BoolArgumentType.getBool(c, "enabled")))))
                .then(Commands.literal("nodamage")
                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                .executes(c -> setGodmode(c.getSource(), BoolArgumentType.getBool(c, "enabled")))))
                .then(Commands.literal("nofuel")
                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                .executes(c -> setInfFuel(c.getSource(), BoolArgumentType.getBool(c, "enabled")))))
                .then(Commands.literal("wallclimb")
                        .then(Commands.argument("enabled", BoolArgumentType.bool())
                                .executes(c -> setWallclimb(c.getSource(), BoolArgumentType.getBool(c, "enabled")))))
                .then(Commands.literal("speed")
                        .then(Commands.argument("multiplier", FloatArgumentType.floatArg(0.25f, 4.0f))
                                .executes(c -> setSpeedMult(c.getSource(), FloatArgumentType.getFloat(c, "multiplier")))))
                .then(Commands.literal("give")
                        .executes(c -> giveKit(c.getSource())))
        );
    }

    private static SupercarEntity targetCar(CommandSourceStack src) {
        if (src.getEntity() instanceof ServerPlayer sp) {
            if (sp.getVehicle() instanceof SupercarEntity car) return car;
            return sp.level().getEntitiesOfClass(SupercarEntity.class, sp.getBoundingBox().inflate(20.0))
                    .stream().findFirst().orElse(null);
        }
        return src.getLevel().getEntitiesOfClass(SupercarEntity.class,
                new AABB(src.getPosition(), src.getPosition()).inflate(24.0)).stream().findFirst().orElse(null);
    }

    private static int spawnCar(CommandSourceStack src, String variantKey) {
        SupercarEntity car = ModEntities.APEX_SUPERCAR.get().create(src.getLevel());
        if (car == null) return 0;
        var pos = src.getPosition();
        float yaw = src.getEntity() != null ? src.getEntity().getYRot() : 0f;
        double rad = Math.toRadians(yaw);
        car.moveTo(pos.x - Math.sin(rad) * 3.0, pos.y + 0.1, pos.z + Math.cos(rad) * 3.0, yaw, 0f);
        car.setVariant(SupercarVariant.byKey(variantKey));
        src.getLevel().addFreshEntity(car);
        src.getLevel().playSound(null, car.blockPosition(), ModSounds.ENGINE_START.get(), SoundSource.NEUTRAL, 0.9f, 1.0f);
        src.sendSuccess(() -> Component.literal("Spawned " + car.getVariant().displayName), true);
        return 1;
    }

    private static int repairCar(CommandSourceStack src) {
        SupercarEntity car = targetCar(src);
        if (car == null) {
            src.sendFailure(Component.literal("No supercar nearby."));
            return 0;
        }
        car.setCarHealth(car.getCarMaxHealth());
        car.setWrecked(false);
        src.sendSuccess(() -> Component.literal("Supercar repaired to 75/75 hearts!"), true);
        return 1;
    }

    private static int setFuel(CommandSourceStack src, float amount) {
        SupercarEntity car = targetCar(src);
        if (car == null) {
            src.sendFailure(Component.literal("No supercar nearby."));
            return 0;
        }
        car.setFuel(amount);
        src.sendSuccess(() -> Component.literal(String.format("Supercar fuel set to %.0f%%", car.getFuel())), true);
        return 1;
    }

    private static int setInfFuel(CommandSourceStack src, boolean enabled) {
        SupercarEntity car = targetCar(src);
        if (car == null) {
            src.sendFailure(Component.literal("No supercar nearby."));
            return 0;
        }
        car.setInfiniteFuel(enabled);
        src.sendSuccess(() -> Component.literal("Supercar infinite fuel: " + enabled), true);
        return 1;
    }

    private static int setGodmode(CommandSourceStack src, boolean enabled) {
        SupercarEntity car = targetCar(src);
        if (car == null) {
            src.sendFailure(Component.literal("No supercar nearby."));
            return 0;
        }
        car.setGodMode(enabled);
        src.sendSuccess(() -> Component.literal("Supercar godmode: " + enabled), true);
        return 1;
    }

    private static int setWallclimb(CommandSourceStack src, boolean enabled) {
        SupercarEntity car = targetCar(src);
        if (car == null) {
            src.sendFailure(Component.literal("No supercar nearby."));
            return 0;
        }
        car.setWallClimbEnabled(enabled);
        src.sendSuccess(() -> Component.literal("Supercar wall climb: " + enabled), true);
        return 1;
    }

    private static int setSpeedMult(CommandSourceStack src, float mult) {
        SupercarEntity car = targetCar(src);
        if (car == null) {
            src.sendFailure(Component.literal("No supercar nearby."));
            return 0;
        }
        car.setSpeedMult(mult);
        src.sendSuccess(() -> Component.literal(String.format("Supercar speed multiplier: %.2fx", mult)), true);
        return 1;
    }

    private static int giveKit(CommandSourceStack src) {
        if (src.getEntity() instanceof ServerPlayer sp) {
            sp.getInventory().add(new ItemStack(ModItems.SUPERCAR_CRIMSON.get()));
            sp.getInventory().add(new ItemStack(ModItems.SUPERCAR_OBSIDIAN.get()));
            sp.getInventory().add(new ItemStack(ModItems.SUPERCAR_COBALT.get()));
            sp.getInventory().add(new ItemStack(ModItems.FUEL_CAN.get(), 4));
            sp.getInventory().add(new ItemStack(ModItems.REPAIR_KIT.get(), 2));
            sp.getInventory().add(new ItemStack(ModItems.CAR_WRENCH.get()));
            src.sendSuccess(() -> Component.literal("Gave full Apex Supercars kit!"), true);
            return 1;
        }
        return 0;
    }
}
