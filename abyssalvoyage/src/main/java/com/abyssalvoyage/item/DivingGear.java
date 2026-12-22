package com.abyssalvoyage.item;

import com.abyssalvoyage.AbyssalVoyageMod;
import com.abyssalvoyage.entity.CustomShipEntity;
import com.abyssalvoyage.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import org.joml.Vector3f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/** Server side of the diving suit, helmet lamp and tether rope. */
@Mod.EventBusSubscriber(modid = AbyssalVoyageMod.MODID)
public final class DivingGear {
    private record Lamp(ServerLevel level, Set<BlockPos> blocks) {}

    private static final Map<UUID, Lamp> LAMPS = new HashMap<>();

    private DivingGear() {}

    // ------------------------------------------------------------------ rope

    static void tie(ServerPlayer p) {
        CompoundTag data = p.getPersistentData();
        if (data.hasUUID("avRope")) {
            data.remove("avRope");
            p.displayClientMessage(Component.literal("Rope untied"), true);
            return;
        }
        CustomShipEntity best = null;
        for (CustomShipEntity s : p.serverLevel().getEntitiesOfClass(CustomShipEntity.class, p.getBoundingBox().inflate(10))) {
            if (best == null || s.distanceToSqr(p) < best.distanceToSqr(p)) best = s;
        }
        if (best == null) {
            p.displayClientMessage(Component.literal("Get closer to a boat to tie the rope"), true);
            return;
        }
        data.putUUID("avRope", best.getUUID());
        remember(data, best);
        p.displayClientMessage(Component.literal("Rope tied to " + best.getShipName() + ". Hold Z to pull yourself back"), true);
    }

    private static void remember(CompoundTag data, Entity ship) {
        data.putDouble("avX", ship.getX());
        data.putDouble("avY", ship.getY());
        data.putDouble("avZ", ship.getZ());
    }

    /** Where the tied boat is now, or where it was last seen if it is too far away to be loaded. */
    private static Vec3 anchor(ServerPlayer p) {
        CompoundTag data = p.getPersistentData();
        Entity ship = p.serverLevel().getEntity(data.getUUID("avRope"));
        if (ship != null) remember(data, ship);
        return new Vec3(data.getDouble("avX"), data.getDouble("avY") + 1.8, data.getDouble("avZ"));
    }

    public static void pull(ServerPlayer p) {
        if (!p.getPersistentData().hasUUID("avRope") || p.isPassenger() || p.level().dimension() != net.minecraft.world.level.Level.OVERWORLD) return;
        Vec3 to = anchor(p).subtract(p.position());
        double d = to.length();
        p.fallDistance = 0;
        if (d < 3.5) {
            if (p.serverLevel().getEntity(p.getPersistentData().getUUID("avRope")) == null) {
                p.getPersistentData().remove("avRope");
                p.displayClientMessage(Component.literal("The boat is gone, rope untied"), true);
            } else {
                Vec3 a = anchor(p);
                p.teleportTo(a.x, a.y, a.z);
            }
            return;
        }
        p.setDeltaMovement(to.scale(Math.min(0.9, 0.25 + d * 0.05) / d));
        p.hurtMarked = true;
    }

    // ------------------------------------------------------------------ tick

    @SubscribeEvent
    public static void onTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || !(event.player instanceof ServerPlayer p) || p.tickCount % 3 != 0) return;
        boolean helmet = p.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.DIVING_HELMET.get()) && p.isAlive();
        if (helmet && p.isInWater()) {
            p.addEffect(new MobEffectInstance(MobEffects.WATER_BREATHING, 60, 0, false, false));
        }
        light(p, helmet);
        if (p.getPersistentData().hasUUID("avRope")) {
            Vec3 to = anchor(p).subtract(p.position());
            double d = to.length();
            DustParticleOptions rope = new DustParticleOptions(new Vector3f(0.6f, 0.45f, 0.2f), 0.8f);
            for (double s = 1.0; s < Math.min(d, 24); s += 0.8) {
                Vec3 at = p.position().add(0, 0.9, 0).add(to.scale(s / d));
                p.serverLevel().sendParticles(p, rope, true, at.x, at.y, at.z, 1, 0, 0, 0, 0);
            }
        }
    }

    // ------------------------------------------------------------------ head lamp: invisible light blocks

    private static void light(ServerPlayer p, boolean on) {
        ServerLevel level = p.serverLevel();
        Set<BlockPos> want = new HashSet<>();
        if (on) {
            Vec3 eye = p.getEyePosition();
            Vec3 look = p.getLookAngle();
            BlockPos far = null;
            for (int i = 0; i <= 14; i++) {
                BlockPos pos = BlockPos.containing(eye.add(look.scale(i)));
                BlockState st = level.getBlockState(pos);
                if (!free(st)) {
                    if (st.blocksMotion()) break;
                    continue;
                }
                if (i == 0 || i == 6) want.add(pos);
                far = pos;
            }
            if (far != null) want.add(far);
        }
        Lamp old = LAMPS.get(p.getUUID());
        if (old != null) {
            for (BlockPos pos : old.blocks()) {
                if (old.level() != level || !want.contains(pos)) clear(old.level(), pos);
            }
        }
        for (BlockPos pos : want) {
            BlockState st = level.getBlockState(pos);
            if (st.is(Blocks.LIGHT)) continue;
            level.setBlock(pos, Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15)
                    .setValue(LightBlock.WATERLOGGED, !st.getFluidState().isEmpty()), 2);
        }
        if (want.isEmpty()) LAMPS.remove(p.getUUID());
        else LAMPS.put(p.getUUID(), new Lamp(level, want));
    }

    private static boolean free(BlockState st) {
        return st.isAir() || st.is(Blocks.LIGHT) || st.is(Blocks.WATER) && st.getFluidState().isSource();
    }

    private static void clear(ServerLevel level, BlockPos pos) {
        BlockState st = level.getBlockState(pos);
        if (st.is(Blocks.LIGHT)) level.setBlock(pos, st.getFluidState().createLegacyBlock(), 2);
    }

    private static void drop(UUID id) {
        Lamp lamp = LAMPS.remove(id);
        if (lamp != null) lamp.blocks().forEach(pos -> clear(lamp.level(), pos));
    }

    @SubscribeEvent
    public static void onLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        drop(event.getEntity().getUUID());
    }

    @SubscribeEvent
    public static void onStopping(ServerStoppingEvent event) {
        Set.copyOf(LAMPS.keySet()).forEach(DivingGear::drop);
    }

    // ------------------------------------------------------------------ protection + starter kit

    @SubscribeEvent
    public static void onHurt(LivingHurtEvent event) {
        if (event.getEntity().getItemBySlot(EquipmentSlot.CHEST).is(ModItems.DIVING_SUIT.get())) {
            event.setAmount(event.getAmount() * 0.6f);
        }
    }

    @SubscribeEvent
    public static void onJoin(PlayerEvent.PlayerLoggedInEvent event) {
        CompoundTag root = event.getEntity().getPersistentData();
        CompoundTag kept = root.getCompound("PlayerPersisted");
        if (kept.getBoolean("avDiveKit")) return;
        kept.putBoolean("avDiveKit", true);
        root.put("PlayerPersisted", kept);
        for (var item : new net.minecraft.world.item.Item[]{ModItems.DIVING_HELMET.get(), ModItems.DIVING_SUIT.get(),
                ModItems.TETHER_ROPE.get(), ModItems.BUOYANCY_CRATE_ITEM.get()}) {
            event.getEntity().getInventory().add(new net.minecraft.world.item.ItemStack(item));
        }
    }
}
