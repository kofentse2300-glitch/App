package com.tacticalarmory;

import com.tacticalarmory.destruction.BlockDentRecord;
import com.tacticalarmory.network.GunActionPacket;
import com.tacticalarmory.network.GunShotFxPacket;
import com.tacticalarmory.network.SyncBlockDentPacket;
import com.tacticalarmory.network.SyncMobInjuryPacket;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

public class PacketRoundtripTest {
    @Test
    void syncBlockDentPacketRoundTripsBothAddAndRemove() {
        BlockDentRecord rec = new BlockDentRecord();
        rec.remaining = 0.62F;
        rec.addCrater(0.45F, 0.55F, 2, 0.25F, 1.0F, 0.0F);
        BlockPos pos = new BlockPos(12, 64, -34);

        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SyncBlockDentPacket.encode(new SyncBlockDentPacket(pos, rec.save(), false), buf);
        SyncBlockDentPacket decoded = SyncBlockDentPacket.decode(buf);

        assertEquals(pos, decoded.getPos());
        assertFalse(decoded.isRemove());
        assertEquals(0, buf.readableBytes(), "Buffer must be fully consumed");
        BlockDentRecord out = BlockDentRecord.load(decoded.getData());
        assertEquals(0.62F, out.remaining, 0.001F);
        assertEquals(1, out.craters.size());

        FriendlyByteBuf buf2 = new FriendlyByteBuf(Unpooled.buffer());
        SyncBlockDentPacket.encode(new SyncBlockDentPacket(pos, new CompoundTag(), true), buf2);
        SyncBlockDentPacket decoded2 = SyncBlockDentPacket.decode(buf2);
        assertTrue(decoded2.isRemove());
        assertEquals(0, buf2.readableBytes());
    }

    @Test
    void syncMobInjuryPacketRoundTripsCleanly() {
        CompoundTag tag = new CompoundTag();
        tag.putBoolean("Limp", true);
        FriendlyByteBuf buf = new FriendlyByteBuf(Unpooled.buffer());
        SyncMobInjuryPacket.encode(new SyncMobInjuryPacket(42, tag), buf);
        SyncMobInjuryPacket decoded = SyncMobInjuryPacket.decode(buf);
        assertEquals(42, decoded.getEntityId());
        assertTrue(decoded.getData().getBoolean("Limp"));
        assertEquals(0, buf.readableBytes());
    }

    @Test
    void gunShotFxAndActionPacketsConsumeAllBytes() {
        FriendlyByteBuf b1 = new FriendlyByteBuf(Unpooled.buffer());
        GunShotFxPacket.encode(new GunShotFxPacket(7, 2, new Vec3(1, 2, 3), new Vec3(4, 5, 6), true, 1), b1);
        GunShotFxPacket fx = GunShotFxPacket.decode(b1);
        assertEquals(7, fx.shooterId);
        assertEquals(2, fx.specOrdinal);
        assertTrue(fx.hitEntity);
        assertEquals(0, b1.readableBytes());

        FriendlyByteBuf b2 = new FriendlyByteBuf(Unpooled.buffer());
        GunActionPacket.encode(new GunActionPacket(GunActionPacket.ACTION_SHOOT, true), b2);
        GunActionPacket.decode(b2);
        assertEquals(0, b2.readableBytes());
    }
}
