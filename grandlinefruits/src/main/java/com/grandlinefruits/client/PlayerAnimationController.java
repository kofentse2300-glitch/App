package com.grandlinefruits.client;

import com.grandlinefruits.GrandLineFruitsMod;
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
import java.util.concurrent.ConcurrentHashMap;

public final class PlayerAnimationController {
    public static final ResourceLocation LOCOMOTION_LAYER_ID =
            new ResourceLocation(GrandLineFruitsMod.MOD_ID, "locomotion");
    public static final ResourceLocation ACTION_LAYER_ID =
            new ResourceLocation(GrandLineFruitsMod.MOD_ID, "action");

    private static final Map<Integer, String> CURRENT_LOCO_BY_ID = new ConcurrentHashMap<>();
    private static volatile boolean layersRegistered = false;

    private PlayerAnimationController() {}

    public static void registerLayers() {
        if (layersRegistered) return;
        layersRegistered = true;
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
                LOCOMOTION_LAYER_ID, 20, player -> new ModifierLayer<>());
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
                ACTION_LAYER_ID, 80, player -> new ModifierLayer<>());
    }

    public static void clearCache() {
        CURRENT_LOCO_BY_ID.clear();
    }

    @SuppressWarnings("unchecked")
    private static ModifierLayer<IAnimation> getLayer(AbstractClientPlayer player, ResourceLocation id) {
        if (player == null) return null;
        try {
            var data = PlayerAnimationAccess.getPlayerAssociatedData(player);
            if (data == null) return null;
            Object raw = data.get(id);
            if (raw instanceof ModifierLayer<?>) {
                return (ModifierLayer<IAnimation>) raw;
            }
        } catch (Throwable ignored) {
        }
        return null;
    }

    private static void configureFirstPerson(KeyframeAnimationPlayer animPlayer, boolean thirdPersonInFirstPerson) {
        if (thirdPersonInFirstPerson) {
            animPlayer.setFirstPersonMode(FirstPersonMode.THIRD_PERSON_MODEL);
            animPlayer.setFirstPersonConfiguration(
                    new FirstPersonConfiguration().setShowRightArm(true).setShowLeftArm(true));
        } else {
            animPlayer.setFirstPersonMode(FirstPersonMode.NONE);
        }
    }

    public static void playAction(AbstractClientPlayer player, String animName) {
        if (player == null || animName == null || animName.isEmpty()) return;
        try {
            KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(
                    new ResourceLocation(GrandLineFruitsMod.MOD_ID, animName));
            if (anim == null) return;

            ModifierLayer<IAnimation> layer = getLayer(player, ACTION_LAYER_ID);
            if (layer == null) return;

            KeyframeAnimationPlayer animPlayer = new KeyframeAnimationPlayer(anim);
            try {
                configureFirstPerson(animPlayer, true);
            } catch (Throwable ignored) {
                // Fallback safely if an older PlayerAnimator build lacks FirstPersonMode API
            }
            layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(2, Ease.OUTCUBIC), animPlayer);
        } catch (Throwable ignored) {
            // Never crash client gameplay on animation playback
        }
    }

    public static void updateLocomotion(AbstractClientPlayer player, String targetLoco) {
        if (player == null) return;
        String safeTarget = targetLoco != null ? targetLoco : "";
        int pid = player.getId();
        try {
            ModifierLayer<IAnimation> action = getLayer(player, ACTION_LAYER_ID);
            if (action != null && action.isActive()) {
                String prev = CURRENT_LOCO_BY_ID.getOrDefault(pid, "");
                if (!prev.isEmpty()) {
                    ModifierLayer<IAnimation> loco = getLayer(player, LOCOMOTION_LAYER_ID);
                    if (loco != null) {
                        loco.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(2, Ease.INOUTSINE), null);
                    }
                    CURRENT_LOCO_BY_ID.put(pid, "");
                }
                return;
            }

            String prev = CURRENT_LOCO_BY_ID.getOrDefault(pid, "");
            if (safeTarget.equals(prev)) return;
            CURRENT_LOCO_BY_ID.put(pid, safeTarget);

            ModifierLayer<IAnimation> loco = getLayer(player, LOCOMOTION_LAYER_ID);
            if (loco == null) return;

            if (safeTarget.isEmpty()) {
                loco.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, Ease.INOUTSINE), null);
                return;
            }

            KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(
                    new ResourceLocation(GrandLineFruitsMod.MOD_ID, safeTarget));
            if (anim == null) return;

            KeyframeAnimationPlayer animPlayer = new KeyframeAnimationPlayer(anim);
            try {
                configureFirstPerson(animPlayer, false);
            } catch (Throwable ignored) {
            }
            loco.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, Ease.INOUTSINE), animPlayer);
        } catch (Throwable ignored) {
        }
    }
}
