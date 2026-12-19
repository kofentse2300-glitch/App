package com.valentinemod.system;

import com.valentinemod.entity.HeartArrowEntity;
import com.valentinemod.entity.ThrownLovePotionEntity;
import com.valentinemod.registry.ModBiomes;
import com.valentinemod.registry.ModBlocks;
import com.valentinemod.registry.ModEffects;
import com.valentinemod.registry.ModItems;
import com.valentinemod.registry.ModParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Headless dedicated Forge 1.20.1 server self-test (enabled ONLY with -Dvalentinemod.selftest=true).
 */
public final class ValentineSelfTest {
    private static final Logger LOG = LogManager.getLogger("valentinemod-selftest");
    private static MinecraftServer server;
    private static int ticks;
    private static boolean done;

    public static void start(MinecraftServer s) {
        if (!Boolean.getBoolean("valentinemod.selftest")) return;
        server = s;
        ticks = 0;
        done = false;
        LOG.info("SELFTEST START: Amour & Roses Forge 1.20.1 verification");
    }

    public static void tick() {
        if (server == null || done) return;
        ticks++;
        ServerLevel level = server.overworld();
        level.resetEmptyTime();
        if (ticks != 20) return;
        done = true;

        int failures = 0;
        try {
            // 1. Verify Biome registered in dynamic registry
            var biomeReg = level.registryAccess().registryOrThrow(Registries.BIOME);
            if (!biomeReg.containsKey(ModBiomes.ROSEPETAL_SANCTUARY)) {
                LOG.error("SELFTEST FAIL: rosepetal_sanctuary biome missing from registry");
                failures++;
            } else {
                LOG.info("SELFTEST OK [BIOME]: rosepetal_sanctuary registered");
            }

            // 2. Verify Overworld biome source contains rosepetal_sanctuary (Mixin check)
            if (level.getChunkSource().getGenerator().getBiomeSource() instanceof MultiNoiseBiomeSource mnbs) {
                boolean foundInSource = false;
                for (Holder<Biome> h : mnbs.possibleBiomes()) {
                    if (h.is(ModBiomes.ROSEPETAL_SANCTUARY)) {
                        foundInSource = true;
                        break;
                    }
                }
                if (!foundInSource) {
                    LOG.error("SELFTEST FAIL: Overworld MultiNoiseBiomeSource does not include rosepetal_sanctuary");
                    failures++;
                } else {
                    LOG.info("SELFTEST OK [WORLDGEN]: rosepetal_sanctuary injected into Overworld");
                }
            } else {
                LOG.info("SELFTEST INFO [WORLDGEN]: non-multinoise flat test world, skipping source check");
            }

            // 3. Verify registries non-null
            if (ModItems.CUPIDS_BOW.get() == null || ModItems.ROSE_RAPIER.get() == null
                    || ModItems.ROSE_BOUQUET.get() == null || ModItems.LOVE_POTION.get() == null
                    || ModItems.CUPID_HELMET.get() == null || ModBlocks.HEART_LANTERN.get() == null
                    || ModEffects.CHARMED.get() == null || ModEffects.LOVES_GRACE.get() == null
                    || ModParticles.FLOATING_HEART.get() == null || ModParticles.ROSE_PETAL.get() == null) {
                LOG.error("SELFTEST FAIL: registry entry returned null");
                failures++;
            } else {
                LOG.info("SELFTEST OK [REGISTRIES]: items, armor, blocks, effects, particles loaded");
            }

            // 4. Simulate FakePlayer equipping Cupid Seraph Armor, using Bouquet, Rapier, Cupid Bow & Love Potion
            BlockPos sp = level.getSharedSpawnPos();
            Vec3 origin = Vec3.atCenterOf(sp).add(0, 1, 0);
            FakePlayer player = FakePlayerFactory.getMinecraft(level);
            player.moveTo(origin.x, origin.y, origin.z, 0f, 0f);
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(ModItems.CUPID_HELMET.get()));
            player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(ModItems.CUPID_CHESTPLATE.get()));
            player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(ModItems.CUPID_LEGGINGS.get()));
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(ModItems.CUPID_BOOTS.get()));
            int worn = ValentineEvents.countSeraphArmor(player);
            if (worn != 4) {
                LOG.error("SELFTEST FAIL: expected 4 Cupid Seraph armor pieces, saw {}", worn);
                failures++;
            } else {
                LOG.info("SELFTEST OK [ARMOR]: Cupid Seraph full-set detected");
            }

            Zombie dummy = EntityType.ZOMBIE.create(level);
            if (dummy != null) {
                dummy.setPos(origin.x, origin.y, origin.z + 2.0);
                level.addFreshEntity(dummy);
                ItemStack rapier = new ItemStack(ModItems.ROSE_RAPIER.get());
                player.setItemSlot(EquipmentSlot.MAINHAND, rapier);
                ModItems.ROSE_RAPIER.get().hurtEnemy(rapier, dummy, player);
                LOG.info("SELFTEST OK [RAPIER]: petal combo executed");
                dummy.discard();
            }

            ItemStack bouquet = new ItemStack(ModItems.ROSE_BOUQUET.get());
            player.setItemSlot(EquipmentSlot.MAINHAND, bouquet);
            ModItems.ROSE_BOUQUET.get().use(level, player, InteractionHand.MAIN_HAND);
            LOG.info("SELFTEST OK [BOUQUET]: AoE heal cast executed");

            HeartArrowEntity arrow = new HeartArrowEntity(level, player);
            arrow.setPos(origin.x, origin.y + 1.0, origin.z);
            level.addFreshEntity(arrow);
            arrow.discard();
            LOG.info("SELFTEST OK [HEART_ARROW]: entity spawned cleanly");

            ThrownLovePotionEntity pot = new ThrownLovePotionEntity(level, player);
            pot.setPos(origin.x, origin.y + 1.0, origin.z);
            level.addFreshEntity(pot);
            pot.discard();
            LOG.info("SELFTEST OK [LOVE_POTION]: entity spawned cleanly");
        } catch (Throwable t) {
            LOG.error("SELFTEST EXCEPTION", t);
            failures++;
        }

        if (failures == 0) {
            LOG.info("SELFTEST OK: All Amour & Roses checks passed!");
        } else {
            LOG.error("SELFTEST FAILED: {} check(s) failed", failures);
        }
        server.halt(false);
    }

    private ValentineSelfTest() {}
}
