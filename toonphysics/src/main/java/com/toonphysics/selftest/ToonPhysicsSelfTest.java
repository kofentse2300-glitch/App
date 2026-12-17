package com.toonphysics.selftest;

import com.toonphysics.ToonPhysicsMod;
import com.toonphysics.core.AnimationProfile;
import com.toonphysics.core.CartoonPhysicsManager;
import com.toonphysics.core.DoodleKind;
import com.toonphysics.core.EntityCartoonState;
import com.toonphysics.core.MobRigConfig;
import com.toonphysics.core.PaintedPortalPhysics;
import com.toonphysics.core.PocketPhysicsMode;
import com.toonphysics.core.RugPullManager;
import com.toonphysics.core.ShapeRecognizer;
import com.toonphysics.core.ToonPocketManager;
import com.toonphysics.core.ToonStudioSavedData;
import com.toonphysics.entity.DoodleCreatureEntity;
import com.toonphysics.entity.DoodlePropEntity;
import com.toonphysics.entity.PaintedPortalEntity;
import com.toonphysics.item.InkBrushItem;
import com.toonphysics.registry.ModBlocks;
import com.toonphysics.registry.ModEntities;
import com.toonphysics.registry.ModItems;
import com.toonphysics.registry.ModParticles;
import com.toonphysics.registry.ModSounds;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.slf4j.Logger;

import java.util.List;

/**
 * Automated end-to-end verification executed inside a live Forge 1.20.1 dedicated server
 * when launched with -Dtoonphysics.selftest=true. Halts the server cleanly on completion.
 */
public final class ToonPhysicsSelfTest {
    private static final Logger LOG = ToonPhysicsMod.LOGGER;

    private ToonPhysicsSelfTest() {}

    public static void run(MinecraftServer server) {
        try {
            ServerLevel level = server.overworld();
            testRegistries();
            testMalletSquashAndRecovery(level);
            testPinwheelAndWallSplat(level);
            testCoyoteTimeSuspension(level);
            testStudioRigAndAnimPersistence(server);
            testRugPullAndRestore(level);
            testLivingDoodleAndProps(level);
            testSeamlessPaintedTunnelAndPocket(level);
            LOG.info("SELFTEST OK: all Toon Physics registries, mallet squash, coyote hang, rig/anim persistence, rug-pull collapse+restore, living doodles/props, mixin carve/isInWall, and seamless painted tunnel pocket tests passed");
        } catch (Throwable t) {
            LOG.error("SELFTEST FAIL: {}", t.getMessage(), t);
        } finally {
            server.halt(false);
        }
    }

    private static void check(boolean cond, String msg) {
        if (!cond) throw new AssertionError(msg);
    }

    private static void testRegistries() {
        check(ModItems.GIANT_MALLET.isPresent(), "GIANT_MALLET missing");
        check(ModItems.INK_BRUSH.isPresent(), "INK_BRUSH missing");
        check(ModItems.STUDIO_WRENCH.isPresent(), "STUDIO_WRENCH missing");
        check(ModBlocks.TOON_CANVAS_CHECKER.isPresent(), "TOON_CANVAS_CHECKER missing");
        check(ModEntities.RUG_PULL_BLOCK.isPresent(), "RUG_PULL_BLOCK missing");
        check(ModEntities.PAINTED_PORTAL.isPresent(), "PAINTED_PORTAL missing");
        check(ModEntities.DOODLE_CREATURE.isPresent(), "DOODLE_CREATURE missing");
        check(ModEntities.DOODLE_PROP.isPresent(), "DOODLE_PROP missing");
        check(ModParticles.TOON_STAR.isPresent(), "TOON_STAR missing");
        check(ModSounds.MALLET_BONK.isPresent(), "MALLET_BONK missing");
        check(ModSounds.WALL_SPLAT.isPresent(), "WALL_SPLAT missing");
        check(ModSounds.SKID_SCREECH.isPresent(), "SKID_SCREECH missing");
        check(ModSounds.PINWHEEL_WHOOSH.isPresent(), "PINWHEEL_WHOOSH missing");
        check(ModSounds.AIR_STOMP.isPresent(), "AIR_STOMP missing");
        LOG.info("SELFTEST REGISTRIES ok (including v2 sounds)");
    }

    private static void testMalletSquashAndRecovery(ServerLevel level) {
        Zombie z = EntityType.ZOMBIE.create(level);
        check(z != null, "Failed to spawn test zombie");
        z.setPos(10.5, 65.0, 10.5);
        level.addFreshEntity(z);
        float hpBefore = z.getHealth();
        int hits = CartoonPhysicsManager.executeMalletSlamImpact(level, z, new Vec3(10.5, 65.0, 10.5));
        check(hits == 0, "Attacker must not self-hit");

        Zombie victim = EntityType.ZOMBIE.create(level);
        check(victim != null, "Failed to spawn victim zombie");
        victim.setPos(12.0, 65.0, 10.5);
        level.addFreshEntity(victim);
        int vHits = CartoonPhysicsManager.executeMalletSlamImpact(level, z, new Vec3(11.8, 65.0, 10.5));
        check(vHits >= 1, "Mallet slam should hit victim");
        EntityCartoonState st = CartoonPhysicsManager.peekState(victim.getId());
        check(st != null && st.isPancaked() && st.scaleY < 0.25F, "Victim should be pancake squashed");
        check(victim.getHealth() < hpBefore, "Victim should take slam damage");

        // Tick down to unsquash recovery
        st.squashedTicks = 2;
        for (int i = 0; i < 4; i++) {
            CartoonPhysicsManager.tickTrackedLivingEntities(level);
        }
        check(!st.isPancaked(), "Victim should elastic-unsquash after timer ends");
        z.discard();
        victim.discard();
        LOG.info("SELFTEST MALLET SQUASH ok (hits={}, dmg={})", vHits, hpBefore - victim.getHealth());
    }

    private static void testPinwheelAndWallSplat(ServerLevel level) {
        Zombie z = EntityType.ZOMBIE.create(level);
        check(z != null, "Failed to spawn pinwheel test mob");
        z.setPos(18.5, 65.0, 18.5);
        level.addFreshEntity(z);
        CartoonPhysicsManager.launchPinwheel(level, z, new Vec3(1.6, 0.75, 0.0), 30, 3);
        EntityCartoonState st = CartoonPhysicsManager.peekState(z.getId());
        check(st != null && st.pinwheelTicks > 0 && st.bounceCharges >= 2, "launchPinwheel must arm pinwheel flight and bounces");
        CartoonPhysicsManager.splatAgainstWall(level, z, 0.0F, 1.0F);
        check(st.wallSplatTicks > 0 && Math.abs(st.wallNormalZ - 1.0F) < 0.01F, "splatAgainstWall must stick mob with wall normal");
        z.discard();
        LOG.info("SELFTEST PINWHEEL+WALL-SPLAT ok (splatTicks={})", st.wallSplatTicks);
    }

    private static void testCoyoteTimeSuspension(ServerLevel level) {
        Zombie z = EntityType.ZOMBIE.create(level);
        check(z != null, "Failed to spawn coyote test mob");
        z.setPos(25.5, 90.0, 25.5);
        z.setOnGround(false);
        z.setDeltaMovement(0.25, -0.02, 0.0);
        level.addFreshEntity(z);
        EntityCartoonState st = CartoonPhysicsManager.getState(z);
        st.wasOnGround = true;
        CartoonPhysicsManager.tickTrackedLivingEntities(level);
        check(st.isSuspended() && st.coyoteTicksLeft > 0, "Walking off high ledge must trigger coyote hang");
        check(z.getDeltaMovement().y >= -0.03, "Suspended entity must hover instead of plummeting");
        z.discard();
        LOG.info("SELFTEST COYOTE HANG ok (ticksLeft={})", st.coyoteTicksLeft);
    }

    private static void testStudioRigAndAnimPersistence(MinecraftServer server) {
        ToonStudioSavedData data = ToonStudioSavedData.get(server);
        data.globalProfile = AnimationProfile.preset("stepped");
        data.globalProfile.clips.add(AnimationProfile.createSampleWaveClip());
        MobRigConfig rig = MobRigConfig.applyPreset("picasso", List.of("head", "body", "left_arm", "right_leg"), 7L);
        data.speciesRigs.put("minecraft:zombie", rig);
        CompoundTag saved = data.save(new CompoundTag());
        ToonStudioSavedData reloaded = ToonStudioSavedData.load(saved);
        check(reloaded.globalProfile.stepMode.name().equals("ON_TWOS"), "Global stepMode must round-trip");
        check(reloaded.globalProfile.clips.size() == 1, "Custom keyframe clip must round-trip");
        MobRigConfig r2 = reloaded.speciesRigs.get("minecraft:zombie");
        check(r2 != null && "right_leg".equals(r2.getOrCreate("left_arm").swapTarget), "Swapped part must round-trip");
        String json = reloaded.globalProfile.toJson();
        AnimationProfile fromJson = AnimationProfile.fromJson(json);
        check(fromJson != null && fromJson.clips.size() == 1, "Animation JSON export/import must round-trip");
        data.speciesRigs.remove("minecraft:zombie");
        data.globalProfile = AnimationProfile.preset("classic");
        LOG.info("SELFTEST STUDIO RIG+ANIM PERSISTENCE ok");
    }

    private static void testRugPullAndRestore(ServerLevel level) {
        BlockPos start = new BlockPos(40, 64, 40);
        // Build a solid 5x6x2 test turf strip
        for (int dx = -2; dx <= 2; dx++) {
            for (int dz = 0; dz < 6; dz++) {
                level.setBlock(start.offset(dx, 0, dz), Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                level.setBlock(start.offset(dx, -1, dz), Blocks.DIRT.defaultBlockState(), 2);
            }
        }
        RugPullManager.startRugPull(level, null, start, Direction.SOUTH);
        int pulled = 0;
        for (int t = 0; t < 30; t++) {
            pulled += RugPullManager.tickWaves(level);
        }
        check(pulled >= 20, "Rug pull should rip at least 20 blocks (got " + pulled + ")");
        check(level.getBlockState(start).isAir(), "Start surface block should have collapsed to air");
        int restored = RugPullManager.restoreLatest(level);
        check(restored >= 20, "Restore should snap blocks back (got " + restored + ")");
        check(level.getBlockState(start).is(Blocks.GRASS_BLOCK), "Start surface block should be restored to grass");
        LOG.info("SELFTEST RUG PULL+RESTORE ok (pulled={}, restored={})", pulled, restored);
    }

    private static void testLivingDoodleAndProps(ServerLevel level) {
        BlockPos anchor = new BlockPos(60, 65, 60);
        level.setBlock(anchor, Blocks.STONE.defaultBlockState(), 2);
        byte[] custom = ShapeRecognizer.stencilCreature();
        InkBrushItem.paintDoodle(level, null, anchor, Direction.UP, custom, DoodleKind.CREATURE, PocketPhysicsMode.NORMAL);
        List<DoodleCreatureEntity> buddies = level.getEntitiesOfClass(DoodleCreatureEntity.class,
                new net.minecraft.world.phys.AABB(anchor).inflate(4));
        check(!buddies.isEmpty(), "DoodleCreatureEntity must spawn");
        DoodleCreatureEntity buddy = buddies.get(0);
        check(buddy.getPixels().length == ShapeRecognizer.PIXEL_COUNT, "Doodle must retain 16x16 pixel grid");
        buddy.tick();
        buddy.discard();

        for (DoodleKind k : List.of(DoodleKind.ANVIL, DoodleKind.SPRING, DoodleKind.BOMB)) {
            InkBrushItem.paintDoodle(level, null, anchor, Direction.UP, ShapeRecognizer.stencil(k), k, PocketPhysicsMode.NORMAL);
        }
        List<DoodlePropEntity> props = level.getEntitiesOfClass(DoodlePropEntity.class,
                new net.minecraft.world.phys.AABB(anchor).inflate(5));
        check(props.size() >= 3, "All 3 living props (Anvil/Spring/Bomb) must spawn");
        for (DoodlePropEntity pr : props) {
            pr.tick();
            pr.discard();
        }
        LOG.info("SELFTEST LIVING DOODLES+PROPS ok");
    }

    private static void testSeamlessPaintedTunnelAndPocket(ServerLevel level) {
        // Thick 20-block solid cliff so tunnel opens a Cartoon Pocket Studio (same dimension, zero loading!)
        BlockPos backing = new BlockPos(0, 66, -40);
        for (int z = 0; z < 18; z++) {
            for (int y = 0; y < 3; y++) {
                for (int x = -1; x <= 1; x++) {
                    level.setBlock(backing.offset(x, y, -z), Blocks.STONE.defaultBlockState(), 2);
                }
            }
        }
        // Clear space in front of tunnel
        level.setBlock(backing.south(), Blocks.AIR.defaultBlockState(), 2);
        level.setBlock(backing.south().above(), Blocks.AIR.defaultBlockState(), 2);

        InkBrushItem.paintDoodle(level, null, backing, Direction.SOUTH,
                ShapeRecognizer.stencilTunnel(), DoodleKind.TUNNEL, PocketPhysicsMode.BOUNCY_LOW_G);
        List<PaintedPortalEntity> portals = level.getEntitiesOfClass(PaintedPortalEntity.class,
                new net.minecraft.world.phys.AABB(backing).inflate(3));
        check(!portals.isEmpty(), "PaintedPortalEntity must spawn");
        PaintedPortalEntity portal = portals.get(0);
        check(portal.hasLinkedExit() && portal.leadsToPocket(), "Thick-wall tunnel must link to a Cartoon Pocket Studio");

        // Verify Mixin collision carve & isInWall suppression!
        Zombie traveler = EntityType.ZOMBIE.create(level);
        check(traveler != null, "Failed to spawn traveler");
        traveler.setPos(portal.getX(), portal.getY(), portal.getZ() - 0.15);
        traveler.setDeltaMovement(0.0, 0.0, -0.35);
        level.addFreshEntity(traveler);

        BlockState wallState = level.getBlockState(backing);
        boolean carved = wallState.getCollisionShape(level, backing, CollisionContext.of(traveler)).isEmpty();
        check(carved, "BlockStateBaseMixin must carve backing wall collision for entity stepping into painted tunnel");
        check(!traveler.isInWall(), "EntityMixin must suppress isInWall suffocation inside painted doorway");

        // Verify seamless traversal with zero nausea/portal effect & custom physics zone!
        String dimBefore = traveler.level().dimension().location().toString();
        boolean crossed = PaintedPortalPhysics.executeTraverse(level, portal, traveler);
        check(crossed, "executeTraverse must succeed");
        check(traveler.level().dimension().location().toString().equals(dimBefore), "Must stay in same dimension (zero loading screen)");
        check(!traveler.hasEffect(MobEffects.CONFUSION), "Must NOT apply nausea/portal swirl effect");
        PocketPhysicsMode zone = ToonStudioSavedData.get(level.getServer())
                .physicsModeAt(dimBefore, traveler.getX(), traveler.getY() + 0.5, traveler.getZ());
        check(zone == PocketPhysicsMode.BOUNCY_LOW_G, "Destination must be inside BOUNCY_LOW_G pocket zone (got " + zone + ")");
        PocketPhysicsMode cycled = ToonStudioSavedData.get(level.getServer())
                .cyclePocketModeAt(dimBefore, traveler.getX(), traveler.getY() + 0.5, traveler.getZ());
        check(cycled != null && cycled != PocketPhysicsMode.BOUNCY_LOW_G, "cyclePocketModeAt must switch pocket room physics live");
        traveler.discard();
        LOG.info("SELFTEST PAINTED TUNNEL+POCKET ok (dest={}, zone={}, no-nausea)", portal.getExitPos(), zone);
    }
}
