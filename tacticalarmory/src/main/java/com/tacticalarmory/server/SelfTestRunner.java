package com.tacticalarmory.server;

import com.tacticalarmory.TacticalArmoryMod;
import com.tacticalarmory.destruction.CollapsedStructureEntity;
import com.tacticalarmory.destruction.DentMath;
import com.tacticalarmory.destruction.WorldDentManager;
import com.tacticalarmory.gun.GunSpec;
import com.tacticalarmory.injury.HitZone;
import com.tacticalarmory.injury.HitZoneCalculator;
import com.tacticalarmory.injury.MobInjuryManager;
import com.tacticalarmory.injury.MobInjuryState;
import com.tacticalarmory.injury.RagdollCorpseEntity;
import com.tacticalarmory.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Skeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

public class SelfTestRunner {
    private boolean ran = false;

    @SubscribeEvent
    public void onServerTick(TickEvent.ServerTickEvent event) {
        if (ran || event.phase != TickEvent.Phase.END) return;
        ran = true;

        MinecraftServer server = event.getServer();
        ServerLevel level = server.overworld();

        try {
            if (ModItems.M4A1.get() == null || ModItems.GLOCK19.get() == null
                    || ModItems.REMINGTON870.get() == null || ModItems.M24.get() == null) {
                throw new IllegalStateException("Gun items failed to register!");
            }

            Skeleton skel = EntityType.SKELETON.create(level);
            if (skel == null) throw new IllegalStateException("Could not create test Skeleton");
            skel.setPos(0, 70, 0);
            skel.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.BOW));
            level.addFreshEntity(skel);

            Vec3 dir = new Vec3(0, 0, 1);
            MobInjuryManager.registerHit(skel, HitZone.LEFT_LEG, new Vec3(0, 70.3, 0), dir);
            if (!MobInjuryManager.getState(skel).isLimping()) {
                throw new IllegalStateException("Skeleton should limp after 1 leg shot");
            }
            MobInjuryManager.registerHit(skel, HitZone.RIGHT_LEG, new Vec3(0, 70.3, 0), dir);
            if (!MobInjuryManager.getState(skel).isCrawling()) {
                throw new IllegalStateException("Skeleton should crawl after 2 leg shots");
            }
            MobInjuryManager.registerHit(skel, HitZone.RIGHT_ARM, new Vec3(0.3, 71.1, 0), dir);
            if (!skel.getMainHandItem().isEmpty()) {
                throw new IllegalStateException("Skeleton should drop bow when arm is shot");
            }
            MobInjuryManager.registerHit(skel, HitZone.CHEST, new Vec3(0, 71.1, 0), dir);
            MobInjuryState chestSt = MobInjuryManager.getState(skel);
            if (!chestSt.chestWounded || chestSt.canUseMeleeAttack()) {
                throw new IllegalStateException("Chest shot must disable attacks and start bleed-out");
            }

            // Spawn persistent ragdoll corpse
            RagdollCorpseEntity.spawnFromLiving(skel, HitZone.HEAD, dir);
            var corpses = level.getEntitiesOfClass(RagdollCorpseEntity.class, new AABB(0, 70, 0, 1, 72, 1).inflate(4));
            if (corpses.isEmpty()) {
                throw new IllegalStateException("Persistent RagdollCorpseEntity failed to spawn!");
            }

            HitZone hz = HitZoneCalculator.classify(0, 71.75, 0, 0, 70, 0, 0.6, 1.99, 0, false);
            if (hz != HitZone.HEAD) {
                throw new IllegalStateException("Head classification mismatch: " + hz);
            }

            BlockPos base = new BlockPos(12, 80, 12);
            level.setBlock(base, Blocks.STONE.defaultBlockState(), 3);
            level.setBlock(base.above(), Blocks.COBBLESTONE.defaultBlockState(), 3);
            level.setBlock(base.above(2), Blocks.OAK_PLANKS.defaultBlockState(), 3);

            WorldDentManager dents = WorldDentManager.get(level);
            int shots = 0;
            while (!level.getBlockState(base).isAir() && shots < 20) {
                dents.applyBulletImpact(level, base, new Vec3(12.5, 80.5, 12.0), Direction.NORTH,
                        new Vec3(0, 0, 1), GunSpec.M24.dentPower);
                shots++;
            }
            if (!level.getBlockState(base).isAir() || !level.getBlockState(base.above()).isAir()
                    || !level.getBlockState(base.above(2)).isAir()) {
                throw new IllegalStateException("Connected column did not collapse together at 40% integrity!");
            }
            var collapsedList = level.getEntitiesOfClass(CollapsedStructureEntity.class,
                    new AABB(base).inflate(4.0));
            if (collapsedList.isEmpty() || collapsedList.get(0).getBlockParts().size() < 3) {
                throw new IllegalStateException("CollapsedStructureEntity missing stacked parts!");
            }
            if (!DentMath.shouldCollapse(0.40F) || DentMath.shouldCollapse(0.41F)) {
                throw new IllegalStateException("DentMath 40% threshold check failed!");
            }

            TacticalArmoryMod.LOGGER.info("SELFTEST OK: v2.0 GeckoLib guns, limp/crawl/bow-drop/chest-bleed, persistent RagdollCorpseEntity, and 3-block collapse passed in {} shots!", shots);
        } catch (Throwable t) {
            TacticalArmoryMod.LOGGER.error("SELFTEST FAILED: {}", t.getMessage(), t);
        } finally {
            server.halt(false);
        }
    }
}
