package com.hastemod.world;

import com.hastemod.core.HasteBiome;
import com.hastemod.core.HasteRunState;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public class ShardGenerator {

    public static final class SurfaceSample {
        public final double height;
        public final double normalX;
        public final double normalY;
        public final double normalZ;
        public final double roadCenterX;
        public final double roadHalfWidth;
        public final boolean onRoad;
        public final double distFromRoadCenter;

        public SurfaceSample(double height, double normalX, double normalY, double normalZ,
                             double roadCenterX, double roadHalfWidth, boolean onRoad, double distFromRoadCenter) {
            this.height = height;
            this.normalX = normalX;
            this.normalY = normalY;
            this.normalZ = normalZ;
            this.roadCenterX = roadCenterX;
            this.roadHalfWidth = roadHalfWidth;
            this.onRoad = onRoad;
            this.distFromRoadCenter = distFromRoadCenter;
        }
    }

    public static final class BoostRing {
        public final int id;
        public final double x, y, z;
        public final double radius;
        public final boolean isLoop;

        public BoostRing(int id, double x, double y, double z, double radius, boolean isLoop) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.z = z;
            this.radius = radius;
            this.isLoop = isLoop;
        }
    }

    public static final class SparkNode {
        public final int id;
        public final double x, y, z;

        public SparkNode(int id, double x, double y, double z) {
            this.id = id;
            this.x = x;
            this.y = y;
            this.z = z;
        }
    }

    public static final class GiantMachine {
        public enum Type {
            STARWHEEL_TURBINE,
            DESERT_RAILGUN,
            ZEBRA_REACTOR,
            LAVA_PILLAR,
            CRYSTAL_SPIRE
        }

        public final int id;
        public final Type type;
        public final double x, y, z;
        public final double scale;
        public final float sideSign;

        public GiantMachine(int id, Type type, double x, double y, double z, double scale, float sideSign) {
            this.id = id;
            this.type = type;
            this.x = x;
            this.y = y;
            this.z = z;
            this.scale = scale;
            this.sideSign = sideSign;
        }
    }

    public static final class PropNode {
        public enum Type {
            CLAY_TREE,
            PURPLE_TREE,
            CACTUS,
            BOULDER,
            FIRE_ORB
        }

        public final Type type;
        public final double x, y, z;
        public final double scale;

        public PropNode(Type type, double x, double y, double z, double scale) {
            this.type = type;
            this.x = x;
            this.y = y;
            this.z = z;
            this.scale = scale;
        }
    }

    private static double hash(long seed, int i) {
        long h = seed ^ (i * 0x9E3779B97F4A7C15L);
        h = (h ^ (h >>> 30)) * 0xBF58476D1CE4E5B9L;
        h = (h ^ (h >>> 27)) * 0x94D049BB133111EBL;
        h = h ^ (h >>> 31);
        return ((h & 0xFFFFFF) / (double) 0x1000000);
    }

    public static double getRoadCenterX(long seed, double startX, double relZ) {
        double p1 = hash(seed, 1) * Math.PI * 2.0;
        double p2 = hash(seed, 2) * Math.PI * 2.0;
        // Start straight for the first 45m so the opening vista is crystal-clear!
        double fadeIn = Math.min(1.0, Math.max(0.0, relZ / 45.0));
        return startX + fadeIn * (
                Math.sin(relZ * 0.0068 + p1) * 16.0
                        + Math.sin(relZ * 0.015 + p2) * 7.5
        );
    }

    public static double getRoadBaseY(long seed, HasteBiome biome, double startY, double relZ) {
        double p3 = hash(seed, 3) * Math.PI * 2.0;
        double p4 = hash(seed, 4) * Math.PI * 2.0;
        double fadeIn = Math.min(1.0, Math.max(0.0, relZ / 30.0));

        if (biome == HasteBiome.VOLCANIC) {
            return startY + fadeIn * (
                    Math.sin(relZ * 0.011 + p3) * 11.5
                            + Math.sin(relZ * 0.025 + p4) * 5.0
            );
        } else if (biome == HasteBiome.DESERT) {
            return startY + fadeIn * (
                    Math.sin(relZ * 0.0095 + p3) * 10.5
                            + Math.cos(relZ * 0.021 + p4) * 4.5
            );
        } else {
            return startY + fadeIn * (
                    Math.sin(relZ * 0.0115 + p3) * 10.0
                            + Math.cos(relZ * 0.024 + p4) * 4.8
            );
        }
    }

    public static double getRoadHalfWidth(HasteBiome biome) {
        return biome == HasteBiome.MEADOW ? 12.0 : 10.5;
    }

    public static double rawHeight(long seed, HasteBiome biome, double startX, double startY, double startZ, double wx, double wz) {
        double relZ = wz - startZ;
        double roadX = getRoadCenterX(seed, startX, relZ);
        double dx = wx - roadX;
        double absDx = Math.abs(dx);
        double roadHalf = getRoadHalfWidth(biome);
        double baseH = getRoadBaseY(seed, biome, startY, relZ);

        // Gentle sweeping bank proportional to road curvature
        double dRoadX = getRoadCenterX(seed, startX, relZ + 2.5) - roadX;
        double bank = Math.max(-0.14, Math.min(0.14, dRoadX * 0.14));

        if (absDx <= roadHalf) {
            double t = absDx / roadHalf;
            if (biome.hasHighway) {
                return baseH + dx * bank + t * t * 0.08;
            }
            return baseH + dx * bank * 0.45 - t * t * 0.18;
        }

        double side = absDx - roadHalf;
        double rolling = Math.sin(wz * 0.022 + wx * 0.028 + (seed & 255)) * 6.5
                + Math.cos(wz * 0.048 - wx * 0.019) * 3.2
                + Math.sin(side * 0.045 + wz * 0.012) * 5.8;

        // Smooth blend away from road shoulder so there's zero seam or cliff wall!
        double blend = Math.min(1.0, side / 18.0);
        blend = blend * blend * (3.0 - 2.0 * blend);

        if (biome == HasteBiome.VOLCANIC) {
            // Sweeping volcanic valley flanks rising into dramatic distant basalt peaks
            double ridge = side < 22.0
                    ? -Math.sin((side / 22.0) * Math.PI * 0.5) * 4.5
                    : -4.5 + Math.pow(Math.min(1.0, (side - 22.0) / 110.0), 1.3) * 36.0;
            return baseH + dx * bank + (ridge + rolling * 0.95) * blend;
        } else if (biome == HasteBiome.DESERT) {
            // Massive golden clay dunes & canyon walls stretching to the horizon
            double dune = Math.pow(Math.min(1.0, side / 95.0), 1.15) * 28.0
                    + Math.sin(side * 0.065 + wz * 0.016) * 4.8;
            return baseH + dx * bank * 0.3 + (dune + rolling * 0.8) * blend;
        } else {
            // Vast rolling Sky Meadow hills rising softly into scenic distant peaks
            double hills = Math.pow(Math.min(1.0, side / 120.0), 1.2) * 22.0
                    + Math.sin(side * 0.055) * 5.2;
            return baseH + dx * bank * 0.25 + (hills + rolling * 0.85) * blend;
        }
    }

    public static SurfaceSample sampleSurface(HasteRunState state, double wx, double wz) {
        return sampleSurface(state.seed, state.biome, state.shardStartX, state.shardStartY, state.shardStartZ, wx, wz);
    }

    public static SurfaceSample sampleSurface(long seed, HasteBiome biome, double startX, double startY, double startZ, double wx, double wz) {
        double h = rawHeight(seed, biome, startX, startY, startZ, wx, wz);
        double eps = 0.8;
        double hx = rawHeight(seed, biome, startX, startY, startZ, wx + eps, wz);
        double hxb = rawHeight(seed, biome, startX, startY, startZ, wx - eps, wz);
        double hz = rawHeight(seed, biome, startX, startY, startZ, wx, wz + eps);
        double hzb = rawHeight(seed, biome, startX, startY, startZ, wx, wz - eps);

        double nx = -(hx - hxb) / (2.0 * eps);
        double ny = 1.0;
        double nz = -(hz - hzb) / (2.0 * eps);
        double invLen = 1.0 / Math.sqrt(nx * nx + ny * ny + nz * nz);
        nx *= invLen;
        ny *= invLen;
        nz *= invLen;

        double relZ = wz - startZ;
        double roadCenterX = getRoadCenterX(seed, startX, relZ);
        double roadHalf = getRoadHalfWidth(biome);
        double dist = Math.abs(wx - roadCenterX);

        return new SurfaceSample(h, nx, ny, nz, roadCenterX, roadHalf, dist <= roadHalf, dist);
    }

    public static List<BoostRing> getBoostRings(HasteRunState state, double minRelZ, double maxRelZ) {
        List<BoostRing> list = new ArrayList<>();
        double spacing = state.biome == HasteBiome.VOLCANIC ? 64.0 : (state.biome == HasteBiome.DESERT ? 72.0 : 78.0);
        int startIdx = Math.max(1, (int) Math.floor(minRelZ / spacing));
        int endIdx = (int) Math.ceil(maxRelZ / spacing);

        for (int i = startIdx; i <= endIdx; i++) {
            double relZ = i * spacing;
            if (relZ > state.shardLength - 30.0) continue;
            double wz = state.shardStartZ + relZ;
            double laneBias = i == 1 ? 0.0 : (hash(state.seed, i * 17 + 9) - 0.5) * 8.0;
            double wx = getRoadCenterX(state.seed, state.shardStartX, relZ) + laneBias;
            double surfY = rawHeight(state.seed, state.biome, state.shardStartX, state.shardStartY, state.shardStartZ, wx, wz);
            boolean isLoop = (state.biome == HasteBiome.DESERT && i % 2 == 0);
            double radius = isLoop ? 13.5 : 5.4;
            double lift = isLoop ? 9.5 : 3.2;
            list.add(new BoostRing(i, wx, surfY + lift, wz, radius, isLoop));
        }
        return list;
    }

    public static List<SparkNode> getSparks(HasteRunState state, double minRelZ, double maxRelZ) {
        List<SparkNode> list = new ArrayList<>();
        double spacing = 12.0;
        int startIdx = Math.max(2, (int) Math.floor(minRelZ / spacing));
        int endIdx = (int) Math.ceil(maxRelZ / spacing);

        for (int i = startIdx; i <= endIdx; i++) {
            if (state.collectedSparks.contains(i)) continue;
            double relZ = i * spacing;
            if (relZ > state.shardLength - 20.0) continue;
            int group = i / 5;
            if (hash(state.seed, group * 23 + 7) < 0.22) continue;
            double wz = state.shardStartZ + relZ;
            double arcOffset = Math.sin(group * 1.7 + (state.seed & 15)) * 5.0;
            double wx = getRoadCenterX(state.seed, state.shardStartX, relZ) + arcOffset;
            double surfY = rawHeight(state.seed, state.biome, state.shardStartX, state.shardStartY, state.shardStartZ, wx, wz);
            double arcHeight = 1.6 + Math.abs(Math.sin(i * 0.55)) * 1.4;
            list.add(new SparkNode(i, wx, surfY + arcHeight, wz));
        }
        return list;
    }

    public static List<GiantMachine> getGiantMachines(HasteRunState state, double minRelZ, double maxRelZ) {
        List<GiantMachine> list = new ArrayList<>();
        double spacing = 110.0;
        int startIdx = Math.max(1, (int) Math.floor(minRelZ / spacing));
        int endIdx = (int) Math.ceil(maxRelZ / spacing);

        for (int i = startIdx; i <= endIdx; i++) {
            double relZ = i * spacing;
            if (relZ > state.shardLength - 40.0) continue;
            double wz = state.shardStartZ + relZ;
            double roadX = getRoadCenterX(state.seed, state.shardStartX, relZ);
            double surfY = getRoadBaseY(state.seed, state.biome, state.shardStartY, relZ);
            float side = (i % 2 == 0) ? 1.0f : -1.0f;

            if (state.biome == HasteBiome.VOLCANIC) {
                list.add(new GiantMachine(i * 10, GiantMachine.Type.STARWHEEL_TURBINE, roadX, surfY + 21.0, wz, 1.15, side));
                list.add(new GiantMachine(i * 10 + 1, GiantMachine.Type.LAVA_PILLAR, roadX + side * 38.0, surfY - 24.0, wz - 14.0, 1.25, side));
                list.add(new GiantMachine(i * 10 + 2, GiantMachine.Type.LAVA_PILLAR, roadX + side * 62.0, surfY - 28.0, wz + 24.0, 1.45, side));
                list.add(new GiantMachine(i * 10 + 3, GiantMachine.Type.CRYSTAL_SPIRE, roadX - side * 26.0, surfY - 1.0, wz + 16.0, 1.1, -side));
            } else if (state.biome == HasteBiome.DESERT) {
                if (i % 2 == 0) {
                    list.add(new GiantMachine(i * 10, GiantMachine.Type.DESERT_RAILGUN, roadX + side * 18.0, surfY, wz, 1.2, side));
                } else {
                    list.add(new GiantMachine(i * 10, GiantMachine.Type.ZEBRA_REACTOR, roadX + side * 30.0, surfY, wz, 1.25, side));
                }
            }
        }
        return list;
    }

    public static List<PropNode> getProps(HasteRunState state, double minRelZ, double maxRelZ) {
        List<PropNode> list = new ArrayList<>();
        double spacing = state.biome == HasteBiome.MEADOW ? 18.0 : 24.0;
        int startIdx = Math.max(0, (int) Math.floor(minRelZ / spacing));
        int endIdx = (int) Math.ceil(maxRelZ / spacing);

        for (int i = startIdx; i <= endIdx; i++) {
            double relZ = i * spacing;
            if (relZ > state.shardLength) continue;
            double wz = state.shardStartZ + relZ;
            double roadX = getRoadCenterX(state.seed, state.shardStartX, relZ);
            double roadHalf = getRoadHalfWidth(state.biome);

            for (int sideIdx = 0; sideIdx < 2; sideIdx++) {
                float side = sideIdx == 0 ? -1.0f : 1.0f;
                for (int layer = 0; layer < 2; layer++) {
                    int key = i * 67 + sideIdx * 19 + layer * 31;
                    double r = hash(state.seed, key);
                    if (r < (layer == 0 ? 0.25 : 0.42)) continue;

                    double lateral = roadHalf + (layer == 0 ? 7.5 : 32.0) + hash(state.seed, key + 3) * (layer == 0 ? 22.0 : 48.0);
                    double wx = roadX + side * lateral;
                    double wy = rawHeight(state.seed, state.biome, state.shardStartX, state.shardStartY, state.shardStartZ, wx, wz);
                    double scale = (layer == 0 ? 0.95 : 1.35) + hash(state.seed, key + 5) * 0.9;

                    if (state.biome == HasteBiome.MEADOW) {
                        double t = hash(state.seed, key + 7);
                        if (t > 0.70) {
                            list.add(new PropNode(PropNode.Type.PURPLE_TREE, wx, wy, wz, scale));
                        } else if (t < 0.14) {
                            list.add(new PropNode(PropNode.Type.BOULDER, wx, wy, wz, scale * 0.85));
                        } else {
                            list.add(new PropNode(PropNode.Type.CLAY_TREE, wx, wy, wz, scale));
                        }
                    } else if (state.biome == HasteBiome.DESERT) {
                        list.add(new PropNode(PropNode.Type.CACTUS, wx, wy, wz, scale * 1.25));
                    } else if (layer == 0 && hash(state.seed, key + 11) > 0.55) {
                        list.add(new PropNode(PropNode.Type.FIRE_ORB, roadX + side * (roadHalf + 4.8), wy + 1.8, wz, 0.95 + hash(state.seed, key + 13) * 0.65));
                    }
                }
            }
        }
        return list;
    }

    public static Vec3 findBestGrappleAnchor(HasteRunState state) {
        double relZ = state.posZ - state.shardStartZ;
        List<BoostRing> rings = getBoostRings(state, relZ + 14.0, relZ + 110.0);
        Vec3 playerPos = new Vec3(state.posX, state.posY + 1.5, state.posZ);

        Vec3 best = null;
        double bestScore = Double.MAX_VALUE;
        for (BoostRing ring : rings) {
            Vec3 top = new Vec3(ring.x, ring.y + ring.radius * 0.9 + 7.0, ring.z);
            double dist = top.distanceTo(playerPos);
            if (dist < bestScore) {
                bestScore = dist;
                best = top;
            }
        }
        if (best != null) return best;

        double targetZ = state.posZ + 48.0;
        double targetX = getRoadCenterX(state.seed, state.shardStartX, targetZ - state.shardStartZ);
        double targetY = getRoadBaseY(state.seed, state.biome, state.shardStartY, targetZ - state.shardStartZ) + 18.0;
        return new Vec3(targetX, targetY, targetZ);
    }
}
