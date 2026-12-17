package com.portalgun.selftest;

import com.mojang.authlib.GameProfile;
import com.mojang.logging.LogUtils;
import com.portalgun.PortalGunMod;
import com.portalgun.core.PortalColor;
import com.portalgun.core.PortalData;
import com.portalgun.core.PortalManager;
import com.portalgun.core.PortalPhysics;
import com.portalgun.core.PortalPlacement;
import com.portalgun.item.PortalGunItem;
import com.portalgun.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraftforge.common.util.FakePlayer;
import net.minecraftforge.common.util.FakePlayerFactory;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.slf4j.Logger;

import java.util.List;
import java.util.UUID;

/**
 * Automated end-to-end dedicated server self-test (enabled via -Dportalgun.selftest=true).
 * Verifies mod boot, Mixin application, portal gun firing/placement, smart nudging,
 * linking, collision carving mixin, isInWall suppression mixin, wall-to-wall &
 * floor-to-wall momentum-preserving traversal, zero nausea/portal effect, entity
 * & item traversal, backing-block-break collapse, and R-key reload clearing.
 */
@Mod.EventBusSubscriber(modid = PortalGunMod.MOD_ID)
public final class PortalGunSelfTest {
    private static final Logger LOG = LogUtils.getLogger();

    private PortalGunSelfTest() {}

    @SubscribeEvent
    public static void onServerStarted(ServerStartedEvent event) {
        if (!Boolean.getBoolean("portalgun.selftest")) return;
        MinecraftServer server = event.getServer();
        server.execute(() -> run(server));
    }

    private static void run(MinecraftServer server) {
        int failures = 0;
        try {
            ServerLevel level = server.overworld();
            BlockPos origin = new BlockPos(0, 64, 0);

            // Build a clean test chamber: floor, North wall (z = -4, facing SOUTH +Z),
            // and East wall (x = 4, facing WEST -X)
            for (int x = -6; x <= 6; x++) {
                for (int z = -6; z <= 6; z++) {
                    level.setBlock(origin.offset(x, -1, z), Blocks.QUARTZ_BLOCK.defaultBlockState(), 3);
                    for (int y = 0; y <= 5; y++) {
                        level.setBlock(origin.offset(x, y, z), Blocks.AIR.defaultBlockState(), 3);
                    }
                }
            }
            for (int x = -2; x <= 2; x++) {
                for (int y = 0; y <= 3; y++) {
                    level.setBlock(origin.offset(x, y, -4), Blocks.QUARTZ_BLOCK.defaultBlockState(), 3);
                }
            }
            for (int z = -2; z <= 2; z++) {
                for (int y = 0; y <= 3; y++) {
                    level.setBlock(origin.offset(4, y, z), Blocks.QUARTZ_BLOCK.defaultBlockState(), 3);
                }
            }

            FakePlayer player = FakePlayerFactory.get(level, new GameProfile(UUID.randomUUID(), "PortalTester"));
            ItemStack gun = new ItemStack(ModItems.PORTAL_GUN.get());
            player.setPos(0.5, 64.0, 0.5);

            // 1. Place Blue portal on North wall (facing SOUTH) via PortalPlacement (upper-half hit -> auto-nudges down!)
            BlockPos blueHit = origin.offset(0, 1, -4);
            PortalData blue = PortalPlacement.tryCreate(
                level, player.getUUID(), PortalColor.BLUE,
                blueHit, Direction.SOUTH, new Vec3(0.5, 65.8, -3.0), Direction.NORTH, null
            );
            if (blue == null || Math.abs(blue.getCenter().y - 65.0) > 0.01) {
                LOG.error("SELFTEST FAIL [place-blue]: blue={}", blue);
                failures++;
            } else {
                PortalManager.placePortal(level, blue);
                LOG.info("SELFTEST PLACE BLUE ok at {}", blue.getCenter());
            }

            // 2. While UNLINKED, collision must stay SOLID
            if (blue != null) {
                boolean empty = level.getBlockState(origin.offset(0, 0, -4))
                    .getCollisionShape(level, origin.offset(0, 0, -4), CollisionContext.of(player))
                    .isEmpty();
                if (empty) {
                    LOG.error("SELFTEST FAIL [unlinked-solid]: unlinked portal carved wall!");
                    failures++;
                } else {
                    LOG.info("SELFTEST UNLINKED SOLID ok");
                }
            }

            // 3. Place Orange portal on East wall (facing WEST)
            BlockPos orangeHit = origin.offset(4, 0, 0);
            PortalData orange = PortalPlacement.tryCreate(
                level, player.getUUID(), PortalColor.ORANGE,
                orangeHit, Direction.WEST, new Vec3(4.0, 64.2, 0.5), Direction.EAST, blue
            );
            if (orange == null) {
                LOG.error("SELFTEST FAIL [place-orange]: failed to place orange portal");
                failures++;
            } else {
                PortalManager.placePortal(level, orange);
                LOG.info("SELFTEST PLACE ORANGE ok at {}", orange.getCenter());
            }

            // 4. Verify overlap rejection on the exact same backing block
            PortalData overlap = PortalPlacement.tryCreate(
                level, player.getUUID(), PortalColor.ORANGE,
                blueHit, Direction.SOUTH, new Vec3(0.5, 65.2, -3.0), Direction.NORTH, blue
            );
            if (overlap != null) {
                LOG.error("SELFTEST FAIL [overlap]: allowed overlapping orange portal on blue portal");
                failures++;
            } else {
                LOG.info("SELFTEST OVERLAP REJECT ok");
            }

            // 5. Verify Mixin collision carving & isInWall suppression when linked!
            if (blue != null && orange != null) {
                player.setPos(0.5, 64.0, -2.6);
                boolean carved = level.getBlockState(origin.offset(0, 0, -4))
                    .getCollisionShape(level, origin.offset(0, 0, -4), CollisionContext.of(player))
                    .isEmpty();
                if (!carved) {
                    LOG.error("SELFTEST FAIL [mixin-carve]: BlockStateBaseMixin did not carve linked doorway!");
                    failures++;
                } else {
                    LOG.info("SELFTEST MIXIN CARVE ok");
                }
                player.setPos(0.5, 64.0, -3.2);
                if (player.isInWall()) {
                    LOG.error("SELFTEST FAIL [mixin-isinwall]: EntityMixin did not suppress suffocation in doorway!");
                    failures++;
                } else {
                    LOG.info("SELFTEST MIXIN ISINWALL ok");
                }
            }

            // 6. Wall-to-wall seamless traversal (Zombie walks North into Blue, exits West out of Orange, zero nausea)
            if (blue != null && orange != null) {
                Zombie z = EntityType.ZOMBIE.create(level);
                if (z != null) {
                    z.setPos(0.5, 64.0, -2.7);
                    z.xo = 0.5; z.yo = 64.0; z.zo = -2.7;
                    z.setDeltaMovement(0.0, 0.0, -0.5);
                    level.addFreshEntity(z);
                    PortalPhysics.tickServerLevel(level, PortalManager.getPortals(level));
                    // Step across the plane z = -3.0
                    z.setPos(0.5, 64.0, -3.05);
                    PortalPhysics.tickServerLevel(level, PortalManager.getPortals(level));
                    if (z.getX() < 3.0 || z.getDeltaMovement().x > -0.45 || z.hasEffect(MobEffects.CONFUSION)) {
                        LOG.error("SELFTEST FAIL [wall-traverse]: zombie pos={} vel={} confusion={}",
                            z.position(), z.getDeltaMovement(), z.hasEffect(MobEffects.CONFUSION));
                        failures++;
                    } else {
                        LOG.info("SELFTEST WALL TRAVERSE ok: pos={} vel={} (no portal effect)",
                            z.position(), z.getDeltaMovement());
                    }
                    z.discard();
                }
            }

            // 7. Floor-to-wall momentum fling ("speedy thing goes in, speedy thing comes out")
            PortalData floorBlue = PortalPlacement.tryCreate(
                level, player.getUUID(), PortalColor.BLUE,
                origin.offset(-2, -1, 0), Direction.UP, new Vec3(-1.5, 64.0, 0.5), Direction.NORTH, orange
            );
            if (floorBlue != null && orange != null) {
                PortalManager.placePortal(level, floorBlue);
                ItemEntity item = new ItemEntity(level, floorBlue.getCenter().x, 64.6, floorBlue.getCenter().z,
                    new ItemStack(Items.DIAMOND));
                item.xo = floorBlue.getCenter().x; item.yo = 64.6; item.zo = floorBlue.getCenter().z;
                item.setDeltaMovement(0.0, -2.2, 0.0);
                level.addFreshEntity(item);
                PortalPhysics.tickServerLevel(level, PortalManager.getPortals(level));
                item.setPos(floorBlue.getCenter().x, 63.7, floorBlue.getCenter().z);
                PortalPhysics.tickServerLevel(level, PortalManager.getPortals(level));
                if (item.getDeltaMovement().x > -2.0 || Math.abs(item.getX() - orange.getCenter().x) > 1.0) {
                    LOG.error("SELFTEST FAIL [floor-fling]: item pos={} vel={}", item.position(), item.getDeltaMovement());
                    failures++;
                } else {
                    LOG.info("SELFTEST FLOOR-TO-WALL FLING ok: item vel={} (conserved 2.2 b/t!)", item.getDeltaMovement());
                }
                item.discard();
            } else {
                LOG.error("SELFTEST FAIL [floor-place]: could not place floor portal");
                failures++;
            }

            // 8. Firing via PortalGunItem (Blue & Orange) + backing block break + R-key reload clear
            PortalManager.clearOwned(level, player.getUUID());
            player.setPos(0.5, 64.0, 0.5);
            player.setYRot(180.0f); // Facing North (-Z) toward quartz wall at z = -4
            player.setXRot(0.0f);
            player.getCooldowns().removeCooldown(gun.getItem());
            boolean firedBlue = PortalGunItem.firePortal(player, gun, PortalColor.BLUE);
            for (int t = 0; t < 4; t++) {
                List<net.minecraft.world.entity.Entity> bolts = level.getEntities((net.minecraft.world.entity.Entity) null,
                    player.getBoundingBox().inflate(20), e -> e instanceof com.portalgun.entity.PortalBoltEntity);
                bolts.forEach(net.minecraft.world.entity.Entity::tick);
            }
            if (!firedBlue || PortalManager.getOwned(level, player.getUUID(), PortalColor.BLUE) == null) {
                LOG.error("SELFTEST FAIL [gun-fire-blue]: fired={} portal={}", firedBlue,
                    PortalManager.getOwned(level, player.getUUID(), PortalColor.BLUE));
                failures++;
            } else {
                LOG.info("SELFTEST GUN FIRE BLUE ok");
            }

            // Break backing block -> verify isStillSupported returns false
            PortalData activeBlue = PortalManager.getOwned(level, player.getUUID(), PortalColor.BLUE);
            if (activeBlue != null) {
                BlockPos back = activeBlue.getBackingBlocks().get(0);
                level.setBlock(back, Blocks.AIR.defaultBlockState(), 3);
                if (PortalPlacement.isStillSupported(level, activeBlue)) {
                    LOG.error("SELFTEST FAIL [support-check]: portal remained valid after breaking backing block!");
                    failures++;
                } else {
                    LOG.info("SELFTEST BACKING-BREAK COLLAPSE CHECK ok");
                }
            }

            // Fire orange at East wall and reload (R) -> must clear all portals
            player.getCooldowns().removeCooldown(gun.getItem());
            player.setYRot(-90.0f); // Facing East (+X)
            PortalGunItem.firePortal(player, gun, PortalColor.ORANGE);
            for (int t = 0; t < 4; t++) {
                List<net.minecraft.world.entity.Entity> bolts = level.getEntities((net.minecraft.world.entity.Entity) null,
                    player.getBoundingBox().inflate(20), e -> e instanceof com.portalgun.entity.PortalBoltEntity);
                bolts.forEach(net.minecraft.world.entity.Entity::tick);
            }
            player.getCooldowns().removeCooldown(gun.getItem());
            int cleared = PortalGunItem.reloadPortals(player, gun);
            if (cleared < 2 || !PortalManager.getPortals(level).isEmpty() || PortalGunItem.getColorState(gun) != 0) {
                LOG.error("SELFTEST FAIL [reload]: cleared={} remaining={} colorState={}",
                    cleared, PortalManager.getPortals(level).size(), PortalGunItem.getColorState(gun));
                failures++;
            } else {
                LOG.info("SELFTEST RELOAD (R) ok: cleared {} portals, gun reset to idle", cleared);
            }

            if (failures == 0) {
                LOG.info("SELFTEST OK: all Portal Gun placement, Mixin collision carving, isInWall, wall-to-wall, floor-to-wall fling, zero-nausea, firing, support-check, and reload tests passed");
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
