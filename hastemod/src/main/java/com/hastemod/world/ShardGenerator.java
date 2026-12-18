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
        double p1 = (hash(seed, 1) * Math.PI * 2.0);
        double p2 = (hash(seed, 2) * Math.PI * 2.0);
        return startX
                + Math.sin(relZ * 0.0082 + p1) * 18.0
                + Math.sin(relZ * 0.0195 + p2) * 8.5;
    }

    public static double getRoadBaseY(long seed, HasteBiome biome, double startY, double relZ) {
        double p3 = (hash(seed, 3) * Math.PI * 2.0);
        double p4 = (hash(seed, 4) * Math.PI * 2.0);
        double p5 = (hash(seed, 5) * Math.PI * 2.0);

        if (biome == HasteBiome.VOLCANIC) {
            // Sweeping roller-coaster highway crests and steep speed drops
            return startY
                    + Math.sin(relZ * 0.0115 + p3) * 16.0
                    + Math.sin(relZ * 0.029 + p4) * 8.0
                    + Math.cos(relZ * 0.0052 + p5) * 11.0;
        } else if (biome == HasteBiome.DESERT) {
            // Broad sweeping canyon dunes & giant banked drops
            return startY
                    + Math.sin(relZ * 0.010 + p3) * 14.0
                    + Math.sin(relZ * 0.024 + p4) * 7.5
                    + Math.cos(relZ * 0.045 + p5) * 2.4;
        } else {
            // Lush smooth Sky Meadow rolling clay hills
            return startY
                    + Math.sin(relZ * 0.013 + p3) * 13.5
                    + Math.cos(relZ * 0.026 + p4) * 6.5
                    + Math.sin(relZ * 0.052 + p5) * 2.2;
        }
    }

    public static double getRoadHalfWidth(HasteBiome biome) {
        return biome == HasteBiome.MEADOW ? 9.5 : 8.2;
    }

    public static double rawHeight(long seed, HasteBiome biome, double startX, double startY, double startZ, double wx, double wz) {
        double relZ = wz - startZ;
        double roadX = getRoadCenterX(seed, startX, relZ);
        double dx = wx - roadX;
        double absDx = Math.abs(dx);
        double roadHalf = getRoadHalfWidth(biome);
        double baseH = getRoadBaseY(seed, biome, startY, relZ);

        // Banking curve tilt proportional to road curvature derivative
        double dRoadX = getRoadCenterX(seed, startX, relZ + 2.0) - roadX;
        double bank = Math.max(-0.22, Math.min(0.22, dRoadX * 0.24));

        if (absDx <= roadHalf) {
            // Smooth highway or curved meadow crown
            double t = absDx / roadHalf;
            if (biome.hasHighway) {
                return baseH + dx * bank + t * t * 0.15;
            } else {
                return baseH + dx * bank * 0.55 - t * t * 0.35;
            }
        }

        double side = absDx - roadHalf;
        double hillWave = Math.sin(wz * 0.032 + wx * 0.041 + (seed & 255)) * 4.2
                + Math.cos(wz * 0.07 + wx * 0.025) * 1.9;

        if (biome == HasteBiome.VOLCANIC) {
            // Dramatic drop-off flanks with sculpted clay ridges
            double ridge = Math.sin(side * 0.12) * 3.8 - Math.max(0.0, side - 8.0) * 0.42;
            return baseH + dx * bank + ridge + hillWave * 0.65 - 1.2;
        } else if (biome == HasteBiome.DESERT) {
            // Sweeping clay sand dunes rising on the sides
            double dune = Math.pow(Math.min(1.0, side / 36.0), 1.25) * 11.5 + Math.sin(side * 0.09 + wz * 0.02) * 3.2;
            return baseH + dx * bank * 0.4 + dune + hillWave * 0.7;
        } else {
            // Rounded Sky Meadow island curving gently down at the edges
            double islandSlope = side < 26.0
                    ? Math.sin(side * 0.085) * 4.5 + hillWave * 0.85
                    : 4.5 - Math.pow((side - 26.0) * 0.26, 1.55) + hillWave * 0.5;
            return baseH + dx * bank * 0.35 + islandSlope;
        }
    }

    public static SurfaceSample sampleSurface(HasteRunState state, double wx, double wz) {
        return sampleSurface(state.seed, state.biome, state.shardStartX, state.shardStartY, state.shardStartZ, wx, wz);
    }

    public static SurfaceSample sampleSurface(long seed, HasteBiome biome, double startX, double startY, double startZ, double wx, double wz) {
        double h = rawHeight(seed, biome, startX, startY, startZ, wx, wz);
        double eps = 0.6;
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
        double spacing = state.biome == HasteBiome.VOLCANIC ? 68.0 : (state.biome == HasteBiome.DESERT ? 74.0 : 88.0);
        int startIdx = Math.max(1, (int) Math.floor(minRelZ / spacing));
        int endIdx = (int) Math.ceil(maxRelZ / spacing);

        for (int i = startIdx; i <= endIdx; i++) {
            double relZ = i * spacing;
            if (relZ > state.shardLength - 30.0) continue;
            double wz = state.shardStartZ + relZ;
            double laneBias = (hash(state.seed, i * 17 + 9) - 0.5) * (state.biome.hasHighway ? 7.5 : 8.5);
            double wx = getRoadCenterX(state.seed, state.shardStartX, relZ) + laneBias;
            double surfY = rawHeight(state.seed, state.biome, state.shardStartX, state.shardStartY, state.shardStartZ, wx, wz);
            boolean isLoop = (state.biome == HasteBiome.DESERT && i % 2 == 0);
            double radius = isLoop ? 11.5 : 4.8;
            double lift = isLoop ? 8.2 : (hash(state.seed, i * 31) > 0.72 ? 5.8 : 2.9);
            list.add(new BoostRing(i, wx, surfY + lift, wz, radius, isLoop));
        }
        return list;
    }

    public static List<SparkNode> getSparks(HasteRunState state, double minRelZ, double maxRelZ) {
        List<SparkNode> list = new ArrayList<>();
        double spacing = 14.0;
        int startIdx = Math.max(2, (int) Math.floor(minRelZ / spacing));
        int endIdx = (int) Math.ceil(maxRelZ / spacing);

        for (int i = startIdx; i <= endIdx; i++) {
            if (state.collectedSparks.contains(i)) continue;
            double relZ = i * spacing;
            if (relZ > state.shardLength - 18.0) continue;
            int group = i / 5;
            if (hash(state.seed, group * 23 + 7) < 0.25) continue; // scenic breather gaps
            double wz = state.shardStartZ + relZ;
            double arcOffset = Math.sin(group * 1.9 + (state.seed & 15)) * 4.5;
            double wx = getRoadCenterX(state.seed, state.shardStartX, relZ) + arcOffset;
            double surfY = rawHeight(state.seed, state.biome, state.shardStartX, state.shardStartY, state.shardStartZ, wx, wz);
            double arcHeight = 1.4 + Math.abs(Math.sin(i * 0.55)) * 1.6;
            list.add(new SparkNode(i, wx, surfY + arcHeight, wz));
        }
        return list;
    }

    public static List<GiantMachine> getGiantMachines(HasteRunState state, double minRelZ, double maxRelZ) {
        List<GiantMachine> list = new ArrayList<>();
        double spacing = 115.0;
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
                // Iconic giant spinning starwheel straddling the highway + towering molten lava pillars
                list.add(new GiantMachine(i * 10, GiantMachine.Type.STARWHEEL_TURBINE, roadX, surfY + 18.0, wz, 1.0, side));
                list.add(new GiantMachine(i * 10 + 1, GiantMachine.Type.LAVA_PILLAR, roadX + side * 34.0, surfY - 26.0, wz - 18.0, 1.15, side));
                list.add(new GiantMachine(i * 10 + 2, GiantMachine.Type.LAVA_PILLAR, roadX + side * 52.0, surfY - 30.0, wz + 22.0, 1.35, side));
                list.add(new GiantMachine(i * 10 + 3, GiantMachine.Type.CRYSTAL_SPIRE, roadX - side * 22.0, surfY - 2.0, wz + 14.0, 1.0, -side));
            } else if (state.biome == HasteBiome.DESERT) {
                if (i % 2 == 0) {
                    list.add(new GiantMachine(i * 10, GiantMachine.Type.DESERT_RAILGUN, roadX + side * 14.0, surfY + 1.0, wz, 1.05, side));
                } else {
                    list.add(new GiantMachine(i * 10, GiantMachine.Type.ZEBRA_REACTOR, roadX + side * 24.0, surfY + 2.0, wz, 1.1, side));
                }
            }
        }
        return list;
    }

    public static List<PropNode> getProps(HasteRunState state, double minRelZ, double maxRelZ) {
        List<PropNode> list = new ArrayList<>();
        double spacing = state.biome == HasteBiome.MEADOW ? 16.0 : 22.0;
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
                int key = i * 41 + sideIdx * 13;
                double r = hash(state.seed, key);
                if (r < 0.22) continue;

                double lateral = roadHalf + 5.5 + hash(state.seed, key + 3) * 28.0;
                double wx = roadX + side * lateral;
                double wy = rawHeight(state.seed, state.biome, state.shardStartX, state.shardStartY, state.shardStartZ, wx, wz);
                double scale = 0.85 + hash(state.seed, key + 5) * 1.1;

                if (state.biome == HasteBiome.MEADOW) {
                    if (hash(state.seed, key + 7) > 0.72) {
                        list.add(new PropNode(PropNode.Type.PURPLE_TREE, wx, wy, wz, scale * 1.15));
                    } else if (hash(state.seed, key + 7) < 0.14) {
                        list.add(new PropNode(PropNode.Type.BOULDER, wx, wy, wz, scale * 0.95));
                    } else {
                        list.add(new PropNode(PropNode.Type.CLAY_TREE, wx, wy, wz, scale * 1.1));
                    }
                } else if (state.biome == HasteBiome.DESERT) {
                    list.add(new PropNode(PropNode.Type.CACTUS, wx, wy, wz, scale * 1.35));
                } else {
                    if (lateral < roadHalf + 11.5 && hash(state.seed, key + 11) > 0.45) {
                        list.add(new PropNode(PropNode.Type.FIRE_ORB, roadX + side * (roadHalf + 4.2), wy + 1.8, wz, 1.0 + hash(state.seed, key + 13) * 0.8));
                    }
                }
            }
        }
        return list;
    }

    public static Vec3 findBestGrappleAnchor(HasteRunState state) {
        double relZ = state.posZ - state.shardStartZ;
        List<BoostRing> rings = getBoostRings(state, relZ + 12.0, relZ + 95.0);
        Vec3 playerPos = new Vec3(state.posX, state.posY + 1.5, state.posZ);

        Vec3 best = null;
        double bestScore = Double.MAX_VALUE;
        for (BoostRing ring : rings) {
            Vec3 top = new Vec3(ring.x, ring.y + ring.radius * 0.9 + 6.0, ring.z);
            double dist = top.distanceTo(playerPos);
            if (dist < bestScore) {
                bestScore = dist;
                best = top;
            }
        }
        if (best != null) return best;

        // Always allow emergency overhead energy anchor forward along the track!
        double targetZ = state.posZ + 52.0;
        double targetX = getRoadCenterX(state.seed, state.shardStartX, targetZ - state.shardStartZ);
        double targetY = getRoadBaseY(state.seed, state.biome, state.shardStartY, targetZ - state.shardStartZ) + 18.0;
        return new Vec3(targetX, targetY, targetZ);
    }
}
