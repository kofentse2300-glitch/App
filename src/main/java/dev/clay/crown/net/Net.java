package dev.clay.crown.net;

import dev.clay.crown.ClayCrown;
import dev.clay.crown.clay.Sculpt;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.simple.SimpleChannel;

public final class Net {
    /** Right-click went down or up. */
    public record Hold(boolean down, int ability, int size) {}

    /** How a mob is currently being squashed. */
    public record Mob(int id, float stretch, float scale, float x, float y, float z, boolean held) {}

    public static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(ClayCrown.ID, "main"), () -> "1", "1"::equals, "1"::equals);

    public static void register() {
        CHANNEL.messageBuilder(Hold.class, 0, NetworkDirection.PLAY_TO_SERVER)
                .encoder((m, b) -> {
                    b.writeBoolean(m.down());
                    b.writeByte(m.ability());
                    b.writeByte(m.size());
                })
                .decoder(b -> new Hold(b.readBoolean(), b.readByte(), b.readByte()))
                .consumerMainThread((m, ctx) -> {
                    ServerPlayer p = ctx.get().getSender();
                    if (p == null) return;
                    if (m.down()) Sculpt.start(p, m.ability(), m.size());
                    else Sculpt.stop(p);
                })
                .add();
        CHANNEL.messageBuilder(Mob.class, 1, NetworkDirection.PLAY_TO_CLIENT)
                .encoder((m, b) -> {
                    b.writeVarInt(m.id());
                    b.writeFloat(m.stretch());
                    b.writeFloat(m.scale());
                    b.writeFloat(m.x());
                    b.writeFloat(m.y());
                    b.writeFloat(m.z());
                    b.writeBoolean(m.held());
                })
                .decoder(b -> new Mob(b.readVarInt(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readFloat(), b.readBoolean()))
                .consumerMainThread((m, ctx) -> DistExecutor.unsafeRunWhenOn(Dist.CLIENT,
                        () -> () -> dev.clay.crown.client.MobSquash.receive(m)))
                .add();
    }

    public static void mob(LivingEntity e, float stretch, float scale, Vec3 axis, boolean held) {
        CHANNEL.send(PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> e),
                new Mob(e.getId(), stretch, scale, (float) axis.x, (float) axis.y, (float) axis.z, held));
    }
}
