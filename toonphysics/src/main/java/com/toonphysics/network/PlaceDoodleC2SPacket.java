package com.toonphysics.network;

import com.toonphysics.core.DoodleKind;
import com.toonphysics.core.PocketPhysicsMode;
import com.toonphysics.core.ShapeRecognizer;
import com.toonphysics.item.InkBrushItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.NetworkEvent;

import java.util.function.Supplier;

public record PlaceDoodleC2SPacket(
        BlockPos pos,
        int faceOrd,
        int kindOrd,
        int physicsOrd,
        byte[] pixels
) {
    public static void encode(PlaceDoodleC2SPacket m, FriendlyByteBuf b) {
        b.writeBlockPos(m.pos);
        b.writeVarInt(m.faceOrd);
        b.writeVarInt(m.kindOrd);
        b.writeVarInt(m.physicsOrd);
        b.writeByteArray(ShapeRecognizer.normalize(m.pixels));
    }

    public static PlaceDoodleC2SPacket decode(FriendlyByteBuf b) {
        return new PlaceDoodleC2SPacket(
                b.readBlockPos(),
                b.readVarInt(),
                b.readVarInt(),
                b.readVarInt(),
                b.readByteArray(ShapeRecognizer.PIXEL_COUNT)
        );
    }

    public static void handle(PlaceDoodleC2SPacket msg, Supplier<NetworkEvent.Context> ctx) {
        ctx.get().enqueueWork(() -> {
            ServerPlayer sp = ctx.get().getSender();
            if (sp == null) return;
            if (sp.blockPosition().distSqr(msg.pos) > 12 * 12) return;
            Direction face = Direction.from3DDataValue(msg.faceOrd);
            DoodleKind kind = DoodleKind.byOrdinal(msg.kindOrd);
            PocketPhysicsMode mode = PocketPhysicsMode.byOrdinal(msg.physicsOrd);
            InkBrushItem.paintDoodle(sp.serverLevel(), sp, msg.pos, face, msg.pixels, kind, mode);
        });
        ctx.get().setPacketHandled(true);
    }
}
