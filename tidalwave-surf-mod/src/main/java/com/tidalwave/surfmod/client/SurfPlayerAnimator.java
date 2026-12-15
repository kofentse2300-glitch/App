package com.tidalwave.surfmod.client;

import com.tidalwave.surfmod.TidalWaveMod;
import com.tidalwave.surfmod.entity.AbstractSurfboardEntity.SurfAnimState;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonConfiguration;
import dev.kosmx.playerAnim.api.firstPerson.FirstPersonMode;
import dev.kosmx.playerAnim.api.layered.IAnimation;
import dev.kosmx.playerAnim.api.layered.KeyframeAnimationPlayer;
import dev.kosmx.playerAnim.api.layered.ModifierLayer;
import dev.kosmx.playerAnim.api.layered.modifier.AbstractFadeModifier;
import dev.kosmx.playerAnim.core.data.KeyframeAnimation;
import dev.kosmx.playerAnim.core.util.Ease;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationAccess;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationFactory;
import dev.kosmx.playerAnim.minecraftApi.PlayerAnimationRegistry;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Integrates KosmX's playerAnimator 1.0.2 to play smooth full-body animations
 * for paddling, barrel riding, carving, 360 tricks, kickflips, bizarre surfing, and wipeouts.
 */
public final class SurfPlayerAnimator {

    public static final ResourceLocation LAYER_ID = new ResourceLocation(TidalWaveMod.MOD_ID, "surf_layer");
    private static final Map<UUID, SurfAnimState> LAST_STATE = new ConcurrentHashMap<>();
    /** Game time until which a wipeout tumble keeps playing even though the rider has been thrown off. */
    private static final Map<UUID, Long> HOLD_UNTIL = new ConcurrentHashMap<>();
    private static final int WIPEOUT_HOLD_TICKS = 32;

    public static void registerFactory() {
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
                LAYER_ID,
                1000,
                player -> new ModifierLayer<>()
        );
    }

    @SuppressWarnings("unchecked")
    public static void applyAnimState(AbstractClientPlayer player, SurfAnimState nextState) {
        SurfAnimState prev = LAST_STATE.get(player.getUUID());
        if (prev == nextState) return;
        LAST_STATE.put(player.getUUID(), nextState);
        if (nextState == SurfAnimState.WIPEOUT) {
            HOLD_UNTIL.put(player.getUUID(), player.level().getGameTime() + WIPEOUT_HOLD_TICKS);
        }

        var layerObj = PlayerAnimationAccess.getPlayerAssociatedData(player).get(LAYER_ID);
        if (!(layerObj instanceof ModifierLayer<?> rawLayer)) return;
        ModifierLayer<IAnimation> layer = (ModifierLayer<IAnimation>) rawLayer;

        if (nextState == SurfAnimState.IDLE) {
            layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(6, Ease.INOUTSINE), null);
            return;
        }

        String animKey = switch (nextState) {
            case PADDLE -> "surf_paddle";
            case BARREL_TUCK -> "surf_barrel_tuck";
            case CARVE_LEFT -> "surf_carve_left";
            case CARVE_RIGHT -> "surf_carve_right";
            case TRICK_360 -> "surf_trick_360";
            case KICKFLIP -> "surf_trick_kickflip";
            case BIZARRE_RIDE -> "surf_bizarre_ride";
            case WIPEOUT -> "surf_wipeout";
            default -> "surf_stance";
        };

        KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(new ResourceLocation(TidalWaveMod.MOD_ID, animKey));
        if (anim != null) {
            KeyframeAnimationPlayer animPlayer = new KeyframeAnimationPlayer(anim);
            animPlayer.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
            animPlayer.setFirstPersonConfiguration(new FirstPersonConfiguration().setShowRightArm(true).setShowLeftArm(true));
            layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(5, Ease.INOUTSINE), animPlayer);
        }
    }

    /** Called every client tick: releases the pose of anyone who is no longer on a board. */
    public static void clearDismounted(net.minecraft.client.multiplayer.ClientLevel level) {
        if (LAST_STATE.isEmpty()) return;
        for (AbstractClientPlayer p : level.players()) {
            if (!(p.getVehicle() instanceof com.tidalwave.surfmod.entity.AbstractSurfboardEntity)) {
                clearState(p);
            }
        }
    }

    public static void clearState(AbstractClientPlayer player) {
        Long hold = HOLD_UNTIL.get(player.getUUID());
        if (hold != null) {
            if (player.level().getGameTime() < hold) return;
            HOLD_UNTIL.remove(player.getUUID());
        }
        if (LAST_STATE.remove(player.getUUID()) != null) {
            applyAnimState(player, SurfAnimState.IDLE);
        }
    }

    private SurfPlayerAnimator() {}
}
