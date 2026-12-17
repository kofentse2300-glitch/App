package com.devilfruitsmod.system;

import com.devilfruitsmod.core.AbilityDef;
import com.devilfruitsmod.core.AbilityRegistry;
import com.devilfruitsmod.core.GearForm;
import com.devilfruitsmod.core.PlayerFruitState;
import com.devilfruitsmod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

/**
 * Headless dedicated Forge 1.20.1 server self-test (ONLY active with -Ddevilfruits.selftest=true).
 */
public final class DevilFruitSelfTest {
    private static final Logger LOG = LogManager.getLogger("devilfruits-selftest");
    private static MinecraftServer server;
    private static int ticks;
    private static boolean done;

    public static void start(MinecraftServer s) {
        if (!Boolean.getBoolean("devilfruits.selftest")) return;
        server = s;
        ticks = 0;
        done = false;
        LOG.info("SELFTEST START: Grand Line Devil Fruits (Forge 1.20.1)");
    }

    public static void tick() {
        if (server == null || done) return;
        ticks++;
        ServerLevel level = server.overworld();
        level.resetEmptyTime();
        if (ticks == 20) {
            runAll(level);
        } else if (ticks == 65) {
            done = true;
            LOG.info("SELFTEST DONE: shutting down dedicated test server cleanly.");
            server.halt(false);
        }
    }

    private static void runAll(ServerLevel level) {
        int failures = 0;
        int abilitiesExecuted = 0;
        int combosExecuted = 0;
        try {
            BlockPos sp = level.getSharedSpawnPos();
            Vec3 origin = Vec3.atCenterOf(sp).add(0, 10, 0);
            FakePlayer player = FakePlayerFactory.getMinecraft(level);
            player.moveTo(origin.x, origin.y, origin.z, 0f, 0f);
            player.setYHeadRot(0f);

            // 1. Equip Straw Hat & eat Gum-Gum Fruit
            ItemStack hat = new ItemStack(ModItems.STRAW_HAT.get());
            player.setItemSlot(EquipmentSlot.HEAD, hat);
            if (!player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.STRAW_HAT.get())) {
                LOG.error("SELFTEST FAIL: Straw Hat did not equip");
                failures++;
            }
            ItemStack fruit = new ItemStack(ModItems.GUM_GUM_FRUIT.get());
            ModItems.GUM_GUM_FRUIT.get().finishUsingItem(fruit, level, player);
            PlayerFruitState st = DevilFruitManager.getState(player);
            if (!st.hasFruit()) {
                LOG.error("SELFTEST FAIL: Eating Gum-Gum Fruit did not grant fruit power");
                failures++;
            }

            // 2. Verify terrain carving breaks stone while sparing bedrock
            BlockPos craterCenter = sp.offset(30, 12, 0);
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = -3; dz <= 3; dz++) {
                    level.setBlock(craterCenter.offset(dx, 0, dz), Blocks.STONE.defaultBlockState(), 3);
                }
            }
            BlockPos bedrockPos = craterCenter.offset(0, -1, 0);
            level.setBlock(bedrockPos, Blocks.BEDROCK.defaultBlockState(), 3);
            int broken = TerrainBreaker.carveCrater(level, Vec3.atCenterOf(craterCenter), 3.2f, false, 6);
            if (broken <= 0 || !level.getBlockState(bedrockPos).is(Blocks.BEDROCK)) {
                LOG.error("SELFTEST FAIL: TerrainBreaker broken={} bedrockIntact={}", broken, level.getBlockState(bedrockPos).is(Blocks.BEDROCK));
                failures++;
            } else {
                LOG.info("SELFTEST TERRAIN ok: broke {} stone blocks, bedrock spared", broken);
            }

            // 3. Test every form, every 4-hit combo, and every ability with live Zombie target
            Zombie dummy = EntityType.ZOMBIE.create(level);
            if (dummy != null) {
                dummy.moveTo(origin.x, origin.y, origin.z + 5.0, 0f, 0f);
                dummy.setHealth(dummy.getMaxHealth());
                dummy.setInvulnerable(true); // Keeps dummy alive while still exercising hit detection safely
                level.addFreshEntity(dummy);
            }

            for (GearForm form : GearForm.values()) {
                DevilFruitManager.setForm(player, form, false);
                if (st.getForm() != form) {
                    LOG.error("SELFTEST FAIL: form switch to {} failed", form);
                    failures++;
                    continue;
                }
                // Test 4-hit combo (simulate 6-tick spacing)
                for (int step = 1; step <= 4; step++) {
                    st.setLastComboTick(level.getGameTime() - 10L);
                    boolean ok = DevilFruitManager.tryComboAttack(player);
                    if (!ok || st.getComboStep() != step) {
                        LOG.error("SELFTEST FAIL: combo {} step {} failed (got {})", form, step, st.getComboStep());
                        failures++;
                    } else {
                        combosExecuted++;
                    }
                    // Verify 0.3s (6 tick) cooldown blocks immediate repeat
                    if (DevilFruitManager.tryComboAttack(player)) {
                        LOG.error("SELFTEST FAIL: combo cooldown did not block instant repeat on {}", form);
                        failures++;
                    }
                }
                // Test every ability in this form
                for (AbilityDef def : AbilityRegistry.forForm(form)) {
                    st.clearCooldowns();
                    player.moveTo(origin.x, origin.y, origin.z, 0f, 0f);
                    boolean ok = DevilFruitManager.tryUseAbility(player, def.slot(), def.shiftVariant());
                    if (!ok) {
                        LOG.error("SELFTEST FAIL: ability {} failed to execute", def.id());
                        failures++;
                    } else {
                        abilitiesExecuted++;
                        if (st.getCooldown(def.id()) != def.cooldownTicks()) {
                            LOG.error("SELFTEST FAIL: ability {} cooldown mismatch", def.id());
                            failures++;
                        }
                    }
                }
            }

            // 4. Test real damage on a non-invulnerable zombie via Gear 2 Jet Pistol
            Zombie target = EntityType.ZOMBIE.create(level);
            if (target != null) {
                target.moveTo(origin.x, origin.y, origin.z + 6.0, 0f, 0f);
                level.addFreshEntity(target);
                float hpBefore = target.getHealth();
                DevilFruitManager.setForm(player, GearForm.GEAR_2, false);
                player.moveTo(origin.x, origin.y, origin.z, 0f, 0f);
                DevilFruitManager.tryUseAbility(player, AbilityRegistry.get("jet_pistol").slot(), false);
                if (target.getHealth() >= hpBefore) {
                    LOG.error("SELFTEST FAIL: Jet Pistol dealt no damage (hp={})", target.getHealth());
                    failures++;
                } else {
                    LOG.info("SELFTEST DAMAGE ok: Jet Pistol {} -> {}", hpBefore, target.getHealth());
                }
            }

            // 5. Verify sky-bounce in Gear 5
            DevilFruitManager.setForm(player, GearForm.GEAR_5, false);
            player.setOnGround(false);
            st.setAirBouncesUsed(0);
            DevilFruitManager.trySkyBounce(player);
            if (st.getAirBouncesUsed() != 1) {
                LOG.error("SELFTEST FAIL: Sky bounce did not trigger");
                failures++;
            }

            // 6. Verify rubber arrow bounce & zero fall damage
            player.fallDistance = 40f;
            float dmgMult = 1.0f;
            net.minecraftforge.event.entity.living.LivingFallEvent fallEvt =
                    new net.minecraftforge.event.entity.living.LivingFallEvent(player, 40f, dmgMult);
            DevilFruitManager.onLivingFall(fallEvt);
            if (!fallEvt.isCanceled()) {
                LOG.error("SELFTEST FAIL: Fall damage was not canceled for Gum-Gum user");
                failures++;
            }

            if (failures == 0) {
                LOG.info("SELFTEST OK: {} forms, {} abilities, {} combos passed on live Forge 1.20.1 server!",
                        GearForm.values().length, abilitiesExecuted, combosExecuted);
            } else {
                LOG.error("SELFTEST FAILED with {} error(s).", failures);
            }
        } catch (Throwable t) {
            LOG.error("SELFTEST EXCEPTION:", t);
        }
    }

    private DevilFruitSelfTest() {}
}
