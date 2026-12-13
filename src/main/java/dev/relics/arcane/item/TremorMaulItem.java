package dev.relics.arcane.item;

import dev.relics.arcane.*;
import dev.relics.arcane.entity.*;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

public class TremorMaulItem extends RelicItem {
    public static final String LEAPING = "arcane_leaping";
    private static final String SINCE = "arcane_leap_time";
    private static final String POWER = "arcane_leap_power";
    private static final String PEAK = "arcane_leap_peak";

    @Override public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.SPEAR; }

    @Override
    protected void released(ServerLevel level, Player p, float c) {
        p.swing(p.getUsedItemHand(), true);
        if (p.isShiftKeyDown()) {
            fissure(level, p, 16 + (int) (c * 40));
            p.getCooldowns().addCooldown(this, 30);
            return;
        }
        Vec3 look = p.getLookAngle();
        p.setDeltaMovement(look.x * (0.6 + c * 1.4), 0.6 + c * 1.1, look.z * (0.6 + c * 1.4));
        p.hurtMarked = true;
        p.getPersistentData().putBoolean(LEAPING, true);
        p.getPersistentData().putLong(SINCE, level.getGameTime());
        p.getPersistentData().putFloat(POWER, c);
        p.getPersistentData().putDouble(PEAK, p.getY());
        sound(p, SoundEvents.ENDER_DRAGON_FLAP, 2f, 0.7f);
    }

    public static void landingCheck(Player p) {
        if (!p.getPersistentData().getBoolean(LEAPING)) return;
        ServerLevel level = (ServerLevel) p.level();
        double peak = Math.max(p.getY(), p.getPersistentData().getDouble(PEAK));
        p.getPersistentData().putDouble(PEAK, peak);
        long air = level.getGameTime() - p.getPersistentData().getLong(SINCE);
        if (p.getAbilities().flying || air > 200) {
            p.getPersistentData().remove(LEAPING);
        } else if (air > 6 && (p.onGround() || p.isInWater())) {
            float radius = (float) Math.min(24, 8 + p.getPersistentData().getFloat(POWER) * 8 + (peak - p.getY()) * 0.5);
            ShockwaveEntity.spawn(level, p, p.position(), radius);
            p.getPersistentData().remove(LEAPING);
            p.getCooldowns().addCooldown(ArcaneRelics.TREMOR_MAUL.get(), 20);
        }
    }

    private static void fissure(ServerLevel level, Player p, int length) {
        Vec3 dir = new Vec3(p.getLookAngle().x, 0, p.getLookAngle().z).normalize();
        Vec3 side = new Vec3(-dir.z, 0, dir.x);
        double wander = 0;
        for (int i = 2; i < length; i++) {
            wander = Math.max(-2, Math.min(2, wander + level.random.nextDouble() - 0.5));
            Vec3 c = p.position().add(dir.scale(i)).add(side.scale(wander));
            double half = 1 + 1.5 * (1 - (double) i / length);
            for (double w = -half; w <= half; w += 0.8) {
                for (int y = 2; y >= -9; y--) {
                    BlockPos bp = BlockPos.containing(c.add(side.scale(w)).add(0, y, 0));
                    boolean edge = Math.abs(w) > half - 0.9 && y >= -2;
                    Destruction.shatter(level, bp, edge && level.random.nextInt(3) == 0
                            ? side.scale(Math.signum(w) * 0.3).add(0, 0.55, 0) : null);
                }
            }
            if (i % 3 == 0) level.sendParticles(ParticleTypes.LAVA, c.x, c.y, c.z, 6, 0.8, 0.2, 0.8, 0);
        }
        for (Entity e : level.getEntities(p, new AABB(p.position(), p.position().add(dir.scale(length))).inflate(3))) {
            Vec3 rel = e.position().subtract(p.position());
            double along = rel.dot(dir);
            if (e instanceof LivingEntity && along > 0 && along < length && Math.abs(rel.dot(side)) < 3) {
                e.hurt(level.damageSources().playerAttack(p), 18);
                e.setDeltaMovement(0, 0.9, 0);
                e.hurtMarked = true;
            }
        }
        sound(p, SoundEvents.GENERIC_EXPLODE, 3f, 0.5f);
    }
}
