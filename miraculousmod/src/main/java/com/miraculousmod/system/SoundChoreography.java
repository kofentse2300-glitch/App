package com.miraculousmod.system;

import com.miraculousmod.core.DragonStance;
import com.miraculousmod.core.MiraculousType;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class SoundChoreography {
    public static void playTransformBeat(ServerLevel level, BlockPos pos, MiraculousType type, int beat) {
        float basePitch = switch (type) {
            case LADYBUG -> 1.15f;
            case CAT -> 0.85f;
            case FOX -> 1.28f;
            case TURTLE -> 0.72f;
            case BEE -> 1.38f;
            case BUTTERFLY -> 0.68f;
            case PEACOCK -> 1.05f;
            case DRAGON -> 0.92f;
        };
        float[] chord = { 1.0f, 1.189f, 1.335f, 1.498f, 1.782f, 2.0f };
        float p = Math.min(2.0f, basePitch * chord[Math.max(0, Math.min(chord.length - 1, beat))]);
        level.playSound(null, pos, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1.0f, p);
        if (beat == 0) {
            level.playSound(null, pos, switch (type) {
                case CAT -> SoundEvents.PLAYER_ATTACK_SWEEP;
                case BUTTERFLY -> SoundEvents.ALLAY_AMBIENT_WITH_ITEM;
                case TURTLE -> SoundEvents.SHIELD_BLOCK;
                case DRAGON -> SoundEvents.LIGHTNING_BOLT_THUNDER;
                default -> SoundEvents.BEACON_ACTIVATE;
            }, SoundSource.PLAYERS, 0.55f, p);
        } else if (beat == 4) {
            level.playSound(null, pos, SoundEvents.BEACON_POWER_SELECT, SoundSource.PLAYERS, 0.95f, p);
            level.playSound(null, pos, SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.55f, Math.min(2.0f, p * 0.9f));
        }
    }

    public static void playDetransform(ServerLevel level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.BEACON_DEACTIVATE, SoundSource.PLAYERS, 0.85f, 1.15f);
        level.playSound(null, pos, SoundEvents.AMETHYST_CLUSTER_BREAK, SoundSource.PLAYERS, 0.6f, 0.9f);
    }

    public static void playComboSwing(ServerLevel level, BlockPos pos, MiraculousType type, int step, DragonStance stance) {
        float pitch = 0.88f + step * 0.14f;
        switch (type) {
            case LADYBUG -> level.playSound(null, pos, SoundEvents.FISHING_BOBBER_THROW, SoundSource.PLAYERS, 0.95f, pitch + 0.15f);
            case CAT -> level.playSound(null, pos, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, pitch);
            case FOX -> level.playSound(null, pos, SoundEvents.NOTE_BLOCK_FLUTE.value(), SoundSource.PLAYERS, 1.0f, Math.min(2.0f, 0.8f + step * 0.25f));
            case TURTLE -> level.playSound(null, pos, SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 0.9f, 0.8f + step * 0.12f);
            case BEE -> level.playSound(null, pos, SoundEvents.BEE_STING, SoundSource.PLAYERS, 0.9f, pitch + 0.2f);
            case BUTTERFLY -> level.playSound(null, pos, SoundEvents.TRIDENT_THROW, SoundSource.PLAYERS, 0.85f, pitch + 0.1f);
            case PEACOCK -> level.playSound(null, pos, SoundEvents.ELYTRA_FLYING, SoundSource.PLAYERS, 0.55f, Math.min(2.0f, pitch + 0.35f));
            case DRAGON -> {
                level.playSound(null, pos, SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.PLAYERS, 1.0f, pitch);
                if (stance == DragonStance.LIGHTNING) {
                    level.playSound(null, pos, SoundEvents.TRIDENT_THUNDER, SoundSource.PLAYERS, 0.35f, 1.5f);
                } else if (stance == DragonStance.WATER) {
                    level.playSound(null, pos, SoundEvents.PLAYER_SPLASH_HIGH_SPEED, SoundSource.PLAYERS, 0.45f, 1.3f);
                } else {
                    level.playSound(null, pos, SoundEvents.TRIDENT_RIPTIDE_1, SoundSource.PLAYERS, 0.45f, 1.4f);
                }
            }
        }
        if (step == 4) {
            level.playSound(null, pos, SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0f, 1.15f);
        }
    }
}
