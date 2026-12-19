package com.realballistics.physics;

import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;

import java.util.ArrayList;
import java.util.List;

public class BlockDentData {
    public static final int MAX_CRATERS = 8;

    public record Crater(Direction face, float u, float v, float scale) {}

    public int integrity = 100; // 0..100, collapses at <= 40!
    public final List<Crater> craters = new ArrayList<>();

    public void addCrater(Direction face, float u, float v, float scale) {
        if (craters.size() >= MAX_CRATERS) {
            craters.remove(0);
        }
        craters.add(new Crater(face, Math.max(0.08f, Math.min(0.92f, u)),
                Math.max(0.08f, Math.min(0.92f, v)), scale));
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeVarInt(integrity);
        buf.writeVarInt(craters.size());
        for (Crater c : craters) {
            buf.writeByte(c.face.get3DDataValue());
            buf.writeFloat(c.u);
            buf.writeFloat(c.v);
            buf.writeFloat(c.scale);
        }
    }

    public static BlockDentData read(FriendlyByteBuf buf) {
        BlockDentData data = new BlockDentData();
        data.integrity = buf.readVarInt();
        int count = Math.min(MAX_CRATERS, buf.readVarInt());
        for (int i = 0; i < count; i++) {
            Direction f = Direction.from3DDataValue(buf.readByte());
            float u = buf.readFloat();
            float v = buf.readFloat();
            float s = buf.readFloat();
            data.craters.add(new Crater(f, u, v, s));
        }
        return data;
    }
}
