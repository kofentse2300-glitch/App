package com.tacticalarmory.destruction;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

public class BlockDentRecord {
    public static final int MAX_CRATERS = 8;

    public static class Crater {
        public final float u;
        public final float v;
        public final int faceOrdinal;
        public final float radius;
        public final int depthPx;

        public Crater(float u, float v, int faceOrdinal, float radius, int depthPx) {
            this.u = u;
            this.v = v;
            this.faceOrdinal = faceOrdinal;
            this.radius = radius;
            this.depthPx = Math.max(2, Math.min(DentMath.MAX_DENT_PX, depthPx));
        }

        public Crater(float u, float v, int faceOrdinal, float radius) {
            this(u, v, faceOrdinal, radius, 2);
        }
    }

    public float remaining = 1.0F;
    public float tipDirX = 0.0F;
    public float tipDirZ = 1.0F;
    public final List<Crater> craters = new ArrayList<>();

    public void addCrater(float u, float v, int faceOrdinal, float radius, float dirX, float dirZ) {
        addCrater(u, v, faceOrdinal, radius, dirX, dirZ, DentMath.computeDentDepthPx(this.remaining));
    }

    public void addCrater(float u, float v, int faceOrdinal, float radius, float dirX, float dirZ, int depthPx) {
        // If hitting very close to an existing crater on the same face, deepen it by +2px!
        for (int i = 0; i < craters.size(); i++) {
            Crater existing = craters.get(i);
            if (existing.faceOrdinal == faceOrdinal
                    && Math.abs(existing.u - u) < 0.22F
                    && Math.abs(existing.v - v) < 0.22F) {
                int newDepth = Math.min(DentMath.MAX_DENT_PX, existing.depthPx + DentMath.DENT_STEP_PX);
                craters.set(i, new Crater(existing.u, existing.v, faceOrdinal, Math.max(existing.radius, radius), Math.max(newDepth, depthPx)));
                updateTipDir(dirX, dirZ);
                return;
            }
        }
        if (craters.size() >= MAX_CRATERS) craters.remove(0);
        craters.add(new Crater(u, v, faceOrdinal, radius, Math.max(DentMath.DENT_STEP_PX, depthPx)));
        updateTipDir(dirX, dirZ);
    }

    private void updateTipDir(float dirX, float dirZ) {
        float len = (float) Math.sqrt(dirX * dirX + dirZ * dirZ);
        if (len > 0.01F) {
            this.tipDirX = dirX / len;
            this.tipDirZ = dirZ / len;
        }
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putFloat("R", remaining);
        tag.putFloat("TX", tipDirX);
        tag.putFloat("TZ", tipDirZ);
        ListTag list = new ListTag();
        for (Crater c : craters) {
            CompoundTag ct = new CompoundTag();
            ct.putFloat("u", c.u);
            ct.putFloat("v", c.v);
            ct.putInt("f", c.faceOrdinal);
            ct.putFloat("r", c.radius);
            ct.putInt("d", c.depthPx);
            list.add(ct);
        }
        tag.put("C", list);
        return tag;
    }

    public static BlockDentRecord load(CompoundTag tag) {
        BlockDentRecord rec = new BlockDentRecord();
        rec.remaining = tag.getFloat("R");
        rec.tipDirX = tag.getFloat("TX");
        rec.tipDirZ = tag.getFloat("TZ");
        ListTag list = tag.getList("C", Tag.TAG_COMPOUND);
        for (int i = 0; i < list.size(); i++) {
            CompoundTag ct = list.getCompound(i);
            int d = ct.contains("d") ? ct.getInt("d") : DentMath.computeDentDepthPx(rec.remaining);
            rec.craters.add(new Crater(ct.getFloat("u"), ct.getFloat("v"), ct.getInt("f"), ct.getFloat("r"), d));
        }
        return rec;
    }
}
