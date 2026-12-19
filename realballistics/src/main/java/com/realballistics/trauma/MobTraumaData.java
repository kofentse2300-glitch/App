package com.realballistics.trauma;

import net.minecraft.network.FriendlyByteBuf;

public class MobTraumaData {
    public boolean leftLegCrippled = false;
    public boolean rightLegCrippled = false;
    public boolean leftArmCrippled = false;
    public boolean rightArmCrippled = false;
    public boolean disarmed = false;

    public boolean clutchingChest = false;
    public int bleedTicksRemaining = 0;

    public float headSnapBack = 0.0f;       // 0..1 intensity (head bends back sharply)
    public float headSnapVel = 0.0f;
    public boolean headshotKilled = false;

    public float hitRecoilPitch = 0.0f;     // flinch impulse
    public float hitRecoilYaw = 0.0f;
    public int hitRecoilTicks = 0;

    // Derived convenience states
    public boolean limping = false;
    public boolean crawling = false;

    // Client-side smooth animation state (never authoritative)
    public float animPhase = 0.0f;
    public float clutchBlend = 0.0f;
    public float crawlBlend = 0.0f;
    public float headBendBlend = 0.0f;

    public void recomputeDerived() {
        crawling = leftLegCrippled && rightLegCrippled;
        limping = !crawling && (leftLegCrippled || rightLegCrippled);
    }

    public boolean hasAnyTrauma() {
        return leftLegCrippled || rightLegCrippled || leftArmCrippled || rightArmCrippled
                || disarmed || clutchingChest || headSnapBack > 0.01f || headshotKilled
                || hitRecoilTicks > 0;
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeBoolean(leftLegCrippled);
        buf.writeBoolean(rightLegCrippled);
        buf.writeBoolean(leftArmCrippled);
        buf.writeBoolean(rightArmCrippled);
        buf.writeBoolean(disarmed);
        buf.writeBoolean(clutchingChest);
        buf.writeInt(bleedTicksRemaining);
        buf.writeFloat(headSnapBack);
        buf.writeBoolean(headshotKilled);
        buf.writeFloat(hitRecoilPitch);
        buf.writeFloat(hitRecoilYaw);
        buf.writeInt(hitRecoilTicks);
    }

    public void read(FriendlyByteBuf buf) {
        leftLegCrippled = buf.readBoolean();
        rightLegCrippled = buf.readBoolean();
        leftArmCrippled = buf.readBoolean();
        rightArmCrippled = buf.readBoolean();
        disarmed = buf.readBoolean();
        clutchingChest = buf.readBoolean();
        bleedTicksRemaining = buf.readInt();
        headSnapBack = buf.readFloat();
        headshotKilled = buf.readBoolean();
        hitRecoilPitch = buf.readFloat();
        hitRecoilYaw = buf.readFloat();
        hitRecoilTicks = buf.readInt();
        recomputeDerived();
    }
}
