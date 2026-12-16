package dev.saint.combat;

import net.minecraft.world.phys.Vec3;

import java.util.HashSet;
import java.util.Set;

/** Everything combat remembers about one player. */
public final class PS {
    public int combo;
    public long lastHit = -1000, nextAtk;
    /** 0 rush, 1 starfall, 2 volley, 3 spires, 4 dash */
    public final long[] cd = new long[5];
    public int form;
    public long formEnd, formCd;
    public int chain;
    public long chainEnd;
    public boolean climbing, gliding;
    public long climbUntil, glideUntil, invulUntil, noFallUntil;
    public long rushEnd;
    public Vec3 rushDir = Vec3.ZERO;
    public final Set<Integer> rushHit = new HashSet<>();
    public long lastSync, lastFormSync;
}
