package com.toonphysics.core;

import com.toonphysics.ToonConfig;
import com.toonphysics.entity.DoodlePropEntity;
import com.toonphysics.entity.PaintedPortalEntity;
import com.toonphysics.registry.ModBlocks;
import com.toonphysics.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Links a newly painted Tunnel or Door either:
 *  1) Straight through a thin solid wall (<= MAX_WALL_TUNNEL_THICKNESS blocks), or
 *  2) Into a freshly generated, same-dimension Cartoon Pocket Studio room inside
 *     nearby loaded chunks so traversal is instant with ZERO loading screen!
 */
public final class ToonPocketManager {
    private static final int ROOM_HALF_W = 8;
    private static final int ROOM_HEIGHT = 9;
    private static final int ROOM_DEPTH = 16;

    private ToonPocketManager() {}

    public static void linkPortal(ServerLevel level, PaintedPortalEntity entry, PocketPhysicsMode requestedMode) {
        Direction facing = entry.getFacing();
        Direction into = facing.getOpposite();
        BlockPos baseAnchor = entry.getAnchorPos();

        // 1. Check if painting through a thin wall (classic Roadrunner cliff tunnel)
        int maxThick = ToonConfig.MAX_WALL_TUNNEL_THICKNESS.get();
        if (facing.getAxis().isHorizontal()) {
            BlockPos foundExitAir = findWallExit(level, baseAnchor, into, maxThick);
            if (foundExitAir != null) {
                BlockPos exitBacking = foundExitAir.relative(facing);
                PaintedPortalEntity exit = createPortalEntity(level, exitBacking, into, entry.getDoodleKind(),
                        entry.getPixels(), entry.getPhysicsMode());
                level.addFreshEntity(exit);
                entry.setLinkedExit(exit.position(), into, false);
                exit.setLinkedExit(entry.position(), facing, false);
                return;
            }
        }

        // 2. Otherwise build a luminous Cartoon Pocket Studio in the SAME dimension!
        ToonStudioSavedData data = ToonStudioSavedData.get(level.getServer());
        int id = data.nextPocketIndex++;
        int maxY = level.getMaxBuildHeight();
        int roomY = maxY >= 240 ? Math.min(maxY - ROOM_HEIGHT - 6, 266) : Math.max(level.getMinBuildHeight() + 8, maxY - ROOM_HEIGHT - 22);
        // Place within ~40-64 blocks so the player's already-loaded chunk radius covers it immediately (zero blackout)
        int offsetX = ((id % 2 == 0) ? 1 : -1) * (36 + ((id / 4) % 2) * 20);
        int offsetZ = (((id / 2) % 2 == 0) ? 1 : -1) * (36 + ((id / 8) % 2) * 20);
        // Avoid colliding with an already-allocated pocket
        int cx = baseAnchor.getX() + offsetX;
        int cz = baseAnchor.getZ() + offsetZ;
        if (Math.abs(baseAnchor.getY() - roomY) < ROOM_HEIGHT + 4) {
            cx += 28;
        }

        BlockPos origin = new BlockPos(cx - ROOM_HALF_W, roomY, cz - 2);
        buildPocketRoom(level, origin, requestedMode);

        // Return portal mounted on the interior north-facing wall (at z = origin.z, facing SOUTH)
        BlockPos returnBacking = new BlockPos(cx, roomY + 1, origin.getZ());
        PaintedPortalEntity returnPortal = createPortalEntity(level, returnBacking, Direction.SOUTH,
                entry.getDoodleKind(), entry.getPixels(), PocketPhysicsMode.NORMAL);
        level.addFreshEntity(returnPortal);

        entry.setLinkedExit(returnPortal.position(), Direction.SOUTH, true);
        returnPortal.setLinkedExit(entry.position(), facing, false);

        ToonStudioSavedData.PocketZone zone = new ToonStudioSavedData.PocketZone(
                id,
                level.dimension().location().toString(),
                origin.offset(1, 0, 1),
                origin.offset(ROOM_HALF_W * 2 - 1, ROOM_HEIGHT, ROOM_DEPTH - 1),
                requestedMode
        );
        data.pockets.add(zone);
        data.setDirty();
    }

    private static BlockPos findWallExit(ServerLevel level, BlockPos anchor, Direction into, int maxThick) {
        // Must have at least 1 solid block directly behind
        if (!level.getBlockState(anchor).isSolid()) return null;
        for (int dist = 1; dist <= maxThick; dist++) {
            BlockPos foot = anchor.relative(into, dist);
            BlockPos head = foot.above();
            if (level.getBlockState(foot).isAir() && level.getBlockState(head).isAir()) {
                // Ensure the block right before this opening is solid
                if (dist >= 1 && level.getBlockState(foot.relative(into.getOpposite())).isSolid()) {
                    return foot;
                }
            }
        }
        return null;
    }

    private static void buildPocketRoom(ServerLevel level, BlockPos origin, PocketPhysicsMode mode) {
        BlockState checker = ModBlocks.TOON_CANVAS_CHECKER.get().defaultBlockState();
        BlockState wall = ModBlocks.TOON_CANVAS_WALL.get().defaultBlockState();
        BlockState sky = ModBlocks.TOON_CANVAS_SKY.get().defaultBlockState();
        BlockState trim = ModBlocks.TOON_CANVAS_TRIM.get().defaultBlockState();
        BlockState air = Blocks.AIR.defaultBlockState();

        int maxX = ROOM_HALF_W * 2;
        BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
        for (int y = 0; y <= ROOM_HEIGHT; y++) {
            for (int z = 0; z <= ROOM_DEPTH; z++) {
                for (int x = 0; x <= maxX; x++) {
                    m.set(origin.getX() + x, origin.getY() + y, origin.getZ() + z);
                    boolean isXEdge = (x == 0 || x == maxX);
                    boolean isZEdge = (z == 0 || z == ROOM_DEPTH);
                    if (y == 0) {
                        level.setBlock(m, (x == 1 || x == maxX - 1 || z == 1 || z == ROOM_DEPTH - 1) ? trim : checker, 2);
                    } else if (y == ROOM_HEIGHT) {
                        level.setBlock(m, sky, 2);
                    } else if (isXEdge || isZEdge) {
                        if (isXEdge && isZEdge) {
                            level.setBlock(m, trim, 2);
                        } else if (y == 1 || y == ROOM_HEIGHT - 1) {
                            level.setBlock(m, trim, 2);
                        } else if (y >= 4 && y <= ROOM_HEIGHT - 2) {
                            level.setBlock(m, sky, 2);
                        } else {
                            level.setBlock(m, wall, 2);
                        }
                    } else {
                        level.setBlock(m, air, 2);
                    }
                }
            }
        }

        // Playful cartoon studio props: elevated bouncy platforms & a central spring trampoline
        for (int dx = -1; dx <= 1; dx++) {
            level.setBlock(origin.offset(ROOM_HALF_W + dx - 4, 3, ROOM_DEPTH - 5), trim, 2);
            level.setBlock(origin.offset(ROOM_HALF_W + dx + 4, 5, ROOM_DEPTH - 7), trim, 2);
        }
        double[][] springSpots = {{0, 8.5}, {-4.0, 6.0}, {4.0, 6.0}};
        for (double[] spot : springSpots) {
            DoodlePropEntity spring = ModEntities.DOODLE_PROP.get().create(level);
            if (spring != null) {
                spring.setPos(origin.getX() + ROOM_HALF_W + 0.5 + spot[0], origin.getY() + 1.0, origin.getZ() + spot[1]);
                spring.setPropKind(DoodleKind.SPRING);
                spring.setPersistentProp(true);
                level.addFreshEntity(spring);
            }
        }
    }

    public static PaintedPortalEntity createPortalEntity(ServerLevel level, BlockPos backing, Direction facing,
                                                         DoodleKind kind, byte[] pixels, PocketPhysicsMode mode) {
        PaintedPortalEntity p = ModEntities.PAINTED_PORTAL.get().create(level);
        if (p == null) throw new IllegalStateException("Failed to create PaintedPortalEntity");
        Vec3 n = Vec3.atLowerCornerOf(facing.getNormal());
        double px = backing.getX() + 0.5 + n.x * 0.53;
        double py = backing.getY();
        double pz = backing.getZ() + 0.5 + n.z * 0.53;
        p.setPos(px, py, pz);
        p.configure(backing, facing, kind, pixels, mode);
        return p;
    }
}
