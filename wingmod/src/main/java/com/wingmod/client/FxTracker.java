package com.wingmod.client;

import com.wingmod.network.SyncPacket;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

public final class FxTracker {
    private static final Map<UUID, PlayerFx> MAP = new HashMap<>();

    private FxTracker() {
    }

    public static PlayerFx get(UUID id) {
        return MAP.get(id);
    }

    public static PlayerFx getOrCreate(UUID id) {
        return MAP.computeIfAbsent(id, k -> new PlayerFx());
    }

    public static void clear() {
        MAP.clear();
        Pk.stamina = Pk.MAX_STAMINA;
    }

    public static void onSync(SyncPacket p) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Entity e = mc.level.getEntity(p.entityId);
        if (!(e instanceof AbstractClientPlayer pl)) return;
        PlayerFx fx = getOrCreate(pl.getUUID());
        fx.deployed = p.deployed;
        if (pl != mc.player) {
            fx.gliding = p.gliding;
            fx.parkour = p.parkour;
            fx.dir = p.dir & 3;
            if (p.flapSeq != fx.flapSeq) {
                fx.flapSeq = p.flapSeq;
                fx.startFlap();
                pl.level().playLocalSound(pl.getX(), pl.getY(), pl.getZ(), SoundEvents.PHANTOM_FLAP, SoundSource.PLAYERS, 0.35f, 1.3f, false);
            }
        }
    }

    private static double wrap(double a) {
        while (a > Math.PI) a -= Math.PI * 2;
        while (a < -Math.PI) a += Math.PI * 2;
        return a;
    }

    public static void tick(Minecraft mc) {
        if (mc.level == null) return;
        Iterator<Map.Entry<UUID, PlayerFx>> it = MAP.entrySet().iterator();
        while (it.hasNext()) {
            Map.Entry<UUID, PlayerFx> en = it.next();
            if (mc.level.getPlayerByUUID(en.getKey()) == null) it.remove();
        }
        for (AbstractClientPlayer pl : mc.level.players()) {
            PlayerFx fx = getOrCreate(pl.getUUID());
            tickOne(pl, fx);
        }
    }

    private static void tickOne(AbstractClientPlayer pl, PlayerFx fx) {
        double dx = pl.getX() - pl.xo;
        double dy = pl.getY() - pl.yo;
        double dz = pl.getZ() - pl.zo;
        if (!fx.hasLast) {
            fx.hasLast = true;
            dx = dy = dz = 0;
        }
        double ovy = fx.vy;
        fx.vx = fx.vx * 0.55 + dx * 0.45;
        fx.vy = fx.vy * 0.55 + dy * 0.45;
        fx.vz = fx.vz * 0.55 + dz * 0.45;

        // unfold animation: wings fold away while gripping a wall or ledge
        fx.unfoldO = fx.unfold;
        boolean open = fx.deployed && !Pk.isGrip(fx.parkour);
        fx.unfold = Mth.clamp(fx.unfold + (open ? 0.1f : -0.12f), 0f, 1f);

        // flap animation
        if (fx.flapT >= 0f) {
            fx.flapT += 1f;
            if (fx.flapT >= PlayerFx.FLAP_TICKS) fx.flapT = -1f;
        }

        // pose blends
        fx.blendO = fx.blend;
        fx.blend += ((fx.parkour != Pk.NONE ? 1f : 0f) - fx.blend) * 0.35f;
        fx.glideBlendO = fx.glideBlend;
        fx.glideBlend += ((fx.gliding ? 1f : 0f) - fx.glideBlend) * 0.25f;

        // state timer
        if (fx.parkour != fx.lastParkour) {
            fx.lastParkour = fx.parkour;
            fx.stateTicks = 0;
        } else {
            fx.stateTicks++;
        }

        // wing load (how hard the wings are working) from vertical acceleration
        fx.loadO = fx.load;
        double lift = fx.vy - ovy + 0.08;
        float target = fx.gliding ? (float) Mth.clamp(lift / 0.12, 0.0, 1.0) : 0f;
        fx.load += (target - fx.load) * 0.3f;

        // bank angle from the change of heading
        fx.bankO = fx.bank;
        double hs = Math.sqrt(fx.vx * fx.vx + fx.vz * fx.vz);
        float bankTarget = 0f;
        if (hs > 0.08) {
            double heading = Math.atan2(fx.vz, fx.vx);
            double d = wrap(heading - fx.lastHeading);
            fx.lastHeading = heading;
            if (fx.gliding) bankTarget = (float) Mth.clamp(d * 7.0, -0.8, 0.8);
        }
        fx.bank += (bankTarget - fx.bank) * 0.25f;

        // hand-over-hand / foot phase
        fx.climbPhaseO = fx.climbPhase;
        if (fx.parkour == Pk.CLIMB) fx.climbPhase += (float) (Math.abs(fx.vy) * 9.0);
        else if (fx.parkour == Pk.SHIMMY) fx.climbPhase += (float) (hs * 10.0);
        else if (fx.parkour == Pk.HANG) fx.climbPhase += 0.03f;
        fx.lastVy = fx.vy;
    }
}
