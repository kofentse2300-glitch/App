package com.tacticalarmory.client.anim;

import com.tacticalarmory.TacticalArmoryMod;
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

public final class TacticalPlayerAnimator {
    public static final ResourceLocation LOCOMOTION_LAYER_ID =
            new ResourceLocation(TacticalArmoryMod.MOD_ID, "locomotion");
    public static final ResourceLocation ACTION_LAYER_ID =
            new ResourceLocation(TacticalArmoryMod.MOD_ID, "action");

    private static final Map<Integer, String> ACTIVE_LOCO = new ConcurrentHashMap<>();
    private static volatile boolean registered = false;

    public static void registerLayers() {
        if (registered) return;
        registered = true;
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
                LOCOMOTION_LAYER_ID, 20, player -> new ModifierLayer<>());
        PlayerAnimationFactory.ANIMATION_DATA_FACTORY.registerFactory(
                ACTION_LAYER_ID, 80, player -> new ModifierLayer<>());
    }

    public static void clearCache() {
        ACTIVE_LOCO.clear();
    }

    @SuppressWarnings("unchecked")
    private static ModifierLayer<IAnimation> getLayer(AbstractClientPlayer player, ResourceLocation id) {
        if (player == null) return null;
        try {
            var data = PlayerAnimationAccess.getPlayerAssociatedData(player);
            if (data == null) return null;
            Object raw = data.get(id);
            if (raw instanceof ModifierLayer<?>) return (ModifierLayer<IAnimation>) raw;
        } catch (Throwable ignored) {}
        return null;
    }

    public static void updateLocomotion(AbstractClientPlayer player, String animName) {
        if (player == null) return;
        String prev = ACTIVE_LOCO.get(player.getId());
        if (animName == null) {
            if (prev != null) {
                ACTIVE_LOCO.remove(player.getId());
                var layer = getLayer(player, LOCOMOTION_LAYER_ID);
                if (layer != null) {
                    layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, Ease.INOUTSINE), null);
                }
            }
            return;
        }
        if (animName.equals(prev)) return;
        ACTIVE_LOCO.put(player.getId(), animName);

        var layer = getLayer(player, LOCOMOTION_LAYER_ID);
        if (layer == null) return;
        KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(new ResourceLocation(TacticalArmoryMod.MOD_ID, animName));
        if (anim == null) return;

        KeyframeAnimationPlayer kp = new KeyframeAnimationPlayer(anim);
        // CRITICAL: keep first-person completely unobstructed — GeckoLib renders the weapon & arms!
        kp.setFirstPersonMode(FirstPersonMode.DISABLED);
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(4, Ease.INOUTSINE), kp);
    }

    public static void playAction(AbstractClientPlayer player, String animName) {
        if (player == null || animName == null) return;
        var layer = getLayer(player, ACTION_LAYER_ID);
        if (layer == null) return;
        KeyframeAnimation anim = PlayerAnimationRegistry.getAnimation(new ResourceLocation(TacticalArmoryMod.MOD_ID, animName));
        if (anim == null) return;

        KeyframeAnimationPlayer kp = new KeyframeAnimationPlayer(anim);
        kp.setFirstPersonMode(FirstPersonMode.DISABLED);
        layer.replaceAnimationWithFade(AbstractFadeModifier.standardFadeIn(2, Ease.OUTCUBIC), kp);
    }

    private TacticalPlayerAnimator() {}
}
