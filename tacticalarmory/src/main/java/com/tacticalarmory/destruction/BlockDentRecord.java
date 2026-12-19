package com.tacticalarmory.destruction;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;

import java.util.ArrayList;
import java.util.List;

public class BlockDentRecord {
    public static final int MAX_CRATERS = 8;

    public static class Crater {
        public final float u;      // local 0..1 on face
        public final float v;      // local 0..1 on face
        public final int faceOrdinal;
        public final float radius;

        public Crater(float u, float v, int faceOrdinal, float radius) {
            this.u = u;
            this.v = v;
            this.faceOrdinal = faceOrdinal;
            this.radius = radius;
        }
    }

    public float remaining = 1.0F;
    public float tipDirX = 0.0F;
    public float tipDirZ = 1.0F;
    public final List<Crater> craters = new ArrayList<>();

    public void addCrater(float u, float v, int faceOrdinal, float radius, float dirX, float dirZ) {
        if (craters.size() >= MAX_CRATERS) {
            craters.remove(0);
        }
        craters.add(new Crater(u, v, faceOrdinal, radius));
        // Tip away from incoming bullet face bias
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
            rec.craters.add(new Crater(ct.getFloat("u"), ct.getFloat("v"), ct.getInt("f"), ct.getFloat("r")));
        }
        return rec;
    }
}
