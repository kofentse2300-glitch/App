package com.abyssalvoyage.entity;

import com.abyssalvoyage.client.ClientWeatherState;
import com.abyssalvoyage.core.OceanSea;
import com.abyssalvoyage.core.OceanWeatherEngine;
import com.abyssalvoyage.core.ShipBlueprint;
import com.abyssalvoyage.item.ShipItem;
import com.abyssalvoyage.network.ModNetwork;
import com.abyssalvoyage.network.ShipCellPacket;
import com.abyssalvoyage.network.ShipStatePacket;
import com.abyssalvoyage.registry.ModSounds;
import com.abyssalvoyage.ship.phys.Mat3;
import com.abyssalvoyage.ship.phys.ShipBody;
import com.abyssalvoyage.ship.phys.ShipGrid;
import com.abyssalvoyage.worldgen.OceanWorldEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraftforge.entity.IEntityAdditionalSpawnData;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.PacketDistributor;

import java.util.List;

/**
 * A ship made of arbitrary blocks simulated as a rigid body: per-cell buoyancy, flooding, waves,
 * thrust and rudder. The deck is walkable (collision shapes are injected into entity movement)
 * and entities standing on it are carried with the hull.
 */
public class CustomShipEntity extends Entity implements IEntityAdditionalSpawnData {
    private static final EntityDataAccessor<Float> DATA_HULL = SynchedEntityData.defineId(CustomShipEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<String> DATA_NAME = SynchedEntityData.defineId(CustomShipEntity.class, EntityDataSerializers.STRING);

    private ShipBlueprint blueprint;
    private ShipBody body;
    private final OceanSea sea = new OceanSea(null, 0);
    private final double[] qPrev = {0, 0, 0, 1};
    private final double[] qCur = {0, 0, 0, 1};
    private final double[] prevRot = new double[9];
    private double prevPx, prevPy, prevPz;

    private float throttle, steer;
    private float netThrottle, netSteer;
    private int netFresh;
    public float wheelAngle, wheelAnglePrev;
    private float steerSync;
    private int substepDivider;
    private final BlockPos.MutableBlockPos probe = new BlockPos.MutableBlockPos();

    public CustomShipEntity(EntityType<? extends CustomShipEntity> type, Level level) {
        super(type, level);
        this.noCulling = true;
        this.blocksBuilding = false;
    }

    // ------------------------------------------------------------------ setup

    @Override
    protected void defineSynchedData() {
        this.entityData.define(DATA_HULL, 1.0f);
        this.entityData.define(DATA_NAME, "Ship");
    }

    private void bind(ShipBlueprint bp) {
        this.blueprint = bp;
        this.body = new ShipBody(bp.grid());
        this.entityData.set(DATA_NAME, bp.getName());
        this.entityData.set(DATA_HULL, 1.0f);
    }

    /** Places the ship floating at its static waterline with its bow pointing where the player looks. */
    public void initFromBlueprint(ShipBlueprint bp, double x, double surfaceY, double z, float playerYawDeg) {
        bind(bp);
        double yr = Math.toRadians(playerYawDeg);
        double dx = -Math.sin(yr), dz = Math.cos(yr);
        int ax = bp.forwardAxis();
        double fx = ax == 0 ? 1 : ax == 1 ? -1 : 0;
        double fz = ax == 2 ? 1 : ax == 3 ? -1 : 0;
        double theta = Math.atan2(fz, fx) - Math.atan2(dz, dx);
        body.placeAtEquilibrium(x, surfaceY, z, theta);
        syncEntityFromBody();
        snapshotPrevious();
        qPrev[0] = qCur[0] = body.qx; qPrev[1] = qCur[1] = body.qy; qPrev[2] = qCur[2] = body.qz; qPrev[3] = qCur[3] = body.qw;
    }

    public ShipBlueprint getBlueprint() { return blueprint == null ? (blueprint = ShipBlueprint.createStarterRaft()) : blueprint; }
    public ShipBody getBody() { return body; }
    public String getShipName() { return this.entityData.get(DATA_NAME); }
    public float getHullFraction() { return this.entityData.get(DATA_HULL); }
    public float getHullHp() { return getHullFraction() * 100f; }
    public float getMaxHullHp() { return 100f; }
    public boolean isCapsized() { return body != null && body.tiltDeg() > 100.0; }

    public double[] renderQuat(float partial) {
        double[] q = new double[4];
        double dot = qPrev[0] * qCur[0] + qPrev[1] * qCur[1] + qPrev[2] * qCur[2] + qPrev[3] * qCur[3];
        double sign = dot < 0 ? -1 : 1;
        double n = 0;
        for (int i = 0; i < 4; i++) {
            q[i] = qPrev[i] * (1 - partial) + qCur[i] * sign * partial;
            n += q[i] * q[i];
        }
        n = Math.sqrt(n);
        if (n < 1e-9) return new double[]{0, 0, 0, 1};
        for (int i = 0; i < 4; i++) q[i] /= n;
        return q;
    }

    // ------------------------------------------------------------------ input

    private float netDive;
    /** Depth the submarine is holding, or null while it floats normally. */
    private Double depth;

    public boolean isSubmarine() {
        for (BlockState st : getBlueprint().cells()) {
            if (st != null && st.is(com.abyssalvoyage.registry.ModBlocks.BUOYANCY_CRATE.get())) return true;
        }
        return false;
    }

    /** Ballast control: holds a chosen depth, level, until it is brought back up to the surface. */
    private void ballast(float dive) {
        if (depth == null) {
            if (dive >= 0 || !isSubmarine()) return;
            depth = body.py;
        }
        double floor = level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.OCEAN_FLOOR,
                Mth.floor(body.px), Mth.floor(body.pz));
        double next = Math.max(depth + dive * 0.22, floor + body.g.cy + 0.5);
        if (dive > 0 && next >= 62.0) { depth = null; return; }
        depth = next;
        body.py += Mth.clamp(depth - body.py, -0.25, 0.25);
        body.vy = 0;
        body.wx = 0;
        body.wz = 0;
        body.setYaw(-body.yaw());
        if (tickCount % 10 == 0) {
            for (Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(1.5))) {
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.WATER_BREATHING, 60, 0, false, false));
                p.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.NIGHT_VISION, 260, 0, false, false));
            }
        }
    }

    public void setHelmInput(float t, float s, float dive) {
        netDive = Mth.clamp(dive, -1f, 1f);
        setHelmInput(t, s);
    }

    public void setHelmInput(float t, float s) {
        netThrottle = Mth.clamp(t, -1f, 1f);
        netSteer = Mth.clamp(s, -1f, 1f);
        netFresh = 8;
    }

    // ------------------------------------------------------------------ tick

    @Override
    public void tick() {
        super.tick();
        if (blueprint == null || body == null) {
            if (blueprint == null && !level().isClientSide) bind(ShipBlueprint.createStarterRaft());
            return;
        }
        if (level().isClientSide) clientTick(); else serverTick();
    }

    private OceanWeatherEngine.WeatherState weather() {
        return level().isClientSide ? ClientWeatherState.get() : OceanWorldEvents.getCurrentWeather();
    }

    private final ShipBody.Terrain terrain = (x, z, yFrom) -> {
        int bx = Mth.floor(x), bz = Mth.floor(z);
        int by = Mth.floor(yFrom);
        for (int i = 0; i < 5; i++) {
            probe.set(bx, by - i, bz);
            if (!level().isLoaded(probe)) return -1e9;
            BlockState st = level().getBlockState(probe);
            if (st.isAir() || !st.getFluidState().isEmpty()) continue;
            VoxelShape shape = st.getCollisionShape(level(), probe);
            if (shape.isEmpty()) continue;
            return probe.getY() + shape.max(Direction.Axis.Y);
        }
        return -1e9;
    };

    private void serverTick() {
        LivingEntity rider = getControllingPassenger();
        float wantT = 0, wantS = 0;
        if (rider != null) {
            wantT = netFresh > 0 ? netThrottle : rider.zza;
            wantS = netFresh > 0 ? netSteer : rider.xxa;
        }
        if (netFresh > 0) netFresh--;
        throttle += (wantT - throttle) * 0.3f;
        steer += (wantS - steer) * 0.35f;
        body.throttle = throttle;
        body.steer = steer;

        OceanWeatherEngine.WeatherState ws = weather();
        double t = level().getGameTime();
        double windAccel = 0.10 * ws.windStrength;
        body.windX = ws.windDirX() * windAccel;
        body.windZ = ws.windDirZ() * windAccel;

        snapshotPrevious();
        int interval = 2 + body.g.size() / 6000;
        if ((tickCount + getId()) % interval == 0) {
            sea.update(ws, t);
            if (depth == null) body.updateFlooding(sea);
            else java.util.Arrays.fill(body.flooded, false);
        }
        for (int i = 0; i < 2; i++) {
            sea.update(ws, t + i * 0.5);
            body.step(0.025, sea, terrain);
        }
        ballast(rider != null && netFresh > 0 ? netDive : 0f);
        qPrev[0] = qCur[0]; qPrev[1] = qCur[1]; qPrev[2] = qCur[2]; qPrev[3] = qCur[3];
        qCur[0] = body.qx; qCur[1] = body.qy; qCur[2] = body.qz; qCur[3] = body.qw;
        syncEntityFromBody();
        carryEntities(true);
        wheelAnglePrev = wheelAngle;
        wheelAngle += (steer * 55.0f - wheelAngle) * 0.2f;

        if (!isRemoved()) {
            ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> this), new ShipStatePacket(
                    getId(), body.px, body.py, body.pz,
                    (float) body.qx, (float) body.qy, (float) body.qz, (float) body.qw,
                    steer, throttle));
        }
        if (tickCount % 10 == 0 && blueprint != null) {
            this.entityData.set(DATA_HULL, Mth.clamp(blueprint.hullHp() / Math.max(1f, blueprint.maxHp()), 0f, 1f));
        }
        if (tickCount % 2 == 0 && level() instanceof ServerLevel sl && body.speed() > 1.5) {
            spray(sl);
        }
        if (body.py < -70) discard();
    }

    private void spray(ServerLevel sl) {
        int[] hull = body.g.bottomCells;
        if (hull.length == 0) return;
        double[] w = new double[3];
        for (int k = 0; k < 2; k++) {
            int i = hull[random.nextInt(hull.length)];
            BlockPos p = blueprint.cellPos(i);
            body.localToWorld(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, w);
            double surf = OceanWeatherEngine.sampleWaveHeight(w[0], w[2], level().getGameTime(), weather());
            if (Math.abs(w[1] - surf) < 1.2) {
                sl.sendParticles(ParticleTypes.SPLASH, w[0], surf + 0.1, w[2], 2, 0.2, 0.05, 0.2, 0.05);
            }
        }
    }

    private void clientTick() {
        if (!(level().isClientSide)) return;
        // glide towards the last server state once per tick, so late or bunched packets do not jerk the ship
        snapshotPrevious();
        System.arraycopy(qCur, 0, qPrev, 0, 4);
        if (lerpSteps > 0) {
            double f = 1.0 / lerpSteps--;
            body.px += (target[0] - body.px) * f;
            body.py += (target[1] - body.py) * f;
            body.pz += (target[2] - body.pz) * f;
            double sign = body.qx * target[3] + body.qy * target[4] + body.qz * target[5] + body.qw * target[6] < 0 ? -1 : 1;
            body.qx += (target[3] * sign - body.qx) * f;
            body.qy += (target[4] * sign - body.qy) * f;
            body.qz += (target[5] * sign - body.qz) * f;
            body.qw += (target[6] * sign - body.qw) * f;
            body.updateRotation();
        }
        qCur[0] = body.qx; qCur[1] = body.qy; qCur[2] = body.qz; qCur[3] = body.qw;
        syncEntityFromBody();
        carryEntities(false);
        keepOnDeck(com.abyssalvoyage.client.ClientShipSupport.localPlayer());
        wheelAnglePrev = wheelAngle;
        wheelAngle += (steerSync * 55.0f - wheelAngle) * 0.2f;
    }

    private void snapshotPrevious() {
        prevPx = body.px; prevPy = body.py; prevPz = body.pz;
        System.arraycopy(body.rotation(), 0, prevRot, 0, 9);
    }

    private void syncEntityFromBody() {
        this.xo = getX(); this.yo = getY(); this.zo = getZ();
        this.xOld = getX(); this.yOld = getY(); this.zOld = getZ();
        setPos(body.px, body.py, body.pz);
        setDeltaMovement(body.vx / 20.0, body.vy / 20.0, body.vz / 20.0);
    }

    /** Client: applies an authoritative state from the server. */
    public void clientApplyState(double px, double py, double pz, float qx, float qy, float qz, float qw, float steerNow, float thr) {
        if (body == null) return;
        target[0] = px; target[1] = py; target[2] = pz;
        target[3] = qx; target[4] = qy; target[5] = qz; target[6] = qw;
        lerpSteps = 2;
        steerSync = steerNow;
    }

    private final double[] target = new double[7];
    private int lerpSteps;

    /** Client: a block was destroyed on the server. */
    public void clientRemoveCell(int cell) {
        if (blueprint == null || body == null || cell < 0 || cell >= blueprint.cells().length) return;
        ShipGrid g = body.g;
        double ox = g.cx, oy = g.cy, oz = g.cz;
        blueprint.removeCell(cell);
        body.gridChanged(ox, oy, oz);
        clientMeshDirty = true;
    }

    public boolean clientMeshDirty = true;

    // ------------------------------------------------------------------ carrying passengers on deck

    private void carryEntities(boolean serverSide) {
        double[] r0 = prevRot;
        double[] r1 = body.rotation();
        double dYaw = Math.toDegrees(Math.atan2(-r1[2], r1[8]) - Math.atan2(-r0[2], r0[8]));
        while (dYaw > 180) dYaw -= 360;
        while (dYaw < -180) dYaw += 360;
        AABB area = getBoundingBox().inflate(1.5);
        List<Entity> list;
        if (serverSide) {
            list = level().getEntities(this, area, e -> !(e instanceof Player) && !(e instanceof CustomShipEntity));
        } else {
            Player p = com.abyssalvoyage.client.ClientShipSupport.localPlayer();
            if (p == null || !p.getBoundingBox().intersects(area)) return;
            list = List.of(p);
        }
        for (Entity e : list) {
            if (e.isPassenger() || e.noPhysics || e.isSpectator()) continue;
            if (!isSupporting(e)) continue;
            double dx = e.getX() - prevPx, dy = e.getY() - prevPy, dz = e.getZ() - prevPz;
            double lx = r0[0] * dx + r0[3] * dy + r0[6] * dz;
            double ly = r0[1] * dx + r0[4] * dy + r0[7] * dz;
            double lz = r0[2] * dx + r0[5] * dy + r0[8] * dz;
            double nx = body.px + r1[0] * lx + r1[1] * ly + r1[2] * lz;
            double ny = body.py + r1[3] * lx + r1[4] * ly + r1[5] * lz;
            double nz = body.pz + r1[6] * lx + r1[7] * ly + r1[8] * lz;
            double mx = nx - e.getX(), my = ny - e.getY(), mz = nz - e.getZ();
            if (mx * mx + my * my + mz * mz > 16) continue;
            e.setPos(nx, ny, nz);
            if (serverSide) {
                e.xo += mx; e.yo += my; e.zo += mz;
                e.xOld += mx; e.yOld += my; e.zOld += mz;
            }
            if (e instanceof LivingEntity || e instanceof Player) {
                e.setYRot(e.getYRot() + (float) dYaw);
                e.yRotO += (float) dYaw;
                if (e instanceof LivingEntity le) { le.yBodyRot += (float) dYaw; le.yBodyRotO += (float) dYaw; le.yHeadRot += (float) dYaw; le.yHeadRotO += (float) dYaw; }
            }
            if (my > 0) e.fallDistance = 0;
            e.setOnGround(true);
        }
    }

    /** A moving deck can rise into a player's feet, which vanilla collision then ignores: push them back on top. */
    private void keepOnDeck(Player p) {
        if (p == null || p.isPassenger() || p.isSpectator() || p.getAbilities().flying || p.getDeltaMovement().y > 0.1) return;
        AABB bb = p.getBoundingBox();
        AABB feet = new AABB(bb.minX + 0.12, bb.minY, bb.minZ + 0.12, bb.maxX - 0.12, bb.minY + 0.5, bb.maxZ - 0.12);
        java.util.ArrayList<VoxelShape> shapes = new java.util.ArrayList<>();
        collectShapes(feet, shapes);
        double top = bb.minY;
        for (VoxelShape sh : shapes) {
            AABB b = sh.bounds();
            if (b.intersects(feet) && b.maxY > top && b.maxY <= bb.minY + 1.05) top = b.maxY;
        }
        if (top <= bb.minY + 0.001) return;
        p.setPos(p.getX(), top, p.getZ());
        p.setDeltaMovement(p.getDeltaMovement().x, 0, p.getDeltaMovement().z);
        p.setOnGround(true);
        p.fallDistance = 0;
    }

    private boolean isSupporting(Entity e) {
        AABB bb = e.getBoundingBox();
        AABB probeBox = new AABB(bb.minX, bb.minY - 0.5, bb.minZ, bb.maxX, bb.minY + 0.1, bb.maxZ);
        java.util.ArrayList<VoxelShape> shapes = new java.util.ArrayList<>();
        collectShapes(probeBox, shapes);
        for (VoxelShape s : shapes) {
            double top = s.max(Direction.Axis.Y);
            if (top <= bb.minY + 0.6 && top >= bb.minY - 0.5) return e.getDeltaMovement().y <= 0.12 || e.onGround();
        }
        return false;
    }

    // ------------------------------------------------------------------ collision + picking

    @Override
    protected AABB makeBoundingBox() {
        if (body == null) return super.makeBoundingBox();
        ShipGrid g = body.g;
        double[] r = body.rotation();
        double minX = Double.MAX_VALUE, minY = Double.MAX_VALUE, minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE, maxY = -Double.MAX_VALUE, maxZ = -Double.MAX_VALUE;
        for (int cx = 0; cx <= 1; cx++) for (int cy = 0; cy <= 1; cy++) for (int cz = 0; cz <= 1; cz++) {
            double dx = cx * g.sx - g.cx, dy = cy * g.sy - g.cy, dz = cz * g.sz - g.cz;
            double wx = getX() + r[0] * dx + r[1] * dy + r[2] * dz;
            double wy = getY() + r[3] * dx + r[4] * dy + r[5] * dz;
            double wz = getZ() + r[6] * dx + r[7] * dy + r[8] * dz;
            minX = Math.min(minX, wx); maxX = Math.max(maxX, wx);
            minY = Math.min(minY, wy); maxY = Math.max(maxY, wy);
            minZ = Math.min(minZ, wz); maxZ = Math.max(maxZ, wz);
        }
        return new AABB(minX, minY, minZ, maxX, maxY, maxZ);
    }

    /** Adds one world-space box per solid hull cell that overlaps the query box. */
    public void collectShapes(AABB query, List<VoxelShape> out) {
        if (body == null || blueprint == null) return;
        if (!getBoundingBox().inflate(0.5).intersects(query)) return;
        ShipGrid g = body.g;
        double[] r = body.rotation();
        double lminX = Double.MAX_VALUE, lminY = Double.MAX_VALUE, lminZ = Double.MAX_VALUE;
        double lmaxX = -Double.MAX_VALUE, lmaxY = -Double.MAX_VALUE, lmaxZ = -Double.MAX_VALUE;
        double[] l = new double[3];
        for (int i = 0; i < 8; i++) {
            body.worldToLocal((i & 1) == 0 ? query.minX : query.maxX, (i & 2) == 0 ? query.minY : query.maxY,
                    (i & 4) == 0 ? query.minZ : query.maxZ, l);
            lminX = Math.min(lminX, l[0]); lmaxX = Math.max(lmaxX, l[0]);
            lminY = Math.min(lminY, l[1]); lmaxY = Math.max(lmaxY, l[1]);
            lminZ = Math.min(lminZ, l[2]); lmaxZ = Math.max(lmaxZ, l[2]);
        }
        int x0 = Math.max(0, Mth.floor(lminX - 0.5)), x1 = Math.min(g.sx - 1, Mth.floor(lmaxX + 0.5));
        int y0 = Math.max(0, Mth.floor(lminY - 0.5)), y1 = Math.min(g.sy - 1, Mth.floor(lmaxY + 0.5));
        int z0 = Math.max(0, Mth.floor(lminZ - 0.5)), z1 = Math.min(g.sz - 1, Mth.floor(lmaxZ + 0.5));
        int added = 0;
        // boxes stay axis aligned, so widen them as the hull turns or gaps open between them
        double half = 0.5 + 0.21 * Math.min(1.0, 2.0 * Math.abs(r[0] * r[6]));
        for (int y = y0; y <= y1 && added < 600; y++)
            for (int z = z0; z <= z1; z++)
                for (int x = x0; x <= x1; x++) {
                    int i = g.idx(x, y, z);
                    if (!g.occ[i] || g.disp[i] < 0.2f) continue;
                    double dx = x + 0.5 - g.cx, dy = y + 0.5 - g.cy, dz = z + 0.5 - g.cz;
                    double wx = body.px + r[0] * dx + r[1] * dy + r[2] * dz;
                    double wy = body.py + r[3] * dx + r[4] * dy + r[5] * dz;
                    double wz = body.pz + r[6] * dx + r[7] * dy + r[8] * dz;
                    if (wx + 0.5 < query.minX || wx - 0.5 > query.maxX || wy + 0.5 < query.minY
                            || wy - 0.5 > query.maxY || wz + 0.5 < query.minZ || wz - 0.5 > query.maxZ) continue;
                    out.add(Shapes.create(wx - half, wy - 0.5, wz - half, wx + half, wy + 0.5, wz + half));
                    added++;
                }
    }

    /**
     * Ray test against the hull. Returns the hit cell index (or -1) and stores the hit distance
     * (blocks from {@code from}) in dist[0].
     */
    public int rayCell(Vec3 from, Vec3 to, double[] dist) {
        if (body == null) return -1;
        ShipGrid g = body.g;
        double[] a = new double[3], b = new double[3];
        body.worldToLocal(from.x, from.y, from.z, a);
        body.worldToLocal(to.x, to.y, to.z, b);
        double len = from.distanceTo(to);
        int steps = (int) Math.ceil(len / 0.1);
        for (int s = 0; s <= steps; s++) {
            double f = steps == 0 ? 0 : (double) s / steps;
            int x = Mth.floor(a[0] + (b[0] - a[0]) * f);
            int y = Mth.floor(a[1] + (b[1] - a[1]) * f);
            int z = Mth.floor(a[2] + (b[2] - a[2]) * f);
            if (x < 0 || y < 0 || z < 0 || x >= g.sx || y >= g.sy || z >= g.sz) continue;
            int i = g.idx(x, y, z);
            if (g.occ[i]) {
                dist[0] = len * f;
                return i;
            }
        }
        return -1;
    }

    @Override public boolean isPickable() { return false; }
    @Override public boolean isPushable() { return false; }
    @Override public boolean canBeCollidedWith() { return false; }
    @Override public boolean hurt(DamageSource source, float amount) { return false; }
    @Override public boolean isAttackable() { return false; }
    @Override public boolean fireImmune() { return true; }
    @Override public AABB getBoundingBoxForCulling() { return getBoundingBox().inflate(2.0); }

    // ------------------------------------------------------------------ interaction (server)

    /** Called from the interact packet. */
    public void handleInteract(ServerPlayer player, int cell) {
        if (blueprint == null || cell < 0 || cell >= blueprint.cells().length) return;
        if (player.distanceToSqr(getX(), getY(), getZ()) > 80 * 80) return;
        boolean wheel = cell == blueprint.helmIndex();
        boolean wrench = player.getMainHandItem().getItem() instanceof com.abyssalvoyage.item.ShipwrightWrenchItem
                || player.getOffhandItem().getItem() instanceof com.abyssalvoyage.item.ShipwrightWrenchItem;
        if (!wheel) {
            player.displayClientMessage(Component.literal("§7Right-click the steering wheel to take the helm (wrench in hand packs the ship)."), true);
            return;
        }
        if (wrench) {
            packInto(player);
        } else if (!player.isPassenger() && getPassengers().isEmpty()) {
            player.startRiding(this);
            player.displayClientMessage(Component.literal("§bAt the helm: W/S throttle, A/D rudder, Shift to leave."), true);
        } else if (getPassengers().contains(player)) {
            player.displayClientMessage(Component.literal("§7Hold the wrench and right-click the wheel to pack the ship."), true);
        }
    }

    public void packInto(Player player) {
        if (level().isClientSide || isRemoved() || blueprint == null) return;
        for (Entity p : getPassengers()) p.stopRiding();
        ItemStack packed = ShipItem.createFromBlueprint(blueprint);
        if (!player.getInventory().add(packed)) player.drop(packed, false);
        level().playSound(null, blockPosition(), ModSounds.WRENCH_PACK.get(), SoundSource.PLAYERS, 1.0f, 1.0f);
        player.displayClientMessage(Component.literal("§bPacked §f" + blueprint.getName() + "§b into your inventory."), true);
        discard();
    }

    // ------------------------------------------------------------------ damage API (creatures)

    /** Index of the hull cell closest to a world point, or -1. */
    public int nearestHullCell(Vec3 world, boolean submergedOnly) {
        if (body == null || blueprint == null) return -1;
        ShipGrid g = body.g;
        double best = Double.MAX_VALUE;
        int bi = -1;
        double[] w = new double[3];
        for (int i : g.hullCells) {
            BlockPos p = blueprint.cellPos(i);
            body.localToWorld(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, w);
            if (submergedOnly) {
                double surf = OceanWeatherEngine.sampleWaveHeight(w[0], w[2], level().getGameTime(), weather());
                if (w[1] > surf + 0.35) continue;
            }
            double dx = w[0] - world.x, dy = w[1] - world.y, dz = w[2] - world.z;
            double d = dx * dx + dy * dy + dz * dz;
            if (d < best) { best = d; bi = i; }
        }
        return bi;
    }

    public Vec3 cellWorldPos(int cell) {
        BlockPos p = blueprint.cellPos(cell);
        double[] w = new double[3];
        body.localToWorld(p.getX() + 0.5, p.getY() + 0.5, p.getZ() + 0.5, w);
        return new Vec3(w[0], w[1], w[2]);
    }

    /** Damages one cell; destroys it when its hit points run out. Returns true if destroyed. */
    public boolean damageCell(int cell, float amount) {
        if (level().isClientSide || blueprint == null || body == null) return false;
        if (cell < 0 || cell >= blueprint.cells().length || blueprint.stateAt(cell) == null) return false;
        BlockState state = blueprint.stateAt(cell);
        boolean broke = blueprint.damageCell(cell, amount);
        if (level() instanceof ServerLevel sl) {
            Vec3 w = cellWorldPos(cell);
            sl.sendParticles(ParticleTypes.CRIT, w.x, w.y, w.z, 3, 0.3, 0.3, 0.3, 0.05);
        }
        if (!broke) return false;
        ShipGrid g = body.g;
        double ox = g.cx, oy = g.cy, oz = g.cz;
        Vec3 w = cellWorldPos(cell);
        blueprint.removeCell(cell);
        body.gridChanged(ox, oy, oz);
        snapshotPrevious();
        ModNetwork.CHANNEL.send(PacketDistributor.TRACKING_ENTITY.with(() -> this), new ShipCellPacket(getId(), cell));
        if (level() instanceof ServerLevel sl) {
            sl.sendParticles(ParticleTypes.SPLASH, w.x, w.y, w.z, 14, 0.4, 0.3, 0.4, 0.2);
            if (random.nextFloat() < 0.5f && state.getBlock().asItem() != net.minecraft.world.item.Items.AIR) {
                ItemEntity_drop(w, state);
            }
            level().playSound(null, BlockPos.containing(w), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 0.8f, 1.3f);
        }
        return true;
    }

    private void ItemEntity_drop(Vec3 w, BlockState state) {
        net.minecraft.world.entity.item.ItemEntity ie = new net.minecraft.world.entity.item.ItemEntity(level(), w.x, w.y + 0.3, w.z,
                new ItemStack(state.getBlock().asItem()));
        level().addFreshEntity(ie);
    }

    /** Generic hull damage: chews a random submerged hull block. */
    public void damageHull(float amount) {
        if (level().isClientSide || body == null || blueprint == null) return;
        int[] hull = body.g.hullCells;
        if (hull.length == 0) return;
        Vec3 c = position();
        int cell = nearestHullCell(c.add(random.nextGaussian() * 3, -1.5, random.nextGaussian() * 3), true);
        if (cell >= 0) damageCell(cell, amount);
    }

    /** A kraken tentacle wraps the hull and rolls it hard. side: +1 / -1. */
    public void applyKrakenSlam(float side, float strength) {
        if (body == null || level().isClientSide) return;
        double[] r = body.rotation();
        int ax = body.g.forwardAxis;
        double lfx = ax == 0 ? 1 : ax == 1 ? -1 : 0;
        double lfz = ax == 2 ? 1 : ax == 3 ? -1 : 0;
        double fx = r[0] * lfx + r[2] * lfz, fy = r[3] * lfx + r[5] * lfz, fz = r[6] * lfx + r[8] * lfz;
        double k = side * strength * 0.045 / (1.0 + body.g.sx * 0.04);
        body.addAngularVelocity(fx * k, fy * k, fz * k);
        body.vy += strength * 0.03;
        damageHull(strength * 0.35f);
        level().playSound(null, blockPosition(), SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.HOSTILE, 0.9f, 0.72f);
    }

    /** Pushes the hull at a world point (rams, bites). */
    public void impulseAt(Vec3 point, Vec3 impulse) {
        if (body != null && !level().isClientSide) body.applyImpulse(point.x, point.y, point.z, impulse.x, impulse.y, impulse.z);
    }

    // ------------------------------------------------------------------ riders

    @Override protected boolean canAddPassenger(Entity passenger) { return getPassengers().isEmpty(); }

    @Override
    public LivingEntity getControllingPassenger() {
        Entity e = getFirstPassenger();
        return e instanceof LivingEntity le ? le : null;
    }

    @Override public boolean shouldRiderSit() { return false; }

    private Vec3 helmStandPoint(double extraBack, double extraUp) {
        if (body == null || blueprint == null) return position();
        int hi = blueprint.helmIndex();
        BlockPos hp = hi >= 0 ? blueprint.cellPos(hi) : new BlockPos(body.g.sx / 2, body.g.sy, body.g.sz / 2);
        int ax = body.g.forwardAxis;
        double lfx = ax == 0 ? 1 : ax == 1 ? -1 : 0;
        double lfz = ax == 2 ? 1 : ax == 3 ? -1 : 0;
        double[] w = new double[3];
        body.localToWorld(hp.getX() + 0.5 - lfx * (0.8 + extraBack), hp.getY() + extraUp, hp.getZ() + 0.5 - lfz * (0.8 + extraBack), w);
        return new Vec3(w[0], w[1], w[2]);
    }

    @Override
    protected void positionRider(Entity passenger, MoveFunction moveFunc) {
        if (!hasPassenger(passenger)) return;
        Vec3 p = helmStandPoint(0, 0.0);
        moveFunc.accept(passenger, p.x, p.y, p.z);
    }

    @Override
    public Vec3 getDismountLocationForPassenger(LivingEntity passenger) {
        return helmStandPoint(1.2, 1.1);
    }

    // ------------------------------------------------------------------ persistence + spawn data

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
        if (blueprint == null || body == null) return;
        tag.put("Blueprint", blueprint.save());
        ListTag st = new ListTag();
        double[] v = {body.px, body.py, body.pz, body.qx, body.qy, body.qz, body.qw, body.vx, body.vy, body.vz, body.wx, body.wy, body.wz};
        for (double d : v) st.add(net.minecraft.nbt.DoubleTag.valueOf(d));
        tag.put("Body", st);
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
        if (!tag.contains("Blueprint")) return;
        bind(ShipBlueprint.load(tag.getCompound("Blueprint")));
        if (tag.contains("Body", Tag.TAG_LIST)) {
            ListTag st = tag.getList("Body", Tag.TAG_DOUBLE);
            if (st.size() >= 13) {
                body.px = st.getDouble(0); body.py = st.getDouble(1); body.pz = st.getDouble(2);
                body.qx = st.getDouble(3); body.qy = st.getDouble(4); body.qz = st.getDouble(5); body.qw = st.getDouble(6);
                body.vx = st.getDouble(7); body.vy = st.getDouble(8); body.vz = st.getDouble(9);
                body.wx = st.getDouble(10); body.wy = st.getDouble(11); body.wz = st.getDouble(12);
                body.updateRotation();
                qPrev[0] = qCur[0] = body.qx; qPrev[1] = qCur[1] = body.qy; qPrev[2] = qCur[2] = body.qz; qPrev[3] = qCur[3] = body.qw;
                syncEntityFromBody();
            }
        }
    }

    @Override
    public void writeSpawnData(FriendlyByteBuf buf) {
        ShipBlueprint bp = getBlueprint();
        if (body == null) bind(bp);
        buf.writeNbt(bp.save());
        buf.writeDouble(body.px); buf.writeDouble(body.py); buf.writeDouble(body.pz);
        buf.writeFloat((float) body.qx); buf.writeFloat((float) body.qy); buf.writeFloat((float) body.qz); buf.writeFloat((float) body.qw);
    }

    @Override
    public void readSpawnData(FriendlyByteBuf buf) {
        CompoundTag tag = buf.readNbt();
        bind(ShipBlueprint.load(tag));
        body.px = buf.readDouble(); body.py = buf.readDouble(); body.pz = buf.readDouble();
        body.qx = buf.readFloat(); body.qy = buf.readFloat(); body.qz = buf.readFloat(); body.qw = buf.readFloat();
        body.updateRotation();
        qPrev[0] = qCur[0] = body.qx; qPrev[1] = qCur[1] = body.qy; qPrev[2] = qCur[2] = body.qz; qPrev[3] = qCur[3] = body.qw;
        syncEntityFromBody();
        snapshotPrevious();
    }

    @Override
    public Packet<ClientGamePacketListener> getAddEntityPacket() {
        return NetworkHooks.getEntitySpawningPacket(this);
    }
}
