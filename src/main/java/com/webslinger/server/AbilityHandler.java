package com.webslinger.server;

import com.webslinger.SuitUtil;
import com.webslinger.entity.WebBallEntity;
import com.webslinger.network.AbilityPacket;
import net.minecraft.network.chat.Component;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Enemy;

import java.util.List;

public final class AbilityHandler {
    private AbilityHandler() {}

    public static final int BALL_COOLDOWN = 25;      // 1.25 s
    public static final int SENSE_COOLDOWN = 300;    // 15 s
    public static final double SENSE_RADIUS = 28.0;

    public static void handle(ServerPlayer p, byte ability) {
        if (!SuitUtil.canSling(p)) {
            p.displayClientMessage(Component.translatable("msg.webslinger.no_shooters"), true);
            return;
        }
        switch (ability) {
            case AbilityPacket.ZIP -> {
                if (SwingTracker.tryUse(p, 0, 15)) SwingTracker.grace(p, 60);
            }
            case AbilityPacket.WEB_BALL -> {
                if (!SwingTracker.tryUse(p, 1, BALL_COOLDOWN)) return;
                ServerLevel level = p.serverLevel();
                WebBallEntity ball = new WebBallEntity(level, p);
                ball.shootFromRotation(p, p.getXRot(), p.getYRot(), 0.0F, 1.9F, 0.4F);
                level.addFreshEntity(ball);
                level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.CROSSBOW_SHOOT,
                        SoundSource.PLAYERS, 0.6F, 1.7F);
            }
            case AbilityPacket.SPIDER_SENSE -> {
                if (!SwingTracker.tryUse(p, 2, SENSE_COOLDOWN)) {
                    p.displayClientMessage(Component.translatable("msg.webslinger.sense_cooldown"), true);
                    return;
                }
                ServerLevel level = p.serverLevel();
                List<LivingEntity> found = level.getEntitiesOfClass(LivingEntity.class,
                        p.getBoundingBox().inflate(SENSE_RADIUS), e -> e != p && e instanceof Enemy && e.isAlive());
                for (LivingEntity e : found) {
                    e.addEffect(new MobEffectInstance(MobEffects.GLOWING, 140, 0, false, false));
                }
                for (int i = 0; i < 32; i++) {
                    double a = i / 32.0 * Math.PI * 2;
                    level.sendParticles(ParticleTypes.ELECTRIC_SPARK, p.getX() + Math.cos(a) * 1.2,
                            p.getY() + 1.0, p.getZ() + Math.sin(a) * 1.2, 1, 0, 0.05, 0, 0.15);
                }
                level.playSound(null, p.getX(), p.getY(), p.getZ(), SoundEvents.BEACON_POWER_SELECT,
                        SoundSource.PLAYERS, 0.7F, 1.6F);
                p.displayClientMessage(Component.translatable("msg.webslinger.sense_result", found.size()), true);
            }
            default -> { }
        }
    }
}
