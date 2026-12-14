package dev.regen;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;

/** Everything about one player's body. The same class is used on the server and for syncing. */
public final class Body {
    public static final int HEAD = 0, TORSO = 1, RARM = 2, LARM = 3, RLEG = 4, LLEG = 5, PARTS = 6;
    public static final String[] NAMES = {"head", "torso", "right arm", "left arm", "right leg", "left leg"};
    public static final float[] MAX = {14, 26, 11, 11, 13, 13};
    /** Ticks to regrow each part from nothing when not burning. */
    public static final int[] GROW = {140, 220, 130, 130, 160, 160};
    public static final int COOLDOWNS = 7; // arm, hug, mech, recall, mob attack, mob special, drop

    public final float[] hp = new float[PARTS];
    public final boolean[] gone = new boolean[PARTS];
    public final float[] grow = new float[PARTS];
    public final int[] scars = new int[PARTS];
    public final int[] cd = new int[COOLDOWNS];
    public boolean skating, burning;
    /** 0 = none, 1 = rushing, 2 = hugging. */
    public int hug;
    /** Ticks spent sinking into the ground before the mech rises, 0 = not sinking. */
    public int sinking;
    /** After a blood hug only the legs are left standing while the rest grows back. */
    public boolean stump;
    /** Entity type of the body being worn, empty when in your own. */
    public String host = "";
    /** What the worn mob looks like (colour, size and so on). */
    public CompoundTag look = new CompoundTag();
    public float hostHp, hostMax;
    public int hostAge;
    /** The limb you are regrowing from after jumping into it, or -1. */
    public int anchor = -1;
    /** 0 = nowhere to jump, 1 = a dropped limb, 2 = a creature that ate one. */
    public int jump;
    /** Server only. */
    public CompoundTag hostData;
    public java.util.UUID eater;

    public Body() {
        reset();
    }

    public void reset() {
        for (int i = 0; i < PARTS; i++) {
            hp[i] = MAX[i];
            gone[i] = false;
            grow[i] = 0;
            scars[i] = 0;
        }
        for (int i = 0; i < COOLDOWNS; i++) cd[i] = 0;
        skating = burning = stump = false;
        hug = sinking = hostAge = jump = 0;
        host = "";
        look = new CompoundTag();
        hostData = null;
        hostHp = hostMax = 0;
        anchor = -1;
        eater = null;
    }

    public boolean hosting() {
        return !host.isEmpty();
    }

    public int legsGone() {
        return hosting() ? 0 : (gone[RLEG] ? 1 : 0) + (gone[LLEG] ? 1 : 0);
    }

    public boolean headless() {
        return gone[HEAD];
    }

    /** Lying limp on the floor. */
    public boolean ragdoll() {
        return gone[HEAD] && !stump && !hosting();
    }

    public boolean crawling() {
        return !stump && !hosting() && (ragdoll() || legsGone() == 2);
    }

    /** Cannot move by their own will. */
    public boolean frozen() {
        return ragdoll() || stump || hug != 0 || sinking > 0;
    }

    public boolean destroyed() {
        for (boolean g : gone) if (!g) return false;
        return true;
    }

    public boolean anyGone() {
        for (boolean g : gone) if (g) return true;
        return false;
    }

    public int totalScars() {
        int n = 0;
        for (int s : scars) n += s;
        return n;
    }

    public void write(FriendlyByteBuf b) {
        for (int i = 0; i < PARTS; i++) {
            b.writeFloat(hp[i]);
            b.writeBoolean(gone[i]);
            b.writeFloat(grow[i]);
            b.writeByte(scars[i]);
        }
        for (int c : cd) b.writeVarInt(c);
        b.writeBoolean(skating);
        b.writeBoolean(burning);
        b.writeByte(hug);
        b.writeVarInt(sinking);
        b.writeBoolean(stump);
        b.writeUtf(host);
        b.writeNbt(look);
        b.writeFloat(hostHp);
        b.writeFloat(hostMax);
        b.writeVarInt(hostAge);
        b.writeByte(anchor);
        b.writeByte(jump);
    }

    public static Body read(FriendlyByteBuf b) {
        Body s = new Body();
        for (int i = 0; i < PARTS; i++) {
            s.hp[i] = b.readFloat();
            s.gone[i] = b.readBoolean();
            s.grow[i] = b.readFloat();
            s.scars[i] = b.readByte();
        }
        for (int i = 0; i < COOLDOWNS; i++) s.cd[i] = b.readVarInt();
        s.skating = b.readBoolean();
        s.burning = b.readBoolean();
        s.hug = b.readByte();
        s.sinking = b.readVarInt();
        s.stump = b.readBoolean();
        s.host = b.readUtf();
        s.look = b.readNbt();
        s.hostHp = b.readFloat();
        s.hostMax = b.readFloat();
        s.hostAge = b.readVarInt();
        s.anchor = b.readByte();
        s.jump = b.readByte();
        return s;
    }

    public CompoundTag save() {
        CompoundTag t = new CompoundTag();
        for (int i = 0; i < PARTS; i++) {
            t.putFloat("hp" + i, hp[i]);
            t.putBoolean("gone" + i, gone[i]);
            t.putFloat("grow" + i, grow[i]);
            t.putInt("scar" + i, scars[i]);
        }
        t.putBoolean("stump", stump);
        t.putInt("anchor", anchor);
        return t;
    }

    public void load(CompoundTag t) {
        reset();
        if (!t.contains("hp0")) return;
        for (int i = 0; i < PARTS; i++) {
            hp[i] = t.getFloat("hp" + i);
            gone[i] = t.getBoolean("gone" + i);
            grow[i] = t.getFloat("grow" + i);
            scars[i] = t.getInt("scar" + i);
        }
        stump = t.getBoolean("stump");
        anchor = t.contains("anchor") ? t.getInt("anchor") : -1;
    }
}
