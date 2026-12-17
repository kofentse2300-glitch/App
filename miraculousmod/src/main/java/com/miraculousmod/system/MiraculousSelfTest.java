package com.miraculousmod.system;

import com.miraculousmod.core.ComboEngine;
import com.miraculousmod.core.DragonStance;
import com.miraculousmod.core.MiraculousType;
import com.miraculousmod.core.PlayerMiraculousState;
import com.miraculousmod.entity.MirageDecoyEntity;
import com.miraculousmod.entity.SentimonsterEntity;
import com.miraculousmod.entity.ThrownShieldEntity;
import com.miraculousmod.item.MiraculousSuitItem;
import com.miraculousmod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.TickEvent;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Headless dedicated Forge server self-test (ONLY active with -Dmiraculous.selftest=true).
 */
public final class MiraculousSelfTest {
    private static final Logger LOG = LogManager.getLogger("miraculous-selftest");
    private static MinecraftServer server;
    private static int ticks;
    private static boolean done;

    public static void start(MinecraftServer s) {
        if (!Boolean.getBoolean("miraculous.selftest")) return;
        server = s;
        ticks = 0;
        done = false;
        LOG.info("SELFTEST START: MiraculousMod Forge 1.20.1 live server verification");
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
            BlockPos sp = level.getSharedSpawnPos();
            Vec3 origin = Vec3.atCenterOf(sp).add(0, 1, 0);
            FakePlayer player = FakePlayerFactory.getMinecraft(level);
            player.moveTo(origin.x, origin.y, origin.z, 0f, 0f);
            player.setYHeadRot(0f);

            // 0. Verify Miracle Box gives all 8 jewels
            int countBefore = 0;
            player.getInventory().clearContent();
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(ModItems.MIRACLE_BOX.get()));
            ModItems.MIRACLE_BOX.get().use(level, player, net.minecraft.world.InteractionHand.MAIN_HAND);
            for (MiraculousType t : MiraculousType.values()) {
                if (player.getInventory().countItem(ModItems.JEWELS.get(t).get()) > 0) countBefore++;
            }
            if (countBefore != MiraculousType.values().length) {
                LOG.error("SELFTEST FAIL: MiracleBox granted {}/8 jewels", countBefore);
                failures++;
            } else {
                LOG.info("SELFTEST BOX ok: granted all 8 jewels");
            }

            // Prepare a test stone block for Cataclysm -> Miraculous Ladybug! restoration check
            BlockPos testBlock = sp.offset(6, 2, 0);
            level.setBlock(testBlock, Blocks.STONE_BRICKS.defaultBlockState(), 3);

            // 1. Test all 8 Miraculouses
            for (MiraculousType type : MiraculousType.values()) {
                player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
                player.setItemSlot(EquipmentSlot.CHEST, ItemStack.EMPTY);
                player.setItemSlot(EquipmentSlot.LEGS, ItemStack.EMPTY);
                player.setItemSlot(EquipmentSlot.FEET, ItemStack.EMPTY);

                Zombie dummy = EntityType.ZOMBIE.create(level);
                if (dummy != null) {
                    dummy.setPos(origin.x, origin.y, origin.z + 2.2);
                    dummy.setPersistenceRequired();
                    level.addFreshEntity(dummy);
                }

                // Trigger 48-tick transformation cutscene
                MiraculousManager.beginTransform(player, type);
                PlayerMiraculousState st = MiraculousManager.get(player);
                if (!st.isInCutscene()) {
                    LOG.error("SELFTEST FAIL [{}]: cutscene did not start", type.getId());
                    failures++;
                }
                if (type == MiraculousType.BEE) {
                    // Verify Space-skip after tick 14 completes transform cleanly
                    for (int i = 0; i < MiraculousType.CUTSCENE_SKIP_TICK + 1; i++) {
                        MiraculousManager.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
                    }
                    MiraculousManager.skipCutscene(player);
                } else {
                    for (int i = 0; i < MiraculousType.CUTSCENE_TICKS + 1; i++) {
                        MiraculousManager.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
                    }
                }
                if (st.getActiveType() != type || !(player.getItemBySlot(EquipmentSlot.HEAD).getItem() instanceof MiraculousSuitItem)) {
                    LOG.error("SELFTEST FAIL [{}]: suit did not equip after cutscene", type.getId());
                    failures++;
                } else {
                    LOG.info("SELFTEST TRANSFORM {} ok", type.getId());
                }

                // Verify air-jump flip notification
                st.setAirJumpsUsed(0);
                if (!MovementSystem.notifyAirJump(player)) {
                    LOG.error("SELFTEST FAIL [{}]: notifyAirJump failed", type.getId());
                    failures++;
                }

                // Verify snappy 4-hit Right-Click combo chain & short combo cooldown
                float hpBefore = dummy != null ? dummy.getHealth() : 0f;
                int executed = 0;
                for (int step = 1; step <= 4; step++) {
                    ComboEngine.SwingOutcome out = CombatSystem.performComboSwing(player, type);
                    if (out.status() == ComboEngine.Status.EXECUTED) executed++;
                    if (step < 4) {
                        for (int t = 0; t < 5; t++) st.getCombo().tick();
                    }
                }
                int cd = st.getCombo().getComboCooldownTicks();
                if (executed != 4 || cd <= 0 || cd > ComboEngine.BASE_COMBO_COOLDOWN_TICKS) {
                    LOG.error("SELFTEST FAIL [{}]: combo executed={} cd={}", type.getId(), executed, cd);
                    failures++;
                } else {
                    LOG.info("SELFTEST COMBO {} ok (4/4 hits, cd={}t, dummyHp {}->{})",
                        type.getId(), cd, hpBefore, dummy != null ? dummy.getHealth() : -1);
                }

                // Test R, Z, G canon-accurate abilities
                for (int slot = 0; slot < 3; slot++) {
                    st.getCooldowns().clearAll();
                    boolean ok = AbilitySystem.triggerAbility(player, slot);
                    if (!ok) {
                        LOG.error("SELFTEST FAIL [{}]: ability slot {} failed", type.getId(), slot);
                        failures++;
                    } else {
                        LOG.info("SELFTEST MOVE {} slot={} ok", type.getId(), slot);
                    }
                }

                if (type == MiraculousType.CAT) {
                    st.setCataclysmArmedTicks(40);
                    AbilitySystem.detonateCataclysmBlock(player, st, testBlock);
                    if (!level.getBlockState(testBlock).isAir()) {
                        LOG.error("SELFTEST FAIL [cat]: Cataclysm did not crumble test block");
                        failures++;
                    }
                }
                if (type == MiraculousType.DRAGON && st.getDragonStance() == DragonStance.WIND) {
                    LOG.error("SELFTEST FAIL [dragon]: stance did not shift on Z");
                    failures++;
                }
                if (type == MiraculousType.TURTLE) {
                    int shields = level.getEntitiesOfClass(ThrownShieldEntity.class, player.getBoundingBox().inflate(30)).size();
                    if (shields == 0 || MiraculousManager.getActiveShelterCount() == 0) {
                        LOG.error("SELFTEST FAIL [turtle]: shields={} shelters={}", shields, MiraculousManager.getActiveShelterCount());
                        failures++;
                    }
                }
                if (type == MiraculousType.PEACOCK) {
                    int sentis = level.getEntitiesOfClass(SentimonsterEntity.class, player.getBoundingBox().inflate(30)).size();
                    if (sentis == 0) {
                        LOG.error("SELFTEST FAIL [peacock]: Sentimonster did not spawn");
                        failures++;
                    }
                }
                if (type == MiraculousType.FOX) {
                    int decoys = level.getEntitiesOfClass(MirageDecoyEntity.class, player.getBoundingBox().inflate(30)).size();
                    if (decoys == 0) {
                        LOG.error("SELFTEST FAIL [fox]: Mirage decoy did not spawn");
                        failures++;
                    }
                }

                MiraculousManager.tickWorldEffects(server);

                // Detransform & verify Diamond Helmet restored
                MiraculousManager.toggleTransform(player, type);
                for (int i = 0; i < MiraculousType.DETRANSFORM_TICKS + 1; i++) {
                    MiraculousManager.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
                }
                if (st.getActiveType() != null || !player.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET)) {
                    LOG.error("SELFTEST FAIL [{}]: detransform/restore failed (head={})", type.getId(), player.getItemBySlot(EquipmentSlot.HEAD));
                    failures++;
                }
                if (dummy != null && dummy.isAlive()) dummy.discard();
            }

            // 2. Verify Ladybug "Miraculous Ladybug!" restores the Cataclysm-broken block!
            MiraculousManager.beginTransform(player, MiraculousType.LADYBUG);
            for (int i = 0; i < MiraculousType.CUTSCENE_TICKS + 1; i++) {
                MiraculousManager.onPlayerTick(new TickEvent.PlayerTickEvent(TickEvent.Phase.END, player));
            }
            AbilitySystem.triggerAbility(player, 2); // Lucky Charm
            AbilitySystem.triggerAbility(player, 2); // Armed follow-up: Miraculous Ladybug!
            if (!level.getBlockState(testBlock).is(Blocks.STONE_BRICKS)) {
                LOG.error("SELFTEST FAIL: Miraculous Ladybug did not restore Cataclysm block (got {})", level.getBlockState(testBlock));
                failures++;
            } else {
                LOG.info("SELFTEST REPAIR ok: Miraculous Ladybug restored Cataclysm stone bricks");
            }

            if (failures == 0) {
                LOG.info("SELFTEST OK: all 8 Miraculouses passed 48t transform/skip, air-jump flip, 4-hit combo, canon R/Z/G, Cataclysm repair, entities, and armor restore");
            } else {
                LOG.error("SELFTEST FAILED with {} errors", failures);
            }
        } catch (Throwable t) {
            LOG.error("SELFTEST CRASH", t);
        } finally {
            server.halt(false);
        }
    }
}
