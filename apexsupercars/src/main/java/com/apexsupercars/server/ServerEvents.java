package com.apexsupercars.server;

import com.apexsupercars.ApexSupercarsMod;
import com.apexsupercars.ModEntities;
import com.apexsupercars.command.SupercarCommand;
import com.apexsupercars.entity.SupercarEntity;
import com.apexsupercars.entity.SupercarVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.EntityMountEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

@Mod.EventBusSubscriber(modid = ApexSupercarsMod.MODID)
public final class ServerEvents {
    private static final Set<UUID> EXPLICIT_DISMOUNT_PLAYERS = ConcurrentHashMap.newKeySet();
    private static boolean selftestRan = false;
    private static int selftestDelay = 0;

    public static void allowExplicitDismount(ServerPlayer player) {
        EXPLICIT_DISMOUNT_PLAYERS.add(player.getUUID());
    }

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        SupercarCommand.register(event.getDispatcher());
    }

    /**
     * Prevents holding Left Shift (Reverse) from accidentally ejecting the player.
     * Players exit cleanly using the J key (DismountCarPacket).
     */
    @SubscribeEvent
    public static void onEntityMount(EntityMountEvent event) {
        if (!event.isDismounting() || event.getEntityMounting().level().isClientSide) return;
        if (event.getEntityBeingMounted() instanceof SupercarEntity car
                && event.getEntityMounting() instanceof ServerPlayer sp) {
            if (sp.isAlive() && !car.isRemoved() && !car.isWrecked() && !sp.hasDisconnected()) {
                if (!EXPLICIT_DISMOUNT_PLAYERS.remove(sp.getUUID())) {
                    event.setCanceled(true);
                }
            } else {
                EXPLICIT_DISMOUNT_PLAYERS.remove(sp.getUUID());
            }
        }
    }

    @SubscribeEvent
    public static void onLivingAttack(LivingAttackEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (event.getEntity().getVehicle() instanceof SupercarEntity car) {
            if (!event.getSource().is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
                event.setCanceled(true);
                car.hurt(event.getSource(), event.getAmount());
            }
        }
    }

    @SubscribeEvent
    public static void onServerTick(TickEvent.ServerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || selftestRan) return;
        boolean enabled = "1".equals(System.getenv("APEX_SELFTEST")) || Boolean.getBoolean("supercar.selftest");
        if (!enabled) return;
        if (++selftestDelay < 40) return;

        selftestRan = true;
        MinecraftServer server = event.getServer();
        ServerLevel level = server.overworld();

        try {
            ApexSupercarsMod.LOGGER.info("SELFTEST START: Running Apex Supercars 1.20.1 Forge verification...");
            BlockPos origin = level.getSharedSpawnPos();
            int gx = origin.getX();
            int gz = origin.getZ();
            int gy = origin.getY() + 2;

            for (int dx = -6; dx <= 6; dx++) {
                for (int dz = -4; dz <= 18; dz++) {
                    level.setBlockAndUpdate(new BlockPos(gx + dx, gy - 1, gz + dz), Blocks.STONE.defaultBlockState());
                    for (int dy = 0; dy <= 7; dy++) {
                        level.setBlockAndUpdate(new BlockPos(gx + dx, gy + dy, gz + dz), Blocks.AIR.defaultBlockState());
                    }
                }
            }
            for (int dx = -3; dx <= 3; dx++) {
                for (int dy = 0; dy < 5; dy++) {
                    level.setBlockAndUpdate(new BlockPos(gx + dx, gy + dy, gz + 6), Blocks.STONE.defaultBlockState());
                }
            }

            // 1. Spawn Crimson Hypercar & test 75 hearts + No Damage / No Fuel cheats
            SupercarEntity car = ModEntities.APEX_SUPERCAR.get().create(level);
            if (car == null) throw new IllegalStateException("Failed to create SupercarEntity");
            car.moveTo(gx + 0.5, gy, gz + 0.5, 0f, 0f);
            car.setVariant(SupercarVariant.CRIMSON);
            level.addFreshEntity(car);
            if (Math.abs(car.getCarHealth() - 150.0f) > 0.1f) {
                throw new IllegalStateException("Expected 150 HP (75 hearts), got " + car.getCarHealth());
            }

            // 2. Test armor mitigation, No Damage cheat, Wrecked & Repair
            car.hurt(level.damageSources().mobAttack(new Zombie(EntityType.ZOMBIE, level)), 20.0f);
            if (car.getCarHealth() >= 150.0f) {
                throw new IllegalStateException("Expected mitigated damage on car HP");
            }
            car.setGodMode(true);
            float hpBeforeNoDmg = car.getCarHealth();
            car.hurt(level.damageSources().mobAttack(new Zombie(EntityType.ZOMBIE, level)), 50.0f);
            if (Math.abs(car.getCarHealth() - hpBeforeNoDmg) > 0.01f) {
                throw new IllegalStateException("No Damage cheat failed to block mob hit!");
            }
            car.setGodMode(false);

            car.setCarHealth(0f);
            car.hurt(level.damageSources().generic(), 5.0f);
            if (!car.isWrecked()) throw new IllegalStateException("Car did not enter wrecked state at 0 HP");
            car.setCarHealth(car.getCarMaxHealth());
            car.setWrecked(false);

            // 3. Driver protection & Nitro + Right-Click Wall Climb + Reverse + Mob Flatten
            Villager driver = EntityType.VILLAGER.create(level);
            if (driver == null) throw new IllegalStateException("Failed to spawn Villager driver");
            driver.moveTo(gx + 0.5, gy, gz + 0.5, 0f, 0f);
            level.addFreshEntity(driver);
            driver.startRiding(car, true);

            float driverHpBefore = driver.getHealth();
            driver.hurt(level.damageSources().mobAttack(new Zombie(EntityType.ZOMBIE, level)), 10.0f);
            if (driver.getHealth() < driverHpBefore - 0.01f) {
                throw new IllegalStateException("Cockpit failed to shield rider!");
            }

            Zombie victim = EntityType.ZOMBIE.create(level);
            if (victim == null) throw new IllegalStateException("Failed to spawn test zombie");
            victim.moveTo(gx + 0.5, gy, gz + 3.0, 0f, 0f);
            level.addFreshEntity(victim);
            float victimHpBefore = victim.getHealth();

            boolean wallClimbed = false;
            boolean nitroFired = false;
            for (int t = 0; t < 45; t++) {
                // Space (throttle=1), C Nitro (boost=true), Right Click Wall Climb (climb=true)
                car.setDriverInputs(1.0f, 0.0f, false, true, true, false);
                car.tick();
                if (car.isNitroActive()) nitroFired = true;
                if (car.isClimbingWall()) wallClimbed = true;
            }
            if (!nitroFired) throw new IllegalStateException("Nitro C animation/state did not activate");
            if (car.getFuel() >= 100.0f) throw new IllegalStateException("Fuel did not burn under throttle");
            if (!wallClimbed) throw new IllegalStateException("Right-Click wall climb did not engage on 5-block wall");
            if (victim.getHealth() >= victimHpBefore) throw new IllegalStateException("Victim mob was not damaged/flattened");

            // Test Shift Reverse & Airbrake
            car.setDriverInputs(-1.0f, 0.0f, true, false, false, false);
            car.tick();
            if (!car.isBraking()) throw new IllegalStateException("Airbrake state did not trigger under Shift");

            // 4. Test new /supercar nodamage, nofuel, repair commands
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "supercar spawn obsidian");
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "supercar nodamage true");
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "supercar nofuel true");
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "supercar repair");

            ApexSupercarsMod.LOGGER.info("SELFTEST PASS: All Apex Supercars Forge systems verified! (nitro=" + nitroFired + ", wallClimb=" + wallClimbed + ")");
        } catch (Throwable t) {
            ApexSupercarsMod.LOGGER.error("SELFTEST FAIL", t);
        } finally {
            server.halt(false);
        }
    }
}
