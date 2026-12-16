package com.spatialmod.ability;

import com.spatialmod.ModEntities;
import com.spatialmod.entity.SeveredChunkEntity;
import com.spatialmod.network.FxPacket;
import com.spatialmod.network.ModNetwork;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Spatial Cutter: slashes a plane through the world. Everything on the far side of the plane inside the blade's
 * cutting cell is severed as ONE rigid piece which then topples away from the player (the direction of the cut).
 */
public final class SpatialCutter {
    private static final int MAX_BLOCKS = 1100;
    private static final double HALF_WIDTH = 5.5;
    private static final double MIN_V = -1.5;
    private static final double MAX_V = 12.0;

    private SpatialCutter() {
    }

    public static boolean cut(ServerPlayer p) {
        ServerLevel lv = p.serverLevel();
        Vec3 eye = p.getEyePosition();
        Vec3 look = p.getLookAngle();
        BlockHitResult hit = lv.clip(new ClipContext(eye, eye.add(look.scale(22)), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        Direction face = p.getDirection();
        double phi = Math.toRadians(Mth.clamp(p.getXRot() * 0.6F, -35.0F, 35.0F));
        boolean miss = hit.getType() == HitResult.Type.MISS;
        Vec3 plane = miss ? eye.add(look.scale(6)) : hit.getLocation().add(look.scale(0.02));
        int fx = face.getStepX();
        int fz = face.getStepZ();
        int ax = fz;
        int az = -fx;
        double cosP = Math.cos(phi);
        double sinP = Math.sin(phi);

        List<BlockPos> cells = new ArrayList<>();
        if (!miss) {
            double depth = 8.0;
            for (int tries = 0; tries < 6; tries++) {
                cells = collect(lv, p, plane, fx, fz, ax, az, cosP, sinP, depth);
                if (cells.size() <= MAX_BLOCKS) break;
                depth -= 1.5;
            }
            if (cells.size() > MAX_BLOCKS) cells = new ArrayList<>(cells.subList(0, MAX_BLOCKS));
            if (cells.size() < 3) {
                p.displayClientMessage(Component.translatable("message.spatialmanipulation.nothing_to_cut"), true);
                return false;
            }
        }

        SeveredChunkEntity chunk = null;
        if (!miss) {
            int minY = Integer.MAX_VALUE;
            int extreme = fx != 0 ? (fx > 0 ? Integer.MIN_VALUE : Integer.MAX_VALUE) : (fz > 0 ? Integer.MIN_VALUE : Integer.MAX_VALUE);
            for (BlockPos b : cells) {
                minY = Math.min(minY, b.getY());
                if (fx > 0) extreme = Math.max(extreme, b.getX());
                else if (fx < 0) extreme = Math.min(extreme, b.getX());
                else if (fz > 0) extreme = Math.max(extreme, b.getZ());
                else extreme = Math.min(extreme, b.getZ());
            }
            int px;
            int pz;
            if (fx != 0) {
                px = fx > 0 ? extreme + 1 : extreme;
                pz = Mth.floor(plane.z);
            } else {
                pz = fz > 0 ? extreme + 1 : extreme;
                px = Mth.floor(plane.x);
            }
            int n = cells.size();
            int[] ru = new int[n];
            int[] rv = new int[n];
            int[] ra = new int[n];
            BlockState[] st = new BlockState[n];
            for (int i = 0; i < n; i++) {
                BlockPos b = cells.get(i);
                double cx = b.getX() + 0.5 - px;
                double cz = b.getZ() + 0.5 - pz;
                ru[i] = Mth.floor(cx * fx + cz * fz);
                rv[i] = Mth.floor(b.getY() + 0.5 - minY);
                ra[i] = Mth.floor(cx * ax + cz * az);
                st[i] = lv.getBlockState(b);
            }
            chunk = new SeveredChunkEntity(ModEntities.CHUNK.get(), lv);
            chunk.setPos(px, minY, pz);
            chunk.init(face, ru, rv, ra, st);
            float blocked = chunk.firstCollisionAngle();
            if (blocked < 0.45F) {
                p.displayClientMessage(Component.translatable("message.spatialmanipulation.blocked"), true);
                return false;
            }
        }

        // the blade itself hurts whatever it passes through
        for (LivingEntity le : lv.getEntitiesOfClass(LivingEntity.class, new AABB(plane, plane).inflate(8.0), e -> e != p && e.isAlive())) {
            Vec3 m = le.position().add(0, le.getBbHeight() / 2, 0).subtract(plane);
            double du = m.x * fx + m.z * fz;
            double da = m.x * ax + m.z * az;
            double s = du * cosP - m.y * sinP;
            if (Math.abs(s) < 1.0 && Math.abs(da) < 6.5 && m.y > MIN_V - 1 && m.y < MAX_V) {
                le.hurt(lv.damageSources().playerAttack(p), 14.0F);
            }
        }

        ModNetwork.sendFx(lv, new FxPacket(Ability.CUT.ordinal(), p.getId(), plane.x, plane.y, plane.z, fx, 0, fz, (float) phi, miss ? 0 : 1),
                plane.x, plane.y, plane.z);
        lv.playSound(null, plane.x, plane.y, plane.z, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 2.0F, 0.5F);
        lv.playSound(null, plane.x, plane.y, plane.z, SoundEvents.TRIDENT_RIPTIDE_3, SoundSource.PLAYERS, 1.5F, 1.3F);
        lv.playSound(null, plane.x, plane.y, plane.z, SoundEvents.GLASS_BREAK, SoundSource.PLAYERS, 1.2F, 0.4F);

        if (chunk != null) {
            for (BlockPos b : cells) {
                BlockState s = lv.getBlockState(b);
                lv.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, s), b.getX() + 0.5, b.getY() + 0.5, b.getZ() + 0.5, 1, 0.2, 0.2, 0.2, 0.02);
                lv.setBlock(b, Blocks.AIR.defaultBlockState(), 2 | 16);
            }
            lv.addFreshEntity(chunk);
        }
        return true;
    }

    private static List<BlockPos> collect(ServerLevel lv, ServerPlayer p, Vec3 plane, int fx, int fz, int ax, int az,
                                          double cosP, double sinP, double depth) {
        List<BlockPos> out = new ArrayList<>();
        int r = 16;
        int x0 = Mth.floor(plane.x) - r;
        int x1 = Mth.floor(plane.x) + r;
        int z0 = Mth.floor(plane.z) - r;
        int z1 = Mth.floor(plane.z) + r;
        int y0 = Mth.floor(plane.y + MIN_V) - 1;
        int y1 = Mth.floor(plane.y + MAX_V) + 1;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = x0; x <= x1; x++) {
            for (int z = z0; z <= z1; z++) {
                double cx = x + 0.5 - plane.x;
                double cz = z + 0.5 - plane.z;
                double du = cx * fx + cz * fz;
                double da = cx * ax + cz * az;
                if (Math.abs(da) > HALF_WIDTH) continue;
                for (int y = y0; y <= y1; y++) {
                    double dv = y + 0.5 - plane.y;
                    if (dv < MIN_V || dv > MAX_V) continue;
                    double s = du * cosP - dv * sinP;
                    if (s <= 0 || s > depth) continue;
                    pos.set(x, y, z);
                    BlockState st = lv.getBlockState(pos);
                    if (st.isAir() || !st.getFluidState().isEmpty() || st.hasBlockEntity()) continue;
                    if (st.getDestroySpeed(lv, pos) < 0) continue;
                    if (!lv.mayInteract(p, pos)) continue;
                    out.add(pos.immutable());
                }
            }
        }
        return out;
    }
}
