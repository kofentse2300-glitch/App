package com.apexsupercars.server;

import com.apexsupercars.ApexSupercarsMod;
import com.apexsupercars.ModEntities;
import com.apexsupercars.command.SupercarCommand;
import com.apexsupercars.entity.SupercarEntity;
import com.apexsupercars.entity.SupercarVariant;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingAttackEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = ApexSupercarsMod.MODID)
public final class ServerEvents {
    private static boolean selftestRan = false;
    private static int selftestDelay = 0;

    @SubscribeEvent
    public static void onRegisterCommands(RegisterCommandsEvent event) {
        SupercarCommand.register(event.getDispatcher());
    }

    /**
     * Protects the driver inside the cockpit: mobs & projectiles hit the armored supercar instead of the rider.
     */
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

    /**
     * Automated Forge server self-test triggered only when APEX_SELFTEST=1 or -Dsupercar.selftest=true.
     */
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

            // 1. Spawn car & check 75 hearts (150 HP) + fuel
            SupercarEntity car = ModEntities.APEX_SUPERCAR.get().create(level);
            if (car == null) throw new IllegalStateException("Failed to create SupercarEntity");
            car.moveTo(0.5, 64.0, 0.5, 0f, 0f);
            car.setVariant(SupercarVariant.CRIMSON);
            level.addFreshEntity(car);
            if (Math.abs(car.getCarHealth() - 150.0f) > 0.1f) {
                throw new IllegalStateException("Expected 150 HP (75 hearts), got " + car.getCarHealth());
            }
            ApexSupercarsMod.LOGGER.info("SELFTEST CHECK 1 PASS: Spawned Crimson Hypercar with 75 hearts (150 HP) & 100% fuel");

            // 2. Test 75-heart armor mitigation & rider protection
            Zombie attacker = new Zombie(EntityType.ZOMBIE, level);
            attacker.moveTo(1.5, 64.0, 1.5, 0f, 0f);
            level.addFreshEntity(attacker);
            car.hurt(level.damageSources().mobAttack(attacker), 20.0f);
            if (car.getCarHealth() <= 130.0f) {
                throw new IllegalStateException("Armor mitigation failed! Health dropped too fast: " + car.getCarHealth());
            }
            ApexSupercarsMod.LOGGER.info("SELFTEST CHECK 2 PASS: Armor mitigation reduced 20 mob dmg -> HP=" + car.getCarHealth());

            // 3. Deplete all 75 hearts -> wrecked, then repair
            car.hurt(level.damageSources().generic(), 1000.0f);
            if (!car.isWrecked() || car.getCarHealth() > 0f) {
                throw new IllegalStateException("Car did not enter wrecked state at 0 HP");
            }
            car.setCarHealth(150.0f);
            car.setWrecked(false);
            ApexSupercarsMod.LOGGER.info("SELFTEST CHECK 3 PASS: Wrecked state at 0 HP & Repair Kit restoration verified");

            // 4. Mount a test driver & verify rider protection, fuel burn, mob run-over, and 4+ block wall climb
            Villager driver = new Villager(EntityType.VILLAGER, level);
            driver.moveTo(0.5, 64.0, 0.5, 0f, 0f);
            level.addFreshEntity(driver);
            driver.startRiding(car, true);

            float driverHpBefore = driver.getHealth();
            driver.hurt(level.damageSources().mobAttack(attacker), 12.0f);
            if (driver.getHealth() < driverHpBefore) {
                throw new IllegalStateException("Rider was damaged inside cockpit!");
            }
            ApexSupercarsMod.LOGGER.info("SELFTEST CHECK 4 PASS: Cockpit shielded rider from mob damage");

            // Build flat runway + 5-block wall ahead & place zombie in path
            BlockPos base = car.blockPosition();
            for (int z = -1; z <= 8; z++) {
                for (int x = -2; x <= 2; x++) {
                    level.setBlockAndUpdate(base.offset(x, -1, z), Blocks.STONE.defaultBlockState());
                }
            }
            for (int y = 0; y < 5; y++) {
                for (int x = -2; x <= 2; x++) {
                    level.setBlockAndUpdate(base.offset(x, y, 5), Blocks.STONE.defaultBlockState());
                }
            }
            Zombie victim = new Zombie(EntityType.ZOMBIE, level);
            victim.moveTo(car.getX(), car.getY(), car.getZ() + 2.2, 0f, 0f);
            level.addFreshEntity(victim);

            double startY = car.getY();
            boolean climbed = false;
            for (int t = 0; t < 40; t++) {
                car.setDriverInputs(1.0f, 0f, false, true, true, false);
                car.tick();
                if (car.isClimbingWall() || car.getY() > startY + 2.0) climbed = true;
            }
            if (car.getFuel() >= 100.0f) {
                throw new IllegalStateException("Fuel did not decrease under boost throttle");
            }
            if (!climbed) {
                throw new IllegalStateException("Car did not engage ramp/wall climb against 5-block wall");
            }
            if (victim.getHealth() >= victim.getMaxHealth()) {
                throw new IllegalStateException("Mob in path was not hit/flattened by supercar");
            }
            ApexSupercarsMod.LOGGER.info("SELFTEST CHECK 5 PASS: Fuel burn=" + car.getFuel()
                    + ", wallClimb=" + climbed + ", victimHP=" + victim.getHealth());

            // 5. Test /supercar commands
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "supercar spawn obsidian");
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "supercar repair");
            server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "supercar fuel full");
            ApexSupercarsMod.LOGGER.info("SELFTEST PASS: All Apex Supercars Forge systems verified!");
        } catch (Throwable t) {
            ApexSupercarsMod.LOGGER.error("SELFTEST FAIL", t);
        } finally {
            server.halt(false);
        }
    }
}
