package dev.clay.crown.clay;

import dev.clay.crown.Ability;
import dev.clay.crown.ClayCrown;
import dev.clay.crown.net.Net;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.*;

/**
 * Server side of sculpting. The world is read as a field of densities on the block corners, the
 * abilities reshape that field, and every touched block is rewritten as clay, solid or air.
 */
public final class Sculpt {
    public static final double REACH = 32;
    private static final float[] RADII = {2.0f, 3.0f, 4.5f};
    private static final int FLAGS = 2 | 16;   // send to clients, no neighbour updates
    private static final Map<UUID, Session> SESSIONS = new HashMap<>();
    private static final Map<UUID, Deque<Map<Long, Snap>>> UNDO = new HashMap<>();

    private record Snap(BlockState state, CompoundTag tag) {}

    private enum Kind { CLAY, SOLID, EMPTY, LOCKED_SOLID, LOCKED_OPEN }

    public static boolean wearing(LivingEntity who) {
        return who.getItemBySlot(EquipmentSlot.HEAD).is(ClayCrown.CROWN.get());
    }

    public static void start(Player player, int abilityIndex, int size) {
        stop(player);
        if (!wearing(player) || player.isSpectator() || !player.mayBuild()) return;
        Ability ability = Ability.of(abilityIndex);
        if (ability == Ability.UNDO) {
            undo(player);
            return;
        }
        ServerLevel level = (ServerLevel) player.level();
        Vec3 eye = player.getEyePosition(), look = player.getLookAngle(), end = eye.add(look.scale(REACH));
        BlockHitResult block = level.clip(new ClipContext(eye, end, ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
        Vec3 limit = block.getType() == HitResult.Type.MISS ? end : block.getLocation();
        EntityHitResult mob = ProjectileUtil.getEntityHitResult(level, player, eye, limit,
                new AABB(eye, limit).inflate(1), e -> e instanceof LivingEntity && !(e instanceof Player) && e.isAlive());
        Session s = new Session(player, level, ability, RADII[Math.floorMod(size, RADII.length)]);
        if (mob != null) {
            s.mob = (LivingEntity) mob.getEntity();
            s.dist = eye.distanceTo(s.mob.getBoundingBox().getCenter());
            s.lastTarget = s.mob.getBoundingBox().getCenter();
        } else if (block.getType() != HitResult.Type.MISS) {
            s.grab = block.getLocation();
            s.dist = eye.distanceTo(s.grab);
            s.material = s.materialNear(block.getBlockPos());
            s.normal = s.normalAt(s.grab, block.getDirection());
        } else return;
        SESSIONS.put(player.getUUID(), s);
        level.playSound(null, player.blockPosition(), SoundEvents.MUD_BREAK, SoundSource.PLAYERS, 1, 0.6f);
        s.update();
    }

    public static void stop(Player player) {
        Session s = SESSIONS.remove(player.getUUID());
        if (s != null) s.finish();
    }

    public static boolean active(Player player) {
        return SESSIONS.containsKey(player.getUUID());
    }

    public static void tick() {
        for (Iterator<Session> it = SESSIONS.values().iterator(); it.hasNext(); ) {
            Session s = it.next();
            Player p = s.player;
            if (p.isRemoved() || !p.isAlive() || p.level() != s.level || !wearing(p)) {
                it.remove();
                s.finish();
                continue;
            }
            if (++s.ticks % 2 == 0) s.update();
        }
    }

    public static void logout(ServerPlayer p) {
        stop(p);
        UNDO.remove(p.getUUID());
    }

    public static void shutdown() {
        SESSIONS.values().forEach(Session::finish);
        SESSIONS.clear();
        UNDO.clear();
    }

    public static void undo(Player player) {
        stop(player);
        Deque<Map<Long, Snap>> stack = UNDO.get(player.getUUID());
        if (stack == null || stack.isEmpty() || !(player.level() instanceof ServerLevel level)) return;
        Map<Long, Snap> stroke = stack.pop();
        stroke.forEach((pos, snap) -> restore(level, BlockPos.of(pos), snap));
        unbury(level, bounds(stroke.keySet()), null);
        level.playSound(null, player.blockPosition(), SoundEvents.MUD_PLACE, SoundSource.PLAYERS, 1, 1.4f);
    }

    private static void restore(ServerLevel level, BlockPos pos, Snap snap) {
        level.setBlock(pos, snap.state(), FLAGS);
        if (snap.tag() != null) {
            BlockEntity be = level.getBlockEntity(pos);
            if (be != null) {
                be.load(snap.tag());
                be.setChanged();
                level.sendBlockUpdated(pos, snap.state(), snap.state(), 2);
            }
        }
    }

    private static AABB bounds(Collection<Long> cells) {
        AABB box = null;
        for (long l : cells) {
            AABB one = new AABB(BlockPos.of(l));
            box = box == null ? one : box.minmax(one);
        }
        return box == null ? new AABB(BlockPos.ZERO) : box;
    }

    /** Lift anything the clay has swallowed, so mobs and players ride on top of it. */
    private static void unbury(ServerLevel level, AABB area, LivingEntity skip) {
        for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, area.inflate(1))) {
            if (e == skip || e.isSpectator() || level.noCollision(e, e.getBoundingBox().deflate(0.01))) continue;
            for (int i = 1; i <= 40; i++) {
                AABB up = e.getBoundingBox().move(0, i * 0.25, 0).deflate(0.01);
                if (level.noCollision(e, up)) {
                    double y = e.getY() + i * 0.25;
                    if (e instanceof ServerPlayer p) p.teleportTo(p.getX(), y, p.getZ());
                    else e.setPos(e.getX(), y, e.getZ());
                    e.fallDistance = 0;
                    Net.mob(e, 1.35f, 1, new Vec3(0, 1, 0), false);
                    break;
                }
            }
        }
    }

    private static final class Session {
        final Player player;
        final ServerLevel level;
        final Ability ability;
        final float radius;
        int ticks;
        double dist;
        Vec3 grab, normal;
        BlockState material = Blocks.DIRT.defaultBlockState();
        final Map<Long, Snap> originals = new HashMap<>();
        final Map<Long, Integer> origCorners = new HashMap<>();
        final Map<Long, Integer> work = new HashMap<>();
        LivingEntity mob;
        Vec3 lastTarget, velocity = Vec3.ZERO;
        float stretch = 1, scale = 1;
        Vec3 axis = new Vec3(0, 1, 0);

        Session(Player player, ServerLevel level, Ability ability, float radius) {
            this.player = player;
            this.level = level;
            this.ability = ability;
            this.radius = radius;
        }

        // ---- reading the world as it was when the stroke started ----

        BlockState original(BlockPos pos) {
            Snap s = originals.get(pos.asLong());
            return s != null ? s.state() : level.getBlockState(pos);
        }

        CompoundTag originalTag(BlockPos pos) {
            Snap s = originals.get(pos.asLong());
            if (s != null) return s.tag();
            BlockEntity be = level.getBlockEntity(pos);
            return be == null ? null : be.saveWithoutMetadata();
        }

        Kind kind(BlockPos pos, BlockState state) {
            if (state.is(ClayCrown.CLAY.get())) return Kind.CLAY;
            if (state.isAir()) return Kind.EMPTY;
            boolean full = state.isCollisionShapeFullBlock(level, pos);
            if (state.hasBlockEntity() || state.getDestroySpeed(level, pos) < 0) return full ? Kind.LOCKED_SOLID : Kind.LOCKED_OPEN;
            if (full) return Kind.SOLID;
            return state.canBeReplaced() ? Kind.EMPTY : Kind.LOCKED_OPEN;
        }

        int origCorner(BlockPos c) {
            Integer known = origCorners.get(c.asLong());
            if (known != null) return known;
            int solid = 0, clay = -1;
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int i = 0; i < 8 && clay < 0; i++) {
                m.set(c.getX() - (i & 1), c.getY() - (i >> 1 & 1), c.getZ() - (i >> 2 & 1));
                BlockState st = original(m);
                Kind k = kind(m, st);
                if (k == Kind.CLAY) {
                    CompoundTag tag = originalTag(m);
                    if (tag != null) clay = ClayBlockEntity.corner(tag.getLong("corners"), i);
                } else if (k == Kind.SOLID || k == Kind.LOCKED_SOLID) solid++;
            }
            // half solid sits just inside the surface, so flat ground gets a thin clay skin
            int v = clay >= 0 ? clay : solid <= 4 ? solid * 35 : 140 + (solid - 4) * 115 / 4;
            origCorners.put(c.asLong(), v);
            return v;
        }

        int value(BlockPos c) {
            Integer w = work.get(c.asLong());
            return w != null ? w : origCorner(c);
        }

        BlockState materialNear(BlockPos pos) {
            BlockPos.MutableBlockPos m = new BlockPos.MutableBlockPos();
            for (int i = 0; i < 4; i++) {
                m.set(pos.getX(), pos.getY() - i, pos.getZ());
                BlockState st = original(m);
                Kind k = kind(m, st);
                if (k == Kind.SOLID) return st;
                if (k == Kind.CLAY) {
                    CompoundTag tag = originalTag(m);
                    if (tag != null) return net.minecraft.nbt.NbtUtils.readBlockState(
                            net.minecraft.core.registries.BuiltInRegistries.BLOCK.asLookup(), tag.getCompound("material"));
                }
            }
            return material;
        }

        /** Outward direction of the surface. */
        Vec3 normalAt(Vec3 p, Direction fallback) {
            BlockPos c = BlockPos.containing(p.x + .5, p.y + .5, p.z + .5);
            Vec3 g = gradient(c);
            return g.lengthSqr() < 1 ? Vec3.atLowerCornerOf(fallback.getNormal()) : g.normalize();
        }

        Vec3 gradient(BlockPos c) {
            return new Vec3(value(c.west()) - value(c.east()), value(c.below()) - value(c.above()), value(c.north()) - value(c.south()));
        }

        // ---- shaping ----

        void update() {
            Vec3 eye = player.getEyePosition(), look = player.getLookAngle();
            if (mob != null) {
                updateMob(eye.add(look.scale(dist)));
                return;
            }
            Vec3 focus;
            if (ability == Ability.STRETCH) {
                Vec3 d = eye.add(look.scale(dist)).subtract(grab);
                if (d.length() > 24) d = d.normalize().scale(24);
                focus = grab.add(d);
                stretch(focus);
            } else {
                BlockHitResult hit = level.clip(new ClipContext(eye, eye.add(look.scale(REACH)),
                        ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, player));
                if (hit.getType() == HitResult.Type.MISS) return;
                focus = hit.getLocation();
                brush(focus);
            }
            write(focus, true);
            if (ticks % 4 == 0)
                level.sendParticles(ParticleTypes.END_ROD, focus.x, focus.y, focus.z, 3, 0.3, 0.3, 0.3, 0.02);
            if (ticks % 10 == 0)
                level.playSound(null, BlockPos.containing(focus), SoundEvents.MUD_STEP, SoundSource.PLAYERS, 1, 0.5f + level.random.nextFloat() * 0.3f);
        }

        /** Pull (or push) a soft neck of clay from the grabbed point to where you look. */
        void stretch(Vec3 to) {
            work.clear();
            Vec3 d = to.subtract(grab);
            if (d.lengthSqr() < 0.25) return;
            boolean pull = d.normalize().dot(normal) > -0.35;
            AABB box = new AABB(grab, to).inflate(radius + 1.5);
            for (BlockPos c : BlockPos.betweenClosed(BlockPos.containing(box.minX, box.minY, box.minZ), BlockPos.containing(box.maxX, box.maxY, box.maxZ))) {
                if (level.isOutsideBuildHeight(c)) continue;
                Vec3 rel = Vec3.atLowerCornerOf(c).subtract(grab);
                double t = Math.max(0, Math.min(1, rel.dot(d) / d.lengthSqr()));
                double off = rel.subtract(d.scale(t)).length();
                // wide at the root, thinner in the middle, a rounded blob at the tip
                double r = radius * (0.85 - 0.4 * Math.sin(Math.PI * Math.min(1, t * 1.15)));
                if (t > 0.8) r += radius * 0.3 * (t - 0.8) / 0.2;
                r = Math.max(1.0, r);
                r *= 1 + 0.07 * Math.sin(c.getX() * 1.7) * Math.sin(c.getY() * 1.3 + 1) * Math.sin(c.getZ() * 1.9 + 2);
                int v = clamp(127.5 + (r - off) * 110);
                int old = origCorner(c);
                if (pull && v > old) work.put(c.asLong(), v);
                else if (!pull && 255 - v < old) work.put(c.asLong(), 255 - v);
            }
        }

        /** Brushes build on their own result for as long as the button is held. */
        void brush(Vec3 at) {
            Map<Long, Integer> next = new HashMap<>();
            BlockPos centre = BlockPos.containing(at);
            int r = (int) Math.ceil(radius);
            for (BlockPos c : BlockPos.betweenClosed(centre.offset(-r, -r, -r), centre.offset(r + 1, r + 1, r + 1))) {
                if (level.isOutsideBuildHeight(c)) continue;
                double f = 1 - Vec3.atLowerCornerOf(c).distanceTo(at) / (radius + 0.5);
                if (f <= 0) continue;
                f = f * f * (3 - 2 * f);
                int old = value(c);
                double v = old;
                switch (ability) {
                    case BUILD -> v = old + 34 * f;
                    case CARVE -> v = old - 40 * f;
                    case SMOOTH -> {
                        int sum = value(c.above()) + value(c.below()) + value(c.north()) + value(c.south()) + value(c.east()) + value(c.west());
                        v = old + (sum / 6.0 - old) * 0.7 * f;
                    }
                    case FLATTEN -> {
                        double plane = clamp(127.5 - Vec3.atLowerCornerOf(c).subtract(grab).dot(normal) * 110);
                        v = old + (plane - old) * 0.45 * f;
                    }
                    default -> { }
                }
                if (clamp(v) != old) next.put(c.immutable().asLong(), clamp(v));
            }
            work.putAll(next);
        }

        // ---- writing blocks ----

        /** @param skin also show untouched surface around the focus as clay while the stroke lasts */
        void write(Vec3 focus, boolean skin) {
            Set<Long> cells = new HashSet<>(originals.keySet());
            for (long l : work.keySet()) {
                BlockPos c = BlockPos.of(l);
                for (int i = 0; i < 8; i++) cells.add(BlockPos.asLong(c.getX() - (i & 1), c.getY() - (i >> 1 & 1), c.getZ() - (i >> 2 & 1)));
            }
            Set<Long> preview = new HashSet<>();
            if (skin) {
                BlockPos centre = BlockPos.containing(focus);
                int r = (int) Math.ceil(radius) + 1;
                for (BlockPos p : BlockPos.betweenClosed(centre.offset(-r, -r, -r), centre.offset(r, r, r)))
                    if (p.distSqr(centre) <= r * r + 1) preview.add(p.asLong());
                cells.addAll(preview);
            }
            boolean changed = false;
            for (long l : cells) changed |= writeCell(BlockPos.of(l), preview.contains(l));
            if (changed) unbury(level, bounds(cells), mob);
        }

        boolean writeCell(BlockPos pos, boolean preview) {
            if (level.isOutsideBuildHeight(pos) || !level.isLoaded(pos)) return false;
            BlockState orig = original(pos);
            Kind kind = kind(pos, orig);
            if (kind == Kind.LOCKED_OPEN || kind == Kind.LOCKED_SOLID) return false;
            long corners = 0;
            int inside = 0;
            boolean modified = false;
            for (int i = 0; i < 8; i++) {
                BlockPos c = pos.offset(i & 1, i >> 1 & 1, i >> 2 & 1);
                int v = value(c);
                if (v != origCorner(c)) modified = true;
                if (v >= 128) inside++;
                corners |= (long) v << (i * 8);
            }
            boolean clayWanted = inside > 0 && inside < 8;
            if (!modified && !(preview && clayWanted && kind != Kind.CLAY)) {
                // untouched: put back exactly what was there
                Snap snap = originals.get(pos.asLong());
                if (snap == null || level.getBlockState(pos) == snap.state() && kind != Kind.CLAY) return false;
                restore(level, pos, snap);
                return true;
            }
            BlockState mat = kind == Kind.SOLID ? orig : materialNear(pos);
            BlockState want;
            if (inside == 0) want = kind == Kind.EMPTY ? orig : Blocks.AIR.defaultBlockState();
            else if (inside == 8) want = kind == Kind.SOLID ? orig : mat;
            else want = ClayCrown.CLAY.get().defaultBlockState();
            BlockState now = level.getBlockState(pos);
            if (want.is(ClayCrown.CLAY.get())) {
                byte[] normals = normals(pos);
                if (level.getBlockEntity(pos) instanceof ClayBlockEntity be && be.same(corners, normals, mat)) return false;
                remember(pos, orig);
                if (!now.is(want.getBlock())) level.setBlock(pos, want, FLAGS);
                if (level.getBlockEntity(pos) instanceof ClayBlockEntity be) be.set(corners, normals, mat);
                level.sendBlockUpdated(pos, want, want, 2);
                return true;
            }
            if (now == want) return false;
            remember(pos, orig);
            level.setBlock(pos, want, FLAGS);
            return true;
        }

        void remember(BlockPos pos, BlockState orig) {
            originals.computeIfAbsent(pos.asLong(), k -> new Snap(orig, originalTag(pos)));
        }

        byte[] normals(BlockPos pos) {
            byte[] out = new byte[24];
            for (int i = 0; i < 8; i++) {
                Vec3 g = gradient(pos.offset(i & 1, i >> 1 & 1, i >> 2 & 1));
                if (g.lengthSqr() > 0) g = g.normalize();
                out[i * 3] = (byte) (g.x * 127);
                out[i * 3 + 1] = (byte) (g.y * 127);
                out[i * 3 + 2] = (byte) (g.z * 127);
            }
            return out;
        }

        // ---- mobs are clay too ----

        void updateMob(Vec3 target) {
            if (!mob.isAlive()) return;
            Vec3 centre = mob.getBoundingBox().getCenter();
            mob.setNoGravity(false);
            mob.fallDistance = 0;
            if (ability == Ability.STRETCH) {
                Vec3 move = target.subtract(centre);
                velocity = velocity.scale(0.4).add(target.subtract(lastTarget).scale(0.3));
                mob.setDeltaMovement(move.scale(0.35));
                mob.hurtMarked = true;
                if (move.lengthSqr() > 0.04) axis = move.normalize();
                stretch = (float) Math.min(3, 1.25 + move.length() * 0.5 + velocity.length());
            } else {
                mob.setDeltaMovement(Vec3.ZERO);
                mob.hurtMarked = true;
                axis = new Vec3(0, 1, 0);
                switch (ability) {
                    case BUILD -> scale = Math.min(2.5f, scale + 0.04f);
                    case CARVE -> scale = Math.max(0.35f, scale - 0.03f);
                    case FLATTEN -> stretch = Math.max(0.2f, stretch - 0.06f);
                    default -> {
                        scale += (1 - scale) * 0.15f;
                        stretch += (1 - stretch) * 0.15f;
                    }
                }
            }
            lastTarget = target;
            Net.mob(mob, stretch, scale, axis, true);
            level.sendParticles(ParticleTypes.END_ROD, centre.x, centre.y, centre.z, 1, 0.3, 0.3, 0.3, 0.01);
        }

        // ---- letting go ----

        void finish() {
            if (mob != null) {
                if (ability == Ability.STRETCH) {
                    mob.setDeltaMovement(velocity.scale(1.5));
                    mob.hurtMarked = true;
                }
                Net.mob(mob, stretch, scale, axis, false);
                return;
            }
            write(Vec3.ZERO, false);   // the preview skin goes back to normal blocks
            Map<Long, Snap> stroke = new HashMap<>();
            originals.forEach((l, snap) -> {
                BlockPos pos = BlockPos.of(l);
                if (level.getBlockState(pos) != snap.state() || level.getBlockEntity(pos) instanceof ClayBlockEntity) stroke.put(l, snap);
            });
            if (stroke.isEmpty()) return;
            Deque<Map<Long, Snap>> stack = UNDO.computeIfAbsent(player.getUUID(), k -> new ArrayDeque<>());
            stack.push(stroke);
            while (stack.size() > 10) stack.removeLast();
        }

        private static int clamp(double v) {
            return (int) Math.max(0, Math.min(255, Math.round(v)));
        }
    }
}
